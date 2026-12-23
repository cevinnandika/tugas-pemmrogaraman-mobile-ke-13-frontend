package com.example.tugaspertemuan13_122.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- AUTH DTOs ---

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class RegisterRequest(
    val nama: String,
    val email: String,
    val password: String
)

@Serializable
data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class UserProfileDto(
    val id: String = "",
    val email: String = "",
    val nama: String = "",
    val role: String = "mahasiswa"
)

@Serializable
data class SessionDto(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("refresh_token") val refreshToken: String = "",
    @SerialName("expires_at") val expiresAt: Long = 0L,
    @SerialName("token_type") val tokenType: String = "Bearer"
)

@Serializable
data class AuthResponseDto(
    val message: String = "",
    @SerialName("requires_email_confirmation") val requiresEmailConfirmation: Boolean = false,
    val user: UserProfileDto? = null,
    val session: SessionDto? = null
)

@Serializable
data class RefreshResponseDto(
    val session: SessionDto
)

@Serializable
data class ProfileResponseDto(
    val user: UserProfileDto
)

@Serializable
data class MessageResponseDto(
    val message: String = ""
)

@Serializable
data class ErrorResponseDto(
    val error: String = "",
    val message: String = "",
    val code: String = ""
)

// --- ADMIN RBAC DTO ---

@Serializable
data class AdminSummaryDto(
    @SerialName("total_catatan") val totalCatatan: Int = 0,
    @SerialName("total_mata_kuliah") val totalMataKuliah: Int = 0,
    @SerialName("total_tugas") val totalTugas: Int = 0
)

@Serializable
data class AdminOverviewResponseDto(
    @SerialName("authorized_as") val authorizedAs: UserProfileDto? = null,
    val summary: AdminSummaryDto = AdminSummaryDto()
)

// --- CATATAN, MATA KULIAH, TUGAS DTOs ---

@Serializable
data class Catatan(
    val id: Long = 0,
    val judul: String = "",
    val isi: String = "",
    @SerialName("dibuat_pada") val dibuatPada: Long = System.currentTimeMillis()
)

@Serializable
data class CatatanRequest(
    val judul: String,
    val isi: String,
    @SerialName("dibuat_pada") val dibuatPada: Long = System.currentTimeMillis()
)

@Serializable
data class CatatanListResponse(val data: List<Catatan> = emptyList())

@Serializable
data class CatatanItemResponse(val data: Catatan)

@Serializable
data class MataKuliah(
    val id: Long = 0,
    val nama: String = "",
    val sks: Int = 0
)

@Serializable
data class MataKuliahRequest(
    val nama: String,
    val sks: Int
)

@Serializable
data class MataKuliahListResponse(val data: List<MataKuliah> = emptyList())

@Serializable
data class MataKuliahItemResponse(val data: MataKuliah)

@Serializable
data class Tugas(
    val id: Long = 0,
    val deskripsi: String = "",
    val selesai: Boolean = false
)

@Serializable
data class TugasCreateRequest(
    val deskripsi: String,
    val selesai: Boolean = false
)

@Serializable
data class TugasUpdateRequest(
    val selesai: Boolean
)

@Serializable
data class TugasListResponse(val data: List<Tugas> = emptyList())

@Serializable
data class TugasItemResponse(val data: Tugas)

@Serializable
data class DeleteResponseDto(
    val deleted: Boolean = false,
    val id: Long = 0
)

class SessionExpiredException(
    override val message: String = "Sesi habis (401 Unauthorized), silakan login ulang."
) : Exception(message)

class ForbiddenAccessException(
    override val message: String = "Akses ditolak (403 Forbidden)."
) : Exception(message)
