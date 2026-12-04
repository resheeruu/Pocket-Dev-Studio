package com.pocketdevstudio.app.ai

import android.content.Context
import com.pocketdevstudio.app.runtime.ExecutionOutcome
import com.pocketdevstudio.app.runtime.TermuxRuntime
import com.pocketdevstudio.app.workspace.WorkspaceFileStore
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * [CommandRunner] over Termux RUN_COMMAND (Phase 6, task 11): the
 * session sees only CommandOutcome, and a cancelled coroutine kills
 * the Termux-side process through [TermuxRuntime.cancel].
 */
class TermuxCommandRunner(private val context: Context) : CommandRunner {

    override suspend fun run(command: String): CommandOutcome =
        suspendCancellableCoroutine { cont ->
            val id = TermuxRuntime.run(context, command) { outcome ->
                if (cont.isActive) cont.resume(outcome.toCommandOutcome(command))
            }
            cont.invokeOnCancellation { TermuxRuntime.cancel(id) }
        }

    private fun ExecutionOutcome.toCommandOutcome(command: String): CommandOutcome =
        when (this) {
            is ExecutionOutcome.Completed -> CommandOutcome(
                command = command,
                exitCode = result.exitCode,
                stdout = result.stdout,
                stderr = result.stderr,
                transportError = result.internalError != null
            )

            is ExecutionOutcome.Failed -> CommandOutcome(
                command = command,
                exitCode = null,
                stdout = "",
                stderr = error.message,
                transportError = true
            )
        }
}

/**
 * [FileChangeApplier] over the SAF workspace: every approved change
 * lands through the same atomic write (with .bak) the editor uses.
 */
class SafFileChangeApplier(private val store: WorkspaceFileStore) : FileChangeApplier {

    override suspend fun checkpoint(changes: List<ProposedFileChange>): Boolean =
        withContext(Dispatchers.IO) {
            changes
                .filter { it.kind == "CREATE" || it.kind == "MODIFY" }
                .all { store.checkpoint(it.path) }
        }

    override suspend fun apply(change: ProposedFileChange): Boolean {
        if (change.kind !in setOf("CREATE", "MODIFY")) return false
        if (change.kind == "MODIFY" && change.content.isEmpty()) return false
        // Session runs on the UI dispatcher; SAF writes are disk I/O.
        return withContext(Dispatchers.IO) {
            store.writeAtomic(change.path, change.content)
        }
    }
}
