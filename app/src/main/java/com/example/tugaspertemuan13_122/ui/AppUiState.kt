package com.example.tugaspertemuan13_122.ui

import com.example.tugaspertemuan13_122.BuildConfig
import com.example.tugaspertemuan13_122.data.Catatan
import com.example.tugaspertemuan13_122.data.MataKuliah
import com.example.tugaspertemuan13_122.data.Tugas
import com.example.tugaspertemuan13_122.data.UserProfileDto

data class AppUiState(
    val sudahLogin: Boolean = false,
    val user: UserProfileDto = UserProfileDto(),
    val modeRegister: Boolean = false,
    val namaAuthInput: String = "",
    val emailInput: String = "",
    val passwordInput: String = "",

    val tabAktif: TabAktif = TabAktif.CATATAN,
    val sedangMemuat: Boolean = false,
    val pesan: String? = null,
    val pesanError: Boolean = false,
    val hasilUjiSecurity: String? = null,

    val daftarCatatan: List<Catatan> = emptyList(),
    val daftarMataKuliah: List<MataKuliah> = emptyList(),
    val daftarTugas: List<Tugas> = emptyList(),

    // Form Catatan
    val judulInput: String = "",
    val isiInput: String = "",
    val catatanYangDiedit: Catatan? = null,

    // Form Mata Kuliah
    val namaMkInput: String = "",
    val sksMkInput: String = "3",

    // Form Tugas
    val deskripsiTugasInput: String = "",

    // Pengaturan
    val tampilkanIsi: Boolean = true,
    val apiUrlInput: String = BuildConfig.API_BASE_URL,
    val apiUrlTersimpan: String = BuildConfig.API_BASE_URL
) {
    val authFormValid: Boolean
        get() = emailInput.trim().contains("@") && passwordInput.length >= 6

    val sedangMengeditCatatan: Boolean get() = catatanYangDiedit != null
    val totalSks: Int get() = daftarMataKuliah.sumOf { it.sks }
}
