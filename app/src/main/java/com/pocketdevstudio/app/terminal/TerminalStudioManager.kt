package com.pocketdevstudio.app.terminal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Process-level owner of Terminal Studio sessions (roadmap Phase 4).
 *
 * Sessions live here rather than in screen state so navigating away and
 * back re-attaches the same running shells (no lost output). A real
 * process death still kills every PTY — Android does not allow a child
 * process to outlive its parent app process. The tab list is persisted
 * and re-opened as fresh shells at HOME; scrollback and running processes
 * are not restored.
 */
object TerminalStudioManager {

    const val MAX_SESSIONS = 4
    private const val TAG = "TerminalStudio"
    private const val SESSION_FILE = "terminal-sessions.txt"

    /** Standard Android PATH; /system/bin/sh is mksh (interactive). */
    private const val SHELL_PATH = "/system/bin/sh"
    private const val ANDROID_PATH =
        "/product/bin:/apex/com.android.runtime/bin:/apex/com.android.art/bin:" +
            "/system_ext/bin:/system/bin:/system/xbin"
    private const val TRANSCRIPT_ROWS = 1000

    data class TabUi(val id: Int, val title: String, val running: Boolean, val pid: Int)

    private val tabs = SessionTabs(MAX_SESSIONS)
    private val sessions = LinkedHashMap<Int, TerminalSession>()
    private val _ui = MutableStateFlow<List<TabUi>>(emptyList())
    val ui: StateFlow<List<TabUi>> = _ui
    private val _currentId = MutableStateFlow<Int?>(null)
    val currentId: StateFlow<Int?> = _currentId

    /** Latched Ctrl/Alt state read by [viewClient] on every key press. */
    private val _ctrlLatch = MutableStateFlow(false)
    val ctrlLatch: StateFlow<Boolean> = _ctrlLatch
    private val _altLatch = MutableStateFlow(false)
    val altLatch: StateFlow<Boolean> = _altLatch

    /** Views currently on screen; used to redraw only visible panes. */
    private val activeViews = mutableSetOf<TerminalView>()
    private var appContext: Context? = null

    fun registerView(view: TerminalView) { activeViews.add(view) }
    fun unregisterView(view: TerminalView) { activeViews.remove(view) }

    fun session(id: Int?): TerminalSession? = id?.let { sessions[it] }

    fun currentSession(): TerminalSession? = session(tabs.currentId)

    /** Creates a tab; null when [MAX_SESSIONS] tabs already exist. */
    fun createSession(context: Context): Int? {
        appContext = context.applicationContext
        val id = tabs.create() ?: return null
        sessions[id] = spawn(context, id, null)
        refresh()
        _currentId.value = tabs.currentId
        persist()
        return id
    }

    /** Ensures at least one tab exists (screen entry). */
    fun ensureSession(context: Context): Int {
        restoreIfNeeded(context)
        tabs.currentId?.let { return it }
        return createSession(context) ?: tabs.ids.first()
    }

    /**
     * Rebuilds the persisted tab list as fresh shells. Called once per
     * process, before the first tab is created.
     */
    fun restoreIfNeeded(context: Context) {
        appContext = context.applicationContext
        if (sessions.isNotEmpty() || tabs.ids.isNotEmpty()) return
        val file = sessionFile(context)
        if (!file.exists()) return
        val saved = runCatching { TerminalSessionStore.decode(file.readText()) }.getOrNull() ?: return
        for (tab in saved.tabs) {
            if (!tabs.restore(tab.id)) continue
            sessions[tab.id] = spawn(context, tab.id, tab.title)
        }
        saved.currentId?.let { tabs.setCurrent(it) }
        _currentId.value = tabs.currentId
        refresh()
    }

    private fun spawn(context: Context, id: Int, title: String?): TerminalSession {
        val home = context.filesDir.absolutePath
        val created = TerminalSession(
            SHELL_PATH,
            home,
            emptyArray(),
            arrayOf(
                "HOME=$home",
                "PATH=$ANDROID_PATH",
                "TERM=xterm-256color",
                "TMPDIR=${context.cacheDir.absolutePath}"
            ),
            TRANSCRIPT_ROWS,
            sessionClient
        )
        created.mSessionName = title ?: "Shell $id"
        return created
    }

    private fun sessionFile(context: Context) = File(context.filesDir, SESSION_FILE)

    private fun persist() {
        val context = appContext ?: return
        if (tabs.ids.isEmpty()) {
            runCatching { sessionFile(context).delete() }
            return
        }
        val state = SavedSessions(
            currentId = tabs.currentId,
            tabs = tabs.ids.map { id -> SavedTab(id, sessions[id]?.mSessionName ?: "Shell $id") }
        )
        runCatching { sessionFile(context).writeText(TerminalSessionStore.encode(state)) }
    }

    fun setCurrent(id: Int) {
        if (tabs.setCurrent(id)) {
            _currentId.value = id
            persist()
        }
    }

