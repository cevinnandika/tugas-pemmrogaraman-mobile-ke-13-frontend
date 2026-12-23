package com.example.tugaspertemuan13_122.ui

import com.example.tugaspertemuan13_122.data.Catatan

enum class TabAktif(val label: String) {
    CATATAN("Catatan"),
    MATA_KULIAH("Mata Kuliah"),
    TUGAS("Tugas")
}

sealed interface AppEvent {
    // Authentication
    data class ModeRegisterBerubah(val register: Boolean) : AppEvent
    data class NamaAuthBerubah(val nilai: String) : AppEvent
    data class EmailBerubah(val nilai: String) : AppEvent
    data class PasswordBerubah(val nilai: String) : AppEvent
    data object SubmitAuth : AppEvent
    data object Logout : AppEvent

    // Security demos
    data object UjiTanpaToken : AppEvent
    data object UjiAksesAdmin : AppEvent

    // Navigation & sync
    data class PilihTab(val tab: TabAktif) : AppEvent
    data object MuatUlang : AppEvent

    // Catatan
    data class JudulBerubah(val nilai: String) : AppEvent
    data class IsiBerubah(val nilai: String) : AppEvent
    data object SimpanCatatan : AppEvent
    data class MulaiUbahCatatan(val catatan: Catatan) : AppEvent
    data object BatalUbahCatatan : AppEvent
    data class HapusCatatan(val id: Long) : AppEvent

    // Mata Kuliah
    data class NamaMkBerubah(val nilai: String) : AppEvent
    data class SksMkBerubah(val nilai: String) : AppEvent
    data object TambahMataKuliah : AppEvent
    data class HapusMataKuliah(val id: Long) : AppEvent

    // Tugas
    data class DeskripsiTugasBerubah(val nilai: String) : AppEvent
    data object TambahTugas : AppEvent
    data class ToggleTugas(val id: Long, val selesai: Boolean) : AppEvent
    data class HapusTugas(val id: Long) : AppEvent

    // Pengaturan
    data class TampilkanIsiBerubah(val nilai: Boolean) : AppEvent
    data class ApiUrlBerubah(val nilai: String) : AppEvent
    data object SimpanApiUrl : AppEvent
}
