package com.inuka.smseditor

data class SmsRecord(
    val address: String,
    val contactName: String,
    val body: String,
    val type: Int,          // 1=inbox, 2=sent
    val read: Int,
    val status: Int,
    val protocol: Int,
    val smsCount: Int       // from <smses count="">
)
