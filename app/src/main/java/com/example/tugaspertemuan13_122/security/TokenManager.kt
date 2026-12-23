package com.example.tugaspertemuan13_122.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.tugaspertemuan13_122.BuildConfig

/**
 * Menyimpan JWT Access Token, Refresh Token, dan metadata sesi secara terenkripsi AES-256
 * menggunakan Jetpack Security Crypto (EncryptedSharedPreferences + Android Keystore MasterKey).
 *
 * File XML di Device Explorer:
 * /data/data/com.example.tugaspertemuan13_122/shared_prefs/secure_auth_prefs.xml
 * Seluruh key & value pada file tersebut akan tampak teracak (terenkripsi AES256_SIV & AES256_GCM).
 *
 * ATURAN KEAMANAN: Jangan pernah menyimpan password plaintext atau mencetak token ke Logcat!
 */
class TokenManager(context: Context) {

    private val appContext = context.applicationContext

    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val prefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveSession(
        accessToken: String,
        refreshToken: String,
        userId: String,
        email: String,
        nama: String,
        role: String
    ) {
        prefs.edit()
            .putString(KEY_JWT_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_USER_EMAIL, email)
            .putString(KEY_USER_NAMA, nama)
            .putString(KEY_USER_ROLE, role)
            .apply()
    }

    fun saveToken(token: String) {
        prefs.edit().putString(KEY_JWT_TOKEN, token).apply()
    }

    fun updateTokens(accessToken: String, refreshToken: String) {
        prefs.edit()
            .putString(KEY_JWT_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .apply()
    }

    fun saveProfile(userId: String, email: String, nama: String, role: String) {
        prefs.edit()
            .putString(KEY_USER_ID, userId)
            .putString(KEY_USER_EMAIL, email)
            .putString(KEY_USER_NAMA, nama)
            .putString(KEY_USER_ROLE, role)
            .apply()
    }

    fun getToken(): String? = prefs.getString(KEY_JWT_TOKEN, null)
    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)
    fun getUserId(): String = prefs.getString(KEY_USER_ID, "") ?: ""
    fun getUserEmail(): String = prefs.getString(KEY_USER_EMAIL, "") ?: ""
    fun getUserNama(): String = prefs.getString(KEY_USER_NAMA, "") ?: ""
    fun getUserRole(): String = prefs.getString(KEY_USER_ROLE, "mahasiswa") ?: "mahasiswa"

    fun isLoggedIn(): Boolean = !getToken().isNullOrBlank()

    fun clearToken() {
        prefs.edit()
            .remove(KEY_JWT_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_NAMA)
            .remove(KEY_USER_ROLE)
            .apply()
    }

    fun getTampilkanIsi(): Boolean = prefs.getBoolean(KEY_TAMPILKAN_ISI, true)
    fun setTampilkanIsi(value: Boolean) {
        prefs.edit().putBoolean(KEY_TAMPILKAN_ISI, value).apply()
    }

    fun getApiBaseUrl(): String =
        prefs.getString(KEY_API_BASE_URL, null)?.takeIf { it.isNotBlank() }
            ?: BuildConfig.API_BASE_URL

    fun setApiBaseUrl(url: String) {
        prefs.edit().putString(KEY_API_BASE_URL, url.trim().trimEnd('/')).apply()
    }

    companion object {
        const val PREFS_NAME = "secure_auth_prefs"
        private const val KEY_JWT_TOKEN = "jwt_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_NAMA = "user_nama"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_TAMPILKAN_ISI = "tampilkan_isi"
        private const val KEY_API_BASE_URL = "api_base_url"
    }
}
