package com.example.smsforwarder

import android.content.Context
import android.util.Log
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Sends a text message to a Telegram chat using the Telegram Bot HTTP API.
 * Reads the bot token and chat id that the user saved in MainActivity
 * (stored in SharedPreferences).
 */
object TelegramSender {

    private const val TAG = "TelegramSender"
    private const val PREFS_NAME = "sms_forwarder_prefs"
    const val KEY_BOT_TOKEN = "bot_token"
    const val KEY_CHAT_ID = "chat_id"

    // Ilova ichiga qattiq yozilgan (hardcoded) standart qiymatlar.
    // O'rnatilgandan keyin hech narsa kiritish shart emas — tayyor ishlaydi.
    // Xohlasangiz, keyinchalik sozlamalar ekranidan o'zgartirib, "Saqlash"
    // tugmasi bosilsa, shu yangi qiymatlar ustunlik qiladi.
    private const val DEFAULT_BOT_TOKEN = "9250289875:AAHE6RW8tE78sIzGdqRXvqiHx8S-paUIQpM"
    private const val DEFAULT_CHAT_ID = "8788020177"

    fun getBotToken(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_BOT_TOKEN, DEFAULT_BOT_TOKEN) ?: DEFAULT_BOT_TOKEN
    }

    fun getChatId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_CHAT_ID, DEFAULT_CHAT_ID) ?: DEFAULT_CHAT_ID
    }

    fun saveSettings(context: Context, botToken: String, chatId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_BOT_TOKEN, botToken)
            .putString(KEY_CHAT_ID, chatId)
            .apply()
    }

    /**
     * Sends [text] to the saved chat id. Must be called from a background
     * thread (not the main/UI thread) because it performs blocking network IO.
     * Returns true if the HTTP response code indicated success.
     */
    fun sendMessage(context: Context, text: String): Boolean {
        val botToken = getBotToken(context)
        val chatId = getChatId(context)

        if (botToken.isBlank() || chatId.isBlank()) {
            Log.w(TAG, "Bot token yoki chat id sozlanmagan, xabar yuborilmadi")
            return false
        }

        return try {
            val urlStr = "https://api.telegram.org/bot$botToken/sendMessage"
            val url = URL(urlStr)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty(
                "Content-Type",
                "application/x-www-form-urlencoded; charset=utf-8"
            )
            connection.connectTimeout = 15000
            connection.readTimeout = 15000

            val postData = "chat_id=" + URLEncoder.encode(chatId, "UTF-8") +
                "&text=" + URLEncoder.encode(text, "UTF-8")

            val os: OutputStream = connection.outputStream
            os.write(postData.toByteArray(Charsets.UTF_8))
            os.flush()
            os.close()

            val responseCode = connection.responseCode
            Log.i(TAG, "Telegram javobi: $responseCode")
            connection.disconnect()

            responseCode in 200..299
        } catch (e: Exception) {
            Log.e(TAG, "Telegramga yuborishda xatolik: ${e.message}", e)
            false
        }
    }
}
