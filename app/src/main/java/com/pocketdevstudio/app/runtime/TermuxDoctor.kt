package com.pocketdevstudio.app.runtime

import android.content.Context
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Real Termux readiness check (M1 doctor).
 *
 * The RUN_COMMAND integration needs TWO separate grants:
 *  1. the Android runtime permission `com.termux.permission.RUN_COMMAND`;
 *  2. Termux's own `allow-external-apps=true` setting in
 *     `~/.termux/termux.properties` (applied by restarting Termux).
 * A static package/permission check cannot see the second one, so the
 * doctor ends with a harmless round-trip command and reports what failed.
 */
data class DoctorCheck(val label: String, val ok: Boolean, val detail: String)

data class DoctorReport(val checks: List<DoctorCheck>) {
    val healthy: Boolean get() = checks.isNotEmpty() && checks.all { it.ok }
}

object TermuxDoctor {

    private const val PROBE_MARKER = "pds-doctor-ok"
    private const val PROBE_COMMAND = "echo $PROBE_MARKER"

    suspend fun diagnose(context: Context, timeoutMs: Long = 15_000L): DoctorReport {
        val health = TermuxRuntime.healthCheck(context)
        val checks = mutableListOf(
            DoctorCheck(
                "Termux installed",
                health.termuxInstalled,
                health.termuxVersion?.let { "version $it" } ?: "install Termux from F-Droid"
            ),
            DoctorCheck(
                "Result API (0.109+)",
                health.resultApiSupported,
                health.termuxVersion?.let { "found $it" } ?: "unknown version"
            ),
            DoctorCheck(
                "RUN_COMMAND permission",
                health.permissionGranted,
                if (health.permissionGranted) "granted"
                else "grant it in Android Settings: Apps > Special access > Additional permissions"
            )
        )

        if (!health.termuxInstalled || !health.resultApiSupported || !health.permissionGranted) {
            checks += DoctorCheck(
                "Round-trip test",
                false,
                "Skipped: fix the failed checks above, then run the doctor again."
            )
            return DoctorReport(checks)
        }

        val startedAt = System.currentTimeMillis()
        val outcome = withTimeoutOrNull(timeoutMs) { probe(context) }
        val elapsed = System.currentTimeMillis() - startedAt
        checks += when {
            outcome == null -> DoctorCheck(
                "Round-trip test",
                false,
                "No result within ${timeoutMs}ms. Termux may be stopped; open it once and retry."
            )

            outcome is ExecutionOutcome.Completed && outcome.result.internalError == null &&
                outcome.result.exitCode == 0 && outcome.result.stdout.contains(PROBE_MARKER) ->
                DoctorCheck("Round-trip test", true, "reached Termux in ${elapsed}ms")

            outcome is ExecutionOutcome.Completed -> DoctorCheck(
                "Round-trip test",
                false,
                "exit ${outcome.result.exitCode}: ${outcome.result.stderr.take(200)}"
            )

            else -> DoctorCheck(
                "Round-trip test",
                false,
                ((outcome as? ExecutionOutcome.Failed)?.error?.message ?: "Command failed") +
                    ". If the permission is granted, set allow-external-apps=true in " +
                    "~/.termux/termux.properties and restart Termux."
            )
        }
        return DoctorReport(checks)
    }

    private suspend fun probe(context: Context): ExecutionOutcome =
        suspendCancellableCoroutine { cont ->
            val id = TermuxRuntime.run(context, PROBE_COMMAND) { outcome ->
                if (cont.isActive) cont.resume(outcome)
            }
            cont.invokeOnCancellation { TermuxRuntime.cancel(id) }
        }
}
