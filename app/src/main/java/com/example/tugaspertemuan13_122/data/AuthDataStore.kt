package com.example.tugaspertemuan13_122.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.tugaspertemuan13_122.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.authDataStore by preferencesDataStore(name = "auth_session_p13_122")

private object KunciAuth {
    val ACCESS_TOKEN = stringPreferencesKey("access_token")
    val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    val USER_ID = stringPreferencesKey("user_id")
    val USER_EMAIL = stringPreferencesKey("user_email")
    val USER_NAMA = stringPreferencesKey("user_nama")
    val USER_ROLE = stringPreferencesKey("user_role")
    val TAMPILKAN_ISI = booleanPreferencesKey("tampilkan_isi")
    val API_BASE_URL = stringPreferencesKey("api_base_url")
}

class AuthDataStore(private val context: Context) {
    val session: Flow<AuthSession> = context.authDataStore.data.map { pref ->
        AuthSession(
            accessToken = pref[KunciAuth.ACCESS_TOKEN] ?: "",
            refreshToken = pref[KunciAuth.REFRESH_TOKEN] ?: "",
            user = UserProfile(
                id = pref[KunciAuth.USER_ID] ?: "",
                email = pref[KunciAuth.USER_EMAIL] ?: "",
                nama = pref[KunciAuth.USER_NAMA] ?: "",
                role = pref[KunciAuth.USER_ROLE] ?: "mahasiswa"
            )
        )
    }

    val tampilkanIsi: Flow<Boolean> = context.authDataStore.data.map { pref ->
        pref[KunciAuth.TAMPILKAN_ISI] ?: true
    }

    val apiBaseUrl: Flow<String> = context.authDataStore.data.map { pref ->
        pref[KunciAuth.API_BASE_URL]?.takeIf { it.isNotBlank() }
            ?: BuildConfig.API_BASE_URL
    }

    suspend fun simpanSession(session: AuthSession) {
        context.authDataStore.edit { pref ->
            pref[KunciAuth.ACCESS_TOKEN] = session.accessToken
            pref[KunciAuth.REFRESH_TOKEN] = session.refreshToken
            pref[KunciAuth.USER_ID] = session.user.id
            pref[KunciAuth.USER_EMAIL] = session.user.email
            pref[KunciAuth.USER_NAMA] = session.user.nama
            pref[KunciAuth.USER_ROLE] = session.user.role
        }
    }

    suspend fun perbaruiToken(accessToken: String, refreshToken: String) {
        context.authDataStore.edit { pref ->
            pref[KunciAuth.ACCESS_TOKEN] = accessToken
            pref[KunciAuth.REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun perbaruiProfil(profile: UserProfile) {
        context.authDataStore.edit { pref ->
            pref[KunciAuth.USER_ID] = profile.id
            pref[KunciAuth.USER_EMAIL] = profile.email
            pref[KunciAuth.USER_NAMA] = profile.nama
            pref[KunciAuth.USER_ROLE] = profile.role
        }
    }

    suspend fun hapusSession() {
        context.authDataStore.edit { pref ->
            pref.remove(KunciAuth.ACCESS_TOKEN)
            pref.remove(KunciAuth.REFRESH_TOKEN)
            pref.remove(KunciAuth.USER_ID)
            pref.remove(KunciAuth.USER_EMAIL)
            pref.remove(KunciAuth.USER_NAMA)
            pref.remove(KunciAuth.USER_ROLE)
        }
    }

    suspend fun simpanTampilkanIsi(tampilkan: Boolean) {
        context.authDataStore.edit { pref ->
            pref[KunciAuth.TAMPILKAN_ISI] = tampilkan
        }
    }

    suspend fun simpanApiBaseUrl(url: String) {
        context.authDataStore.edit { pref ->
            pref[KunciAuth.API_BASE_URL] = url.trim().trimEnd('/')
        }
    }
}