    /** Closes a tab and kills its shell if still running. */
    fun closeSession(id: Int) {
        val session = sessions.remove(id) ?: return
        if (session.isRunning) session.finishIfRunning()
        tabs.close(id)
        refresh()
        _currentId.value = tabs.currentId
        persist()
    }

    /** Kills the shell but keeps the tab (shows exited state). */
    fun killSession(id: Int) {
        sessions[id]?.let { if (it.isRunning) it.finishIfRunning() }
        refresh()
    }

    fun toggleCtrl() { _ctrlLatch.value = !_ctrlLatch.value }
    fun toggleAlt() { _altLatch.value = !_altLatch.value }

    fun pasteTo(session: TerminalSession) {
        val clipboard = appContext?.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(appContext)
        if (!text.isNullOrEmpty() && session.isRunning) {
            val bytes = text.toString().toByteArray()
            session.write(bytes, 0, bytes.size)
        }
    }

    fun copyText(text: String) {
        val context = appContext ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("terminal", text))
    }

    private fun refresh() {
        _ui.value = tabs.ids.mapNotNull { id ->
            val session = sessions[id] ?: return@mapNotNull null
            val title = session.title ?: session.mSessionName ?: "Shell $id"
            TabUi(id, title, session.isRunning, session.pid)
        }
    }

    private fun redrawFor(session: TerminalSession) {
        for (view in activeViews) {
            if (view.currentSession === session) view.onScreenUpdated()
        }
    }

    private fun indexOfSession(session: TerminalSession): Int? =
        sessions.entries.firstOrNull { it.value === session }?.key

    private val sessionClient = object : TerminalSessionClient {
        override fun onTextChanged(changedSession: TerminalSession) = redrawFor(changedSession)

        override fun onTitleChanged(changedSession: TerminalSession) = refresh()

        override fun onSessionFinished(finishedSession: TerminalSession) {
            redrawFor(finishedSession)
            refresh()
        }

        override fun onCopyTextToClipboard(session: TerminalSession, text: String) = copyText(text)

        override fun onPasteTextFromClipboard(session: TerminalSession) = pasteTo(session)

        override fun onBell(session: TerminalSession) = Unit

        override fun onColorsChanged(session: TerminalSession) = redrawFor(session)

        override fun onTerminalCursorStateChange(state: Boolean) = Unit

        override fun getTerminalCursorStyle(): Int? = null

        override fun logError(tag: String, message: String) { Log.e(tag, message) }
        override fun logWarn(tag: String, message: String) { Log.w(tag, message) }
        override fun logInfo(tag: String, message: String) { Log.i(tag, message) }
        override fun logDebug(tag: String, message: String) { Log.d(tag, message) }
        override fun logVerbose(tag: String, message: String) { Log.v(tag, message) }
        override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) {
            Log.e(tag, message, e)
        }
        override fun logStackTrace(tag: String, e: Exception) { Log.e(tag, "stack trace", e) }
    }

    val viewClient = object : TerminalViewClient {
        override fun onScale(scale: Float): Float = 1f

        override fun onSingleTapUp(e: MotionEvent) = Unit

        override fun shouldBackButtonBeMappedToEscape(): Boolean = false

        override fun shouldEnforceCharBasedInput(): Boolean = false

        override fun shouldUseCtrlSpaceWorkaround(): Boolean = false

        override fun isTerminalViewSelected(): Boolean = true

        override fun copyModeChanged(copyMode: Boolean) = Unit

        override fun onKeyDown(keyCode: Int, e: KeyEvent, session: TerminalSession): Boolean {
            // Enter on a dead shell closes its tab (recovery path).
            if (keyCode == KeyEvent.KEYCODE_ENTER && !session.isRunning) {
                indexOfSession(session)?.let { closeSession(it) }
                return true
            }
            return false
        }

        override fun onKeyUp(keyCode: Int, e: KeyEvent): Boolean = false

        override fun onLongPress(event: MotionEvent): Boolean = false

        override fun readControlKey(): Boolean = _ctrlLatch.value
        override fun readAltKey(): Boolean = _altLatch.value
        override fun readShiftKey(): Boolean = false
        override fun readFnKey(): Boolean = false

        /** Clear latched modifiers after the next typed character. */
        override fun onCodePoint(
            codePoint: Int,
            ctrlDown: Boolean,
            session: TerminalSession
        ): Boolean {
            _ctrlLatch.value = false
            _altLatch.value = false
            return false
        }

        override fun onEmulatorSet() = Unit

        override fun logError(tag: String, message: String) { Log.e(tag, message) }
        override fun logWarn(tag: String, message: String) { Log.w(tag, message) }
        override fun logInfo(tag: String, message: String) { Log.i(tag, message) }
        override fun logDebug(tag: String, message: String) { Log.d(tag, message) }
        override fun logVerbose(tag: String, message: String) { Log.v(tag, message) }
        override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) {
            Log.e(tag, message, e)
        }
        override fun logStackTrace(tag: String, e: Exception) { Log.e(tag, "stack trace", e) }
    }
}
