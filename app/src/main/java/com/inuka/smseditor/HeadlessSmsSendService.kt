package com.inuka.smseditor

import android.app.Service
import android.content.Intent
import android.os.IBinder

/** Required stub for default SMS app eligibility. */
class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
