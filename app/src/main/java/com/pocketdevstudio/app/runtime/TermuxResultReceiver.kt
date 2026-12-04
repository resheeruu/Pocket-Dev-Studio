package com.pocketdevstudio.app.runtime

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receives RUN_COMMAND results via the caller-supplied PendingIntent.
 * PendingIntent sends execute with the creator's identity, so this
 * receiver can stay `android:exported="false"`.
 */
class TermuxResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val executionId = intent.getIntExtra("execution_id", -1)
        if (executionId == -1) return
        TermuxRuntime.onResult(context, executionId, intent.getBundleExtra("result"))
    }
}
