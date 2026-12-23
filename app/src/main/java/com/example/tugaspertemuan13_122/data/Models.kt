package com.example.tugaspertemuan13_122.data

data class UserProfile(
    val id: String = "",
    val email: String = "",
    val nama: String = "",
    val role: String = "mahasiswa"
)

data class AuthSession(
    val accessToken: String = "",
    val refreshToken: String = "",
    val user: UserProfile = UserProfile()
) {
    val isLoggedIn: Boolean get() = accessToken.isNotBlank()
}

data class AuthResult(
    val message: String,
    val requiresEmailConfirmation: Boolean,
    val session: AuthSession?
)

data class AdminOverview(
    val totalCatatan: Int,
    val totalMataKuliah: Int,
    val totalTugas: Int
)

data class Catatan(
    val id: Long = 0,
    val judul: String,
    val isi: String,
    val dibuatPada: Long = System.currentTimeMillis()
)

data class MataKuliah(
    val id: Long = 0,
    val nama: String,
    val sks: Int
)

data class Tugas(
    val id: Long = 0,
    val deskripsi: String,
    val selesai: Boolean = false
)

class ApiException(
    val statusCode: Int,
    override val message: String,
    val errorCode: String = ""
) : Exception(message)
