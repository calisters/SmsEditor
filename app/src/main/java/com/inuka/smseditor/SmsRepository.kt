package com.inuka.smseditor

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.Telephony

object SmsRepository {

    /**
     * Inserts an SMS record into the system SMS database.
     * MUST be called while this app is the default SMS app.
     *
     * @return the Uri of the inserted row, or null on failure.
     */
    fun insert(context: Context, record: SmsRecord, body: String): Uri? {
        val now = System.currentTimeMillis()

        val contentType = when (record.type) {
            2 -> Telephony.Sms.MESSAGE_TYPE_SENT
            else -> Telephony.Sms.MESSAGE_TYPE_INBOX
        }

        val uri = when (record.type) {
            2 -> Uri.parse("content://sms/sent")
            else -> Uri.parse("content://sms/inbox")
        }

        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, record.address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, now)
            put(Telephony.Sms.DATE_SENT, now)
            put(Telephony.Sms.READ, record.read)
            put(Telephony.Sms.STATUS, record.status)
            put(Telephony.Sms.TYPE, contentType)
            put(Telephony.Sms.PROTOCOL, record.protocol)
            put("seen", 1)
        }

        return try {
            context.contentResolver.insert(uri, values)
        } catch (e: Exception) {
            null
        }
    }
}
