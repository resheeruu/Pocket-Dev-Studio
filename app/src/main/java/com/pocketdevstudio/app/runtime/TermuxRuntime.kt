package com.pocketdevstudio.app.runtime

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Build
import android.app.PendingIntent
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * RUN_COMMAND client for the Termux app (roadmap Phase 3).
 *
 * Integration verified against the Termux wiki ("RUN_COMMAND Intent")
 * and TermuxConstants source: commands are sent to
 * `com.termux.app.RunCommandService` with action `com.termux.RUN_COMMAND`;
 * results come back through a caller-supplied mutable, one-shot
 * PendingIntent carrying the `result` bundle (Termux >= 0.109).
 *
 * Every command runs through an `sh -c` wrapper script that records its
 * pid in `~/.pds-exec-<id>.pid` and traps TERM to kill the command, so
 * cancel/timeout can signal it with Termux's own shell builtins (no
 * extra Termux packages required).
 */
object TermuxRuntime {

    private const val TERMUX_PACKAGE = "com.termux"
    private const val RUN_COMMAND_ACTION = "com.termux.RUN_COMMAND"
    private const val RUN_COMMAND_CLASS = "com.termux.app.RunCommandService"
    private const val PERMISSION_RUN_COMMAND = "com.termux.permission.RUN_COMMAND"
    private const val EXTRA_PATH = "com.termux.RUN_COMMAND_PATH"
    private const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    private const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    private const val EXTRA_PENDING_INTENT = "com.termux.RUN_COMMAND_PENDING_INTENT"
    private const val EXTRA_EXECUTION_ID = "execution_id"
    private const val RESULT_BUNDLE_KEY = "result"

    private const val SH_PATH = "/data/data/com.termux/files/usr/bin/sh"
    private const val MIN_RESULT_API_VERSION = "0.109"

    /**
     * Long enough for real on-device installs and builds. Android can still
     * kill the app; callers must treat a timeout as a recoverable failure.
     */
    const val DEFAULT_TIMEOUT_MS = 15 * 60_000L

    data class HealthStatus(
        val termuxInstalled: Boolean,
        val termuxVersion: String?,
        val resultApiSupported: Boolean,
        val permissionGranted: Boolean
    ) {
        val ready: Boolean get() = termuxInstalled && resultApiSupported && permissionGranted
    }

    private data class Pending(
        val listener: (ExecutionOutcome) -> Unit,
        val timeout: Runnable
    )

    private lateinit var appContext: Context
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val nextId = AtomicInteger(1)
    private val pending = ConcurrentHashMap<Int, Pending>()

    private fun init(context: Context) {
        if (!::appContext.isInitialized) appContext = context.applicationContext
    }

    fun healthCheck(context: Context): HealthStatus {
        init(context)
        val pm = appContext.packageManager
        var installed = false
        var version: String? = null
        try {
            version = pm.getPackageInfo(TERMUX_PACKAGE, 0).versionName
            installed = true
        } catch (_: PackageManager.NameNotFoundException) {
            // Termux not installed
        }
        val resultApi = version?.let { versionAtLeast(it, MIN_RESULT_API_VERSION) } ?: false
        val permission = pm.checkPermission(PERMISSION_RUN_COMMAND, appContext.packageName) ==
            PackageManager.PERMISSION_GRANTED
        return HealthStatus(installed, version, resultApi, permission)
    }

    /**
     * Starts [command] in Termux. Returns the execution id; [listener] is
     * invoked exactly once on the main thread with the outcome.
     */
    fun run(
        context: Context,
        command: String,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
        listener: (ExecutionOutcome) -> Unit
    ): Int {
        init(context)
        val id = nextId.getAndIncrement()

        fun failWith(error: TermuxError) {
            mainHandler.post { listener(ExecutionOutcome.Failed(error)) }
        }

        if (command.isBlank() || command.contains(0.toChar())) {
            failWith(TermuxError.StartFailed("Command is empty or invalid"))
            return id
        }
        if (!PathPolicy.isAllowed(SH_PATH)) {
            failWith(TermuxError.PermissionDeniedByPolicy)
            return id
        }
        val health = healthCheck(appContext)
        if (!health.termuxInstalled) {
            failWith(TermuxError.NotInstalled)
            return id
        }
        if (!health.permissionGranted) {
            failWith(TermuxError.PermissionNotGranted)
            return id
        }

        val pluginIntent = Intent().apply {
            component = ComponentName(appContext, TermuxResultReceiver::class.java)
            putExtra(EXTRA_EXECUTION_ID, id)
        }
        // MUTABLE so Termux can fill in the result bundle; ONE_SHOT so a
        // second result cannot reuse a consumed PendingIntent (wiki note).
        val piFlags = PendingIntent.FLAG_ONE_SHOT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val pendingIntent = PendingIntent.getBroadcast(appContext, id, pluginIntent, piFlags)

        val commandIntent = Intent(RUN_COMMAND_ACTION).apply {
            component = ComponentName(TERMUX_PACKAGE, RUN_COMMAND_CLASS)
            putExtra(EXTRA_PATH, SH_PATH)
            putExtra(EXTRA_ARGUMENTS, arrayOf("-c", wrapperScript(id, command)))
            // Background: no terminal window, separate stdout/stderr.
            putExtra(EXTRA_BACKGROUND, true)
            putExtra(EXTRA_PENDING_INTENT, pendingIntent)
        }

        val timeout = Runnable { onTimeout(id, timeoutMs) }
        pending[id] = Pending(listener, timeout)
        mainHandler.postDelayed(timeout, timeoutMs)

        try {
            appContext.startService(commandIntent)
        } catch (e: SecurityException) {
            complete(id, ExecutionOutcome.Failed(TermuxError.PermissionNotGranted))
        } catch (e: Exception) {
            complete(id, ExecutionOutcome.Failed(TermuxError.StartFailed(e.message ?: e.javaClass.simpleName)))
        }
        return id
    }

