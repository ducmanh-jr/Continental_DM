package com.dayspace.app.data.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.dayspace.app.domain.model.GoUserProfile
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object GoProfileStorage {
    private const val KEY_ALIAS = "dayspace_go_profile_aes_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val FILE_NAME = "go_profile_v1.enc"
    private const val GCM_TAG_BITS = 128

    fun load(context: Context): GoUserProfile {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return GoUserProfile()
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val container = JSONObject(raw)
            val iv = Base64.decode(container.getString("iv"), Base64.NO_WRAP)
            val cipherBytes = Base64.decode(container.getString("data"), Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            }
            val plain = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            val json = JSONObject(plain)
            fromJsonObject(json)
        }.getOrElse { GoUserProfile() }
    }

    fun toJsonObject(profile: GoUserProfile): JSONObject = JSONObject().apply {
        put("userTitle", profile.userTitle)
        put("focusField", profile.focusField)
        put("mainGoal", profile.mainGoal)
        put("wakeHour", profile.wakeHour)
        put("sleepHour", profile.sleepHour)
        put("peakHour", profile.peakHour)
        put("lowEnergyHour", profile.lowEnergyHour)
        put("weekendFocus", profile.weekendFocus)
    }

    fun fromJsonObject(json: JSONObject): GoUserProfile = GoUserProfile(
        userTitle = json.optString("userTitle", "cậu chủ"),
        focusField = json.optString("focusField", ""),
        mainGoal = json.optString("mainGoal", ""),
        wakeHour = json.optInt("wakeHour", 7),
        sleepHour = json.optInt("sleepHour", 23),
        peakHour = json.optInt("peakHour", 20),
        lowEnergyHour = json.optInt("lowEnergyHour", 14),
        weekendFocus = json.optString("weekendFocus", "")
    )

    fun save(context: Context, profile: GoUserProfile) {
        runCatching {
            val payload = toJsonObject(profile).toString()

            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            }
            val encrypted = cipher.doFinal(payload.toByteArray(Charsets.UTF_8))
            val container = JSONObject().apply {
                put("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                put("data", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            }
            val file = File(context.filesDir, FILE_NAME)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(container.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        }.getOrElse { }
    }

    fun clear(context: Context) {
        runCatching {
            File(context.filesDir, FILE_NAME).delete()
            File(context.filesDir, "$FILE_NAME.tmp").delete()
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return keyGenerator.generateKey()
    }
}
