package com.inuka.smseditor

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream

object XmlParser {

    /**
     * Parses an SMS Backup & Restore XML file.
     * Returns the first <sms> record found, or null if parsing fails.
     */
    fun parse(stream: InputStream): SmsRecord? {
        return try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(stream, "UTF-8")

            var smsCount = 1
            var record: SmsRecord? = null

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "smses" -> {
                            smsCount = parser.getAttributeValue(null, "count")?.toIntOrNull() ?: 1
                        }
                        "sms" -> {
                            val address = parser.getAttributeValue(null, "address") ?: ""
                            val contact = parser.getAttributeValue(null, "contact_name") ?: address
                            val body = parser.getAttributeValue(null, "body") ?: ""
                            val type = parser.getAttributeValue(null, "type")?.toIntOrNull() ?: 1
                            val read = parser.getAttributeValue(null, "read")?.toIntOrNull() ?: 1
                            val status = parser.getAttributeValue(null, "status")?.toIntOrNull() ?: -1
                            val protocol = parser.getAttributeValue(null, "protocol")?.toIntOrNull() ?: 0
                            record = SmsRecord(
                                address = address,
                                contactName = if (contact == "null") address else contact,
                                body = body,
                                type = type,
                                read = read,
                                status = status,
                                protocol = protocol,
                                smsCount = smsCount
                            )
                            // Take first SMS only
                            break
                        }
                    }
                }
                eventType = parser.next()
            }
            record
        } catch (e: Exception) {
            null
        }
    }
}
