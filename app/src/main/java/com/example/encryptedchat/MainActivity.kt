package com.example.encryptedchat

import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.util.Base64

class MainActivity : AppCompatActivity() {

    private lateinit var inputMessage: EditText
    private lateinit var sendBtn: Button
    private lateinit var chatView: TextView

    private val keyAlias = "ChatKey"
    private val androidKeystore = "AndroidKeyStore"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 80, 40, 40)

        inputMessage = EditText(this)
        inputMessage.hint = "Enter message"

        sendBtn = Button(this)
        sendBtn.text = "Send Encrypted"

        chatView = TextView(this)

        layout.addView(inputMessage)
        layout.addView(sendBtn)
        layout.addView(chatView)

        setContentView(layout)

        try {
            generateKeyIfNeeded()
        } catch (e: Exception) {
            Toast.makeText(this, "Key error: ${e.message}", Toast.LENGTH_LONG).show()
        }

        sendBtn.setOnClickListener {
            val message = inputMessage.text.toString()

            if (message.isEmpty()) {
                Toast.makeText(this, "Enter message", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            try {
                val (encrypted, iv) = encrypt(message)
                val decrypted = decrypt(encrypted, iv)

                chatView.append("\nYou: $message")
                chatView.append("\nEncrypted: $encrypted")
                chatView.append("\nReceived: $decrypted\n")

                inputMessage.text.clear()

            } catch (e: Exception) {
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun generateKeyIfNeeded() {
        val keyStore = KeyStore.getInstance(androidKeystore)
        keyStore.load(null)

        if (!keyStore.containsAlias(keyAlias)) {
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                androidKeystore
            )

            val spec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()

            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }
    }

    private fun getSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(androidKeystore)
        keyStore.load(null)
        val entry = keyStore.getEntry(keyAlias, null) as KeyStore.SecretKeyEntry
        return entry.secretKey
    }

    private fun encrypt(data: String): Pair<String, String> {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())

        val iv = cipher.iv
        val encryptedBytes = cipher.doFinal(data.toByteArray())

        return Pair(
            Base64.encodeToString(encryptedBytes, Base64.DEFAULT),
            Base64.encodeToString(iv, Base64.DEFAULT)
        )
    }

    private fun decrypt(encryptedData: String, ivString: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        val iv = Base64.decode(ivString, Base64.DEFAULT)
        val spec = GCMParameterSpec(128, iv)

        cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), spec)

        val decoded = Base64.decode(encryptedData, Base64.DEFAULT)
        val decryptedBytes = cipher.doFinal(decoded)

        return String(decryptedBytes)
    }
}