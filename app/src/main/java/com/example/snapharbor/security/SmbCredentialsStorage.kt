package com.example.snapharbor.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SmbCredentials(
    val username: String,
    val password: String
)

class SmbCredentialsStorage(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(
            "smb_credentials",
            Context.MODE_PRIVATE
        )

    private val keyStore = KeyStore
        .getInstance("AndroidKeyStore")
        .apply {
            load(null)
        }

    companion object {
        private const val KEY_ALIAS = "snapharbor_smb_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        private const val DATA_KEY = "encrypted_data"
        private const val IV_KEY = "encryption_iv"
    }

    private fun getOrCreateKey(): SecretKey {
        val existingKey = keyStore.getKey(
            KEY_ALIAS,
            null
        ) as? SecretKey

        if (existingKey != null) {
            return existingKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        val keySpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
        )
            .setKeySize(256)
            .setBlockModes(
                KeyProperties.BLOCK_MODE_GCM
            )
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setRandomizedEncryptionRequired(true)
            .build()

        keyGenerator.init(keySpec)

        return keyGenerator.generateKey()
    }

    fun save(username: String, password: String) {
        val data = JSONObject().apply {
            put("username", username)
            put("password", password)
        }.toString()

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getOrCreateKey()
        )

        val encrypted = cipher.doFinal(
            data.toByteArray(Charsets.UTF_8)
        )

        prefs.edit()
            .putString(
                DATA_KEY,
                Base64.encodeToString(
                    encrypted,
                    Base64.NO_WRAP
                )
            )
            .putString(
                IV_KEY,
                Base64.encodeToString(
                    cipher.iv,
                    Base64.NO_WRAP
                )
            )
            .apply()
    }

    fun load(): SmbCredentials? {
        val encrypted = prefs.getString(
            DATA_KEY, null
        ) ?: return null

        val iv = prefs.getString(
            IV_KEY, null
        ) ?: return null

        val key = keyStore.getKey(
            KEY_ALIAS,
            null
        ) as? SecretKey ?: return null

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.DECRYPT_MODE,
            key,
            GCMParameterSpec(
                128,
                Base64.decode(iv, Base64.NO_WRAP)
            )
        )

        val decrypted = cipher.doFinal(
            Base64.decode(encrypted, Base64.NO_WRAP)
        )

        val data = JSONObject(
            String(decrypted, Charsets.UTF_8)
        )

        return SmbCredentials(
            username = data.getString("username"),
            password = data.getString("password")
        )
    }

    fun clear() {
        prefs.edit()
            .remove(DATA_KEY)
            .remove(IV_KEY)
            .apply()

        keyStore.deleteEntry(KEY_ALIAS)
    }
}