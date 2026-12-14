package com.example.smsforwarder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var editBotToken: EditText
    private lateinit var editChatId: EditText
    private lateinit var btnSave: Button
    private lateinit var btnTestMessage: Button
    private lateinit var txtStatus: TextView

    private val requiredPermissions = arrayOf(
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.READ_SMS
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        editBotToken = findViewById(R.id.editBotToken)
        editChatId = findViewById(R.id.editChatId)
        btnSave = findViewById(R.id.btnSave)
        btnTestMessage = findViewById(R.id.btnTestMessage)
        txtStatus = findViewById(R.id.txtStatus)

        // Load previously saved values, if any.
        editBotToken.setText(TelegramSender.getBotToken(this))
        editChatId.setText(TelegramSender.getChatId(this))

        requestSmsPermissionsIfNeeded()

        btnSave.setOnClickListener {
            val token = editBotToken.text.toString().trim()
            val chatId = editChatId.text.toString().trim()

            if (token.isBlank() || chatId.isBlank()) {
                Toast.makeText(this, "Iltimos, ikkala maydonni ham to'ldiring", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            TelegramSender.saveSettings(this, token, chatId)
            txtStatus.text = "Saqlandi. Endi kelgan SMS'lar Telegramga yuboriladi."
            Toast.makeText(this, "Sozlamalar saqlandi", Toast.LENGTH_SHORT).show()
        }

        btnTestMessage.setOnClickListener {
            txtStatus.text = "Test xabar yuborilmoqda..."
            Thread {
                val ok = TelegramSender.sendMessage(
                    this,
                    "\u2705 Test xabar: SMS Forwarder ilovasi to'g'ri sozlangan."
                )
                runOnUiThread {
                    txtStatus.text = if (ok) {
                        "Test xabar muvaffaqiyatli yuborildi!"
                    } else {
                        "Xatolik: Bot Token / Chat ID ni tekshiring yoki internet aloqasini tekshiring."
                    }
                }
            }.start()
        }
    }

    private fun requestSmsPermissionsIfNeeded() {
        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 1001)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001) {
            val allGranted = grantResults.isNotEmpty() &&
                grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            if (!allGranted) {
                Toast.makeText(
                    this,
                    "SMS ruxsati berilmadi — ilova SMS'larni forward qila olmaydi",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
