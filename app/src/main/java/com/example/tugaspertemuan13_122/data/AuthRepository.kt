package com.example.tugaspertemuan13_122.data

import com.example.tugaspertemuan13_122.security.TokenManager
import retrofit2.HttpException
import java.io.IOException

/**
 * Repository terpusat yang menghubungkan Retrofit + AuthInterceptor dengan TokenManager (AES-256).
 * Menangani:
 * - Penyimpanan JWT aman ke EncryptedSharedPreferences
 * - Auto-refresh token saat HTTP 401 Unauthorized, atau force re-login jika refresh gagal
 * - Pembedaan 403 Forbidden (RBAC) vs 401 Unauthorized (Session Expired)
 */
class AuthRepository(
    private val tokenManager: TokenManager
) {
    private var cachedUrl: String = ""
    private var cachedApi: AuthApiService? = null

    private fun api(): AuthApiService {
        val url = tokenManager.getApiBaseUrl()
        val existing = cachedApi
        if (existing != null && url == cachedUrl) return existing
        return RetrofitClient.createApi(url, tokenManager).also {
            cachedUrl = url
            cachedApi = it
        }
    }

    fun isLoggedIn(): Boolean = tokenManager.isLoggedIn()

    fun getCurrentProfile(): UserProfileDto = UserProfileDto(
        id = tokenManager.getUserId(),
        email = tokenManager.getUserEmail(),
        nama = tokenManager.getUserNama(),
        role = tokenManager.getUserRole()
    )

    fun getApiBaseUrl(): String = tokenManager.getApiBaseUrl()
    fun setApiBaseUrl(url: String) {
        tokenManager.setApiBaseUrl(url)
        cachedApi = null
    }

    fun getTampilkanIsi(): Boolean = tokenManager.getTampilkanIsi()
    fun setTampilkanIsi(value: Boolean) = tokenManager.setTampilkanIsi(value)

    suspend fun register(nama: String, email: String, password: String): Result<AuthResponseDto> =
        try {
            val res = api().register(RegisterRequest(nama = nama, email = email, password = password))
            val session = res.session
            val user = res.user
            if (session != null && session.accessToken.isNotBlank()) {
                tokenManager.saveSession(
                    accessToken = session.accessToken,
                    refreshToken = session.refreshToken,
                    userId = user?.id.orEmpty(),
                    email = user?.email ?: email,
                    nama = user?.nama ?: nama,
                    role = user?.role ?: "mahasiswa"
                )
            }
            Result.success(res)
        } catch (e: HttpException) {
            Result.failure(Exception(extractHttpError(e, "Registrasi gagal (${e.code()})")))
        } catch (_: IOException) {
            Result.failure(Exception("Tidak ada koneksi ke server."))
        }

    suspend fun login(email: String, password: String): Result<AuthResponseDto> =
        try {
            val res = api().login(LoginRequest(email = email, password = password))
            val session = res.session
            val user = res.user
            if (session != null && session.accessToken.isNotBlank()) {
                tokenManager.saveSession(
                    accessToken = session.accessToken,
                    refreshToken = session.refreshToken,
                    userId = user?.id.orEmpty(),
                    email = user?.email ?: email,
                    nama = user?.nama.orEmpty(),
                    role = user?.role ?: "mahasiswa"
                )
            }
            Result.success(res)
        } catch (e: HttpException) {
            Result.failure(Exception(extractHttpError(e, "Email atau password salah (${e.code()})")))
        } catch (_: IOException) {
            Result.failure(Exception("Tidak ada koneksi ke server."))
        }

    suspend fun logout() {
        runCatching { api().logout() }
        tokenManager.clearToken()
    }

    suspend fun simulateUnauthorized(): String = try {
        api().testUnauthorizedCatatan()
        "HTTP 200 (Tidak terproteksi)"
    } catch (e: HttpException) {
        val parsed = RetrofitClient.parseErrorMessage(e.response()?.errorBody()?.string())
        val msg = parsed.error.ifBlank { parsed.message }.ifBlank { "Unauthorized" }
        val codeTag = parsed.code.ifBlank { "UNAUTHORIZED" }
        "HTTP ${e.code()} [$codeTag]: $msg"
    } catch (e: Exception) {
        "Error jaringan: ${e.message}"
    }

    private suspend fun <T> executeProtected(block: suspend AuthApiService.() -> T): Result<T> {
        return try {
            Result.success(api().block())
        } catch (e: HttpException) {
            when (e.code()) {
                401 -> {
                    val refreshTok = tokenManager.getRefreshToken()
                    if (!refreshTok.isNullOrBlank()) {
                        try {
                            val refreshed = api().refresh(RefreshRequest(refreshTok))
                            tokenManager.updateTokens(
                                refreshed.session.accessToken,
                                refreshed.session.refreshToken
                            )
                            return Result.success(api().block())
                        } catch (_: Exception) {
                            tokenManager.clearToken()
                            return Result.failure(SessionExpiredException())
                        }
                    } else {
                        tokenManager.clearToken()
                        Result.failure(SessionExpiredException())
                    }
                }
                403 -> {
                    val msg = extractHttpError(e, "Akses ditolak (403 Forbidden).")
                    Result.failure(ForbiddenAccessException(msg))
                }
                else -> Result.failure(Exception(extractHttpError(e, "Error HTTP ${e.code()}")))
            }
        } catch (_: IOException) {
            Result.failure(Exception("Tidak ada koneksi ke server."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchProfile(): Result<UserProfileDto> = executeProtected {
        val dto = getProfile().user
        tokenManager.saveProfile(dto.id, dto.email, dto.nama, dto.role)
        dto
    }

    suspend fun fetchAdminOverview(): Result<AdminOverviewResponseDto> = executeProtected {
        getAdminOverview()
    }

    suspend fun fetchCatatan(): Result<List<Catatan>> = executeProtected { getCatatan().data }
    suspend fun createCatatan(judul: String, isi: String): Result<Catatan> = executeProtected {
        createCatatan(CatatanRequest(judul = judul, isi = isi)).data
    }
    suspend fun updateCatatan(catatan: Catatan): Result<Catatan> = executeProtected {
        updateCatatan(catatan.id, CatatanRequest(judul = catatan.judul, isi = catatan.isi)).data
    }
    suspend fun deleteCatatan(id: Long): Result<Unit> = executeProtected {
        deleteCatatan(id)
        Unit
    }

    suspend fun fetchMataKuliah(): Result<List<MataKuliah>> = executeProtected { getMataKuliah().data }
    suspend fun createMataKuliah(nama: String, sks: Int): Result<MataKuliah> = executeProtected {
        createMataKuliah(MataKuliahRequest(nama = nama, sks = sks)).data
    }
    suspend fun deleteMataKuliah(id: Long): Result<Unit> = executeProtected {
        deleteMataKuliah(id)
        Unit
    }

    suspend fun fetchTugas(): Result<List<Tugas>> = executeProtected { getTugas().data }
    suspend fun createTugas(deskripsi: String): Result<Tugas> = executeProtected {
        createTugas(TugasCreateRequest(deskripsi = deskripsi)).data
    }
    suspend fun toggleTugas(id: Long, selesai: Boolean): Result<Tugas> = executeProtected {
        updateTugas(id, TugasUpdateRequest(selesai = selesai)).data
    }
    suspend fun deleteTugas(id: Long): Result<Unit> = executeProtected {
        deleteTugas(id)
        Unit
    }

    private fun extractHttpError(e: HttpException, fallback: String): String {
        val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val parsed = RetrofitClient.parseErrorMessage(raw)
        return parsed.error.ifBlank { parsed.message }.ifBlank { fallback }
    }
}
