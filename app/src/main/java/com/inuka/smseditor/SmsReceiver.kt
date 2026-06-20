package com.inuka.smseditor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Required stub for default SMS app eligibility.
 * This app does not handle incoming SMS — it only writes to the SMS register.
 */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // No-op: app is not a real SMS app, only needs default SMS role temporarily
    }
}
