package com.pocketdevstudio.app.runtime

/**
 * Pure parser for the Termux `result` bundle. Kept free of
 * android.os.Bundle so it can be unit-tested on the JVM: callers pass
 * the bundle as a key/value map.
 *
 * Key semantics (Termux >= 0.109): `err` is -1 (Activity.RESULT_OK)
 * when Termux raised no internal error; any other value means the
 * command never produced a trustworthy exit code.
 */
object TermuxResultParser {

    const val KEY_STDOUT = "stdout"
    const val KEY_STDERR = "stderr"
    const val KEY_EXIT_CODE = "exitCode"
    const val KEY_ERR = "err"
    const val KEY_ERRMSG = "errmsg"

    const val RESULT_OK = -1

    fun parse(executionId: Int, values: Map<String, Any?>): ExecutionOutcome {
        val err = values[KEY_ERR] as? Int ?: RESULT_OK
        val errmsg = values[KEY_ERRMSG] as? String ?: ""

        if (err != RESULT_OK) {
            return ExecutionOutcome.Failed(TermuxError.Internal(err, errmsg))
        }
        val exitCode = values[KEY_EXIT_CODE] as? Int
            ?: return ExecutionOutcome.Failed(
                TermuxError.Internal(Int.MIN_VALUE, "missing exitCode in result")
            )

        return ExecutionOutcome.Completed(
            CommandResult(
                executionId = executionId,
                stdout = values[KEY_STDOUT] as? String ?: "",
                stderr = values[KEY_STDERR] as? String ?: "",
                exitCode = exitCode,
                internalError = null
            )
        )
    }
}
