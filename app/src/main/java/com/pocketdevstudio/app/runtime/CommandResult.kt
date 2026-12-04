package com.pocketdevstudio.app.runtime

/** Parsed outcome of one RUN_COMMAND execution. */
data class CommandResult(
    val executionId: Int,
    val stdout: String,
    val stderr: String,
    val exitCode: Int?,
    val internalError: TermuxError.Internal?
) {
    val succeeded: Boolean get() = internalError == null && exitCode == 0
}

sealed class TermuxError(val message: String) {
    data object NotInstalled : TermuxError("Termux is not installed")
    data object PermissionNotGranted :
        TermuxError("RUN_COMMAND permission not granted in Android settings")

    data object PermissionDeniedByPolicy :
        TermuxError("Command path is outside the Termux prefix")

    data object Cancelled : TermuxError("Execution cancelled")

    data class StartFailed(val reason: String) : TermuxError("Failed to start: $reason")

    data class TimedOut(val timeoutMs: Long) :
        TermuxError("Timed out after ${timeoutMs}ms")

    data class Internal(val code: Int, val detail: String) :
        TermuxError("Termux internal error $code: $detail")
}

/** Result of one execution attempt, delivered once per executionId. */
sealed class ExecutionOutcome {
    data class Completed(val result: CommandResult) : ExecutionOutcome()
    data class Failed(val error: TermuxError) : ExecutionOutcome()
}