    /** Stops waiting for [id] and signals the Termux-side wrapper to die. */
    fun cancel(id: Int) {
        complete(id, ExecutionOutcome.Failed(TermuxError.Cancelled))
        sendKill(id)
    }

    /** Called by [TermuxResultReceiver]; discards late/duplicate results. */
    fun onResult(context: Context, executionId: Int, bundle: Bundle?) {
        init(context)
        if (!pending.containsKey(executionId)) return
        if (bundle == null) {
            complete(executionId, ExecutionOutcome.Failed(TermuxError.Internal(0, "missing result bundle")))
            return
        }
        val values = buildMap<String, Any?> {
            if (bundle.containsKey(TermuxResultParser.KEY_STDOUT)) {
                put(TermuxResultParser.KEY_STDOUT, bundle.getString(TermuxResultParser.KEY_STDOUT))
            }
            if (bundle.containsKey(TermuxResultParser.KEY_STDERR)) {
                put(TermuxResultParser.KEY_STDERR, bundle.getString(TermuxResultParser.KEY_STDERR))
            }
            if (bundle.containsKey(TermuxResultParser.KEY_ERR)) {
                put(TermuxResultParser.KEY_ERR, bundle.getInt(TermuxResultParser.KEY_ERR))
            }
            if (bundle.containsKey(TermuxResultParser.KEY_ERRMSG)) {
                put(TermuxResultParser.KEY_ERRMSG, bundle.getString(TermuxResultParser.KEY_ERRMSG))
            }
            if (bundle.containsKey(TermuxResultParser.KEY_EXIT_CODE)) {
                put(TermuxResultParser.KEY_EXIT_CODE, bundle.getInt(TermuxResultParser.KEY_EXIT_CODE))
            }
        }
        complete(executionId, TermuxResultParser.parse(executionId, values))
    }

    private fun onTimeout(id: Int, timeoutMs: Long) {
        complete(id, ExecutionOutcome.Failed(TermuxError.TimedOut(timeoutMs)))
        sendKill(id)
    }

    private fun complete(id: Int, outcome: ExecutionOutcome) {
        val p = pending.remove(id) ?: return
        mainHandler.removeCallbacks(p.timeout)
        p.listener(outcome)
    }

    /**
     * Best-effort TERM to the wrapper's pid recorded in the pidfile.
     * Failure here is harmless: the original command's timeout already
     * released our side (shortcut: TERM only; a command that traps or
     * ignores TERM keeps running until it exits on its own).
     */
    private fun sendKill(id: Int) {
        runCatching {
            // Regular string: "\$" is the documented, guaranteed dollar escape.
            val killScript = "kill -TERM \"\$(cat \"\$HOME/.pds-exec-$id.pid\" 2>/dev/null)\" 2>/dev/null"
            val intent = Intent(RUN_COMMAND_ACTION).apply {
                component = ComponentName(TERMUX_PACKAGE, RUN_COMMAND_CLASS)
                putExtra(EXTRA_PATH, SH_PATH)
                putExtra(EXTRA_ARGUMENTS, arrayOf("-c", killScript))
                putExtra(EXTRA_BACKGROUND, true)
            }
            appContext.startService(intent)
        }
    }

    /**
     * Wrapper script: records pid, backgrounds the command under job
     * control, and on TERM kills the command's process group when the
     * command leads its own group (pgid == pid, checked via /proc),
     * falling back to a direct kill of the command otherwise. This
     * avoids ever signalling Termux's own process group.
     *
     * `d` inserts a literal dollar sign: raw-string dollar escaping is
     * ambiguous, `${d}` interpolation is not.
     */
    private fun wrapperScript(id: Int, command: String): String {
        val d = '$'
        return """
set -m
echo ${d}${d} > "${d}HOME/.pds-exec-$id.pid"
child=
pds_term() {
  [ -n "${d}child" ] || return 0
  s=${d}(cat "/proc/${d}child/stat" 2>/dev/null) || { kill -TERM "${d}child" 2>/dev/null; return; }
  s=${d}{s##*) }
  s=${d}{s#* }
  s=${d}{s#* }
  pgid=${d}{s%% * }
  if [ "${d}pgid" = "${d}child" ]; then
    kill -TERM "-${d}child" 2>/dev/null
  else
    kill -TERM "${d}child" 2>/dev/null
  fi
}
trap pds_term TERM INT HUP
eval "${d}command" &
child=${d}!
wait "${d}child"
status=${d}?
rm -f "${d}HOME/.pds-exec-$id.pid"
exit ${d}status
    """.trimIndent()
    }

    private fun versionAtLeast(name: String, min: String): Boolean {
        val v = name.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        val m = min.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(v.size, m.size)) {
            val a = v.getOrNull(i) ?: 0
            val b = m.getOrNull(i) ?: 0
            if (a != b) return a > b
        }
        return true
    }
}
