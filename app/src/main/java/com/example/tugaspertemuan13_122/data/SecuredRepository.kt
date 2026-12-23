package com.example.tugaspertemuan13_122.data

import kotlinx.coroutines.flow.Flow

/**
 * Repository dengan dukungan auto-refresh JWT saat menerima 401 Unauthorized.
 */
class SecuredRepository(
    private val api: ApiClient,
    private val store: AuthDataStore
) {
    val session: Flow<AuthSession> = store.session
    val tampilkanIsi: Flow<Boolean> = store.tampilkanIsi
    val apiBaseUrl: Flow<String> = store.apiBaseUrl

    suspend fun register(baseUrl: String, nama: String, email: String, password: String): AuthResult {
        val result = api.register(baseUrl, nama, email, password)
        result.session?.let { store.simpanSession(it) }
        return result
    }

    suspend fun login(baseUrl: String, email: String, password: String): AuthResult {
        val result = api.login(baseUrl, email, password)
        result.session?.let { store.simpanSession(it) }
        return result
    }

    suspend fun logout(baseUrl: String, token: String) {
        if (token.isNotBlank()) api.logout(baseUrl, token)
        store.hapusSession()
    }

    suspend fun ujiAksesTanpaToken(baseUrl: String): String = api.ujiAksesTanpaToken(baseUrl)

    suspend fun <T> withValidToken(
        baseUrl: String,
        currentSession: AuthSession,
        block: suspend (token: String) -> T
    ): T {
        return try {
            block(currentSession.accessToken)
        } catch (e: ApiException) {
            if (e.statusCode == 401 && currentSession.refreshToken.isNotBlank()) {
                try {
                    val (newAccess, newRefresh) =
                        api.refreshSession(baseUrl, currentSession.refreshToken)
                    store.perbaruiToken(newAccess, newRefresh)
                    block(newAccess)
                } catch (_: Exception) {
                    store.hapusSession()
                    throw e
                }
            } else {
                if (e.statusCode == 401) store.hapusSession()
                throw e
            }
        }
    }

    suspend fun ambilProfil(baseUrl: String, session: AuthSession): UserProfile =
        withValidToken(baseUrl, session) { token ->
            api.ambilProfil(baseUrl, token).also { store.perbaruiProfil(it) }
        }

    suspend fun ambilAdminOverview(baseUrl: String, session: AuthSession): AdminOverview =
        withValidToken(baseUrl, session) { token -> api.ambilAdminOverview(baseUrl, token) }

    suspend fun ambilCatatan(baseUrl: String, session: AuthSession): List<Catatan> =
        withValidToken(baseUrl, session) { token -> api.ambilSemuaCatatan(baseUrl, token) }

    suspend fun tambahCatatan(baseUrl: String, session: AuthSession, judul: String, isi: String) =
        withValidToken(baseUrl, session) { token -> api.tambahCatatan(baseUrl, token, judul, isi) }

    suspend fun ubahCatatan(baseUrl: String, session: AuthSession, catatan: Catatan) =
        withValidToken(baseUrl, session) { token -> api.ubahCatatan(baseUrl, token, catatan) }

    suspend fun hapusCatatan(baseUrl: String, session: AuthSession, id: Long) =
        withValidToken(baseUrl, session) { token -> api.hapusCatatan(baseUrl, token, id) }

    suspend fun ambilMataKuliah(baseUrl: String, session: AuthSession): List<MataKuliah> =
        withValidToken(baseUrl, session) { token -> api.ambilSemuaMataKuliah(baseUrl, token) }

    suspend fun tambahMataKuliah(baseUrl: String, session: AuthSession, nama: String, sks: Int) =
        withValidToken(baseUrl, session) { token -> api.tambahMataKuliah(baseUrl, token, nama, sks) }

    suspend fun hapusMataKuliah(baseUrl: String, session: AuthSession, id: Long) =
        withValidToken(baseUrl, session) { token -> api.hapusMataKuliah(baseUrl, token, id) }

    suspend fun ambilTugas(baseUrl: String, session: AuthSession): List<Tugas> =
        withValidToken(baseUrl, session) { token -> api.ambilSemuaTugas(baseUrl, token) }

    suspend fun tambahTugas(baseUrl: String, session: AuthSession, deskripsi: String) =
        withValidToken(baseUrl, session) { token -> api.tambahTugas(baseUrl, token, deskripsi) }

    suspend fun ubahStatusTugas(baseUrl: String, session: AuthSession, id: Long, selesai: Boolean) =
        withValidToken(baseUrl, session) { token -> api.ubahStatusTugas(baseUrl, token, id, selesai) }

    suspend fun hapusTugas(baseUrl: String, session: AuthSession, id: Long) =
        withValidToken(baseUrl, session) { token -> api.hapusTugas(baseUrl, token, id) }

    suspend fun simpanTampilkanIsi(tampilkan: Boolean) = store.simpanTampilkanIsi(tampilkan)
    suspend fun simpanApiBaseUrl(url: String) = store.simpanApiBaseUrl(url)
}
