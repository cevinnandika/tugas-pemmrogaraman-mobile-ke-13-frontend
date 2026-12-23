package com.example.tugaspertemuan13_122.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Klien REST API dengan dukungan Authentication (JWT Bearer Token)
 * dan Authorization (Per-User Ownership + RBAC).
 */
class ApiClient {

    // --- PUBLIC / AUTHENTICATION ---

    suspend fun register(
        baseUrl: String,
        nama: String,
        email: String,
        password: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("nama", nama)
            .put("email", email)
            .put("password", password)
        val json = requestJson(baseUrl, "/api/auth/register", "POST", payload, token = null)
        parseAuthResult(json)
    }

    suspend fun login(
        baseUrl: String,
        email: String,
        password: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("email", email)
            .put("password", password)
        val json = requestJson(baseUrl, "/api/auth/login", "POST", payload, token = null)
        parseAuthResult(json)
    }

    suspend fun refreshSession(baseUrl: String, refreshToken: String): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().put("refresh_token", refreshToken)
            val json = requestJson(baseUrl, "/api/auth/refresh", "POST", payload, token = null)
            val session = json.getJSONObject("session")
            session.getString("access_token") to session.getString("refresh_token")
        }

    suspend fun logout(baseUrl: String, token: String) = withContext(Dispatchers.IO) {
        runCatching {
            requestJson(baseUrl, "/api/auth/logout", "POST", JSONObject(), token = token)
        }
        Unit
    }

    suspend fun ambilProfil(baseUrl: String, token: String): UserProfile =
        withContext(Dispatchers.IO) {
            val json = requestJson(baseUrl, "/api/auth/me", "GET", token = token)
            parseUser(json.getJSONObject("user"))
        }

    /**
     * Demo Security Authentication: memanggil /api/catatan TANPA Bearer token
     * untuk membuktikan server mengembalikan HTTP 401 Unauthorized.
     */
    suspend fun ujiAksesTanpaToken(baseUrl: String): String = withContext(Dispatchers.IO) {
        try {
            requestJson(baseUrl, "/api/catatan", "GET", token = null)
            "HTTP 200 (Tidak terproteksi)"
        } catch (e: ApiException) {
            "HTTP ${e.statusCode} [${e.errorCode.ifBlank { "UNAUTHORIZED" }}]: ${e.message}"
        }
    }

    /**
     * Demo Security Authorization (RBAC): memanggil /api/admin/overview dengan Bearer token.
     * Role 'mahasiswa' ditolak 403 Forbidden; role 'admin' mendapat 200 OK.
     */
    suspend fun ambilAdminOverview(baseUrl: String, token: String): AdminOverview =
        withContext(Dispatchers.IO) {
            val json = requestJson(baseUrl, "/api/admin/overview", "GET", token = token)
            val summary = json.getJSONObject("summary")
            AdminOverview(
                totalCatatan = summary.optInt("total_catatan", 0),
                totalMataKuliah = summary.optInt("total_mata_kuliah", 0),
                totalTugas = summary.optInt("total_tugas", 0)
            )
        }

    // --- CATATAN (PROTECTED) ---

    suspend fun ambilSemuaCatatan(baseUrl: String, token: String): List<Catatan> =
        withContext(Dispatchers.IO) {
            val json = requestJson(baseUrl, "/api/catatan", "GET", token = token)
            val array = json.optJSONArray("data") ?: JSONArray()
            buildList {
                for (i in 0 until array.length()) {
                    add(parseCatatan(array.getJSONObject(i)))
                }
            }
        }

    suspend fun tambahCatatan(
        baseUrl: String,
        token: String,
        judul: String,
        isi: String
    ): Catatan = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("judul", judul)
            .put("isi", isi)
            .put("dibuat_pada", System.currentTimeMillis())
        val json = requestJson(baseUrl, "/api/catatan", "POST", payload, token = token)
        parseCatatan(json.getJSONObject("data"))
    }

    suspend fun ubahCatatan(baseUrl: String, token: String, catatan: Catatan): Catatan =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("judul", catatan.judul)
                .put("isi", catatan.isi)
            val json =
                requestJson(baseUrl, "/api/catatan/${catatan.id}", "PUT", payload, token = token)
            parseCatatan(json.getJSONObject("data"))
        }

    suspend fun hapusCatatan(baseUrl: String, token: String, id: Long) =
        withContext(Dispatchers.IO) {
            requestJson(baseUrl, "/api/catatan/$id", "DELETE", token = token)
            Unit
        }

    // --- MATA KULIAH (PROTECTED) ---

    suspend fun ambilSemuaMataKuliah(baseUrl: String, token: String): List<MataKuliah> =
        withContext(Dispatchers.IO) {
            val json = requestJson(baseUrl, "/api/mata-kuliah", "GET", token = token)
            val array = json.optJSONArray("data") ?: JSONArray()
            buildList {
                for (i in 0 until array.length()) {
                    add(parseMataKuliah(array.getJSONObject(i)))
                }
            }
        }

    suspend fun tambahMataKuliah(
        baseUrl: String,
        token: String,
        nama: String,
        sks: Int
    ): MataKuliah = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("nama", nama).put("sks", sks)
        val json = requestJson(baseUrl, "/api/mata-kuliah", "POST", payload, token = token)
        parseMataKuliah(json.getJSONObject("data"))
    }

    suspend fun hapusMataKuliah(baseUrl: String, token: String, id: Long) =
        withContext(Dispatchers.IO) {
            requestJson(baseUrl, "/api/mata-kuliah/$id", "DELETE", token = token)
            Unit
        }

    // --- TUGAS (PROTECTED) ---

    suspend fun ambilSemuaTugas(baseUrl: String, token: String): List<Tugas> =
        withContext(Dispatchers.IO) {
            val json = requestJson(baseUrl, "/api/tugas", "GET", token = token)
            val array = json.optJSONArray("data") ?: JSONArray()
            buildList {
                for (i in 0 until array.length()) {
                    add(parseTugas(array.getJSONObject(i)))
                }
            }
        }

    suspend fun tambahTugas(baseUrl: String, token: String, deskripsi: String): Tugas =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().put("deskripsi", deskripsi).put("selesai", false)
            val json = requestJson(baseUrl, "/api/tugas", "POST", payload, token = token)
            parseTugas(json.getJSONObject("data"))
        }

    suspend fun ubahStatusTugas(
        baseUrl: String,
        token: String,
        id: Long,
        selesai: Boolean
    ): Tugas = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("selesai", selesai)
        val json = requestJson(baseUrl, "/api/tugas/$id", "PUT", payload, token = token)
        parseTugas(json.getJSONObject("data"))
    }

    suspend fun hapusTugas(baseUrl: String, token: String, id: Long) =
        withContext(Dispatchers.IO) {
            requestJson(baseUrl, "/api/tugas/$id", "DELETE", token = token)
            Unit
        }

    // --- PARSERS & HTTP ENGINE ---

    private fun parseAuthResult(json: JSONObject): AuthResult {
        val message = json.optString("message", "Berhasil")
        val requiresConfirm = json.optBoolean("requires_email_confirmation", false)
        val userObj = json.optJSONObject("user")
        val sessionObj = json.optJSONObject("session")
        val session = if (sessionObj != null && sessionObj.optString("access_token").isNotBlank()) {
            AuthSession(
                accessToken = sessionObj.optString("access_token", ""),
                refreshToken = sessionObj.optString("refresh_token", ""),
                user = userObj?.let(::parseUser) ?: UserProfile()
            )
        } else {
            null
        }
        return AuthResult(
            message = message,
            requiresEmailConfirmation = requiresConfirm,
            session = session
        )
    }

    private fun parseUser(obj: JSONObject): UserProfile = UserProfile(
        id = obj.optString("id", ""),
        email = obj.optString("email", ""),
        nama = obj.optString("nama", ""),
        role = obj.optString("role", "mahasiswa")
    )

    private fun parseCatatan(obj: JSONObject): Catatan = Catatan(
        id = obj.getLong("id"),
        judul = obj.optString("judul", ""),
        isi = obj.optString("isi", ""),
        dibuatPada = obj.optLong("dibuat_pada", System.currentTimeMillis())
    )

    private fun parseMataKuliah(obj: JSONObject): MataKuliah = MataKuliah(
        id = obj.getLong("id"),
        nama = obj.optString("nama", ""),
        sks = obj.optInt("sks", 0)
    )

    private fun parseTugas(obj: JSONObject): Tugas = Tugas(
        id = obj.getLong("id"),
        deskripsi = obj.optString("deskripsi", ""),
        selesai = obj.optBoolean("selesai", false)
    )

    private fun requestJson(
        baseUrl: String,
        endpoint: String,
        method: String,
        body: JSONObject? = null,
        token: String? = null
    ): JSONObject {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        if (!normalizedBase.startsWith("http://") && !normalizedBase.startsWith("https://")) {
            throw IOException("URL Backend harus diawali http:// atau https://")
        }

        val url = URL("$normalizedBase$endpoint")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        try {
            if (body != null) {
                conn.outputStream.use { os ->
                    os.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = if (text.isNotBlank()) {
                runCatching { JSONObject(text) }.getOrDefault(JSONObject())
            } else {
                JSONObject()
            }

            if (code !in 200..299) {
                val msg = json.optString("error")
                    .ifBlank { json.optString("message") }
                    .ifBlank { "Server mengembalikan HTTP $code" }
                throw ApiException(
                    statusCode = code,
                    message = msg,
                    errorCode = json.optString("code", "")
                )
            }

            return json
        } finally {
            conn.disconnect()
        }
    }
}
