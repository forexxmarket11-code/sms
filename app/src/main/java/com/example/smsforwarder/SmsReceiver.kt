package com.example.smsforwarder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Listens for incoming SMS (android.provider.Telephony.SMS_RECEIVED) and
 * forwards each message's sender + text + time to the configured Telegram
 * chat. Runs on a background thread per message so the broadcast receiver
 * does not block the main thread with network IO.
 */
class SmsReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "SmsReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            return
        }

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) {
            return
        }

        // Several PDU parts can belong to one long SMS; group by sender and
        // concatenate the body so a long message isn't split into several
        // Telegram notifications.
        val sender = messages.first().originatingAddress ?: "Noma'lum raqam"
        val fullBody = messages.joinToString(separator = "") { it.messageBody ?: "" }
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            .format(Date())

        val textToSend = buildString {
            append("\uD83D\uDCE9 Yangi SMS\n")
            append("Kimdan: $sender\n")
            append("Vaqt: $timestamp\n")
            append("Matn:\n")
            append(fullBody)
        }

        Log.i(TAG, "SMS qabul qilindi: $sender")

        // Network call must not run on the main thread.
        Thread {
            TelegramSender.sendMessage(context, textToSend)
        }.start()
    }
}
