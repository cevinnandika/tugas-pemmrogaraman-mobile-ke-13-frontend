package com.example.tugaspertemuan13_122.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tugaspertemuan13_122.data.AuthRepository
import com.example.tugaspertemuan13_122.data.ForbiddenAccessException
import com.example.tugaspertemuan13_122.data.SessionExpiredException
import com.example.tugaspertemuan13_122.security.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val tokenManager = TokenManager(application)
    private val repository = AuthRepository(tokenManager)

    private val _uiState = MutableStateFlow(AppUiState(sedangMemuat = true))
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val (loggedIn, profile, tampilkan, apiUrl) = withContext(Dispatchers.IO) {
                Quad(
                    repository.isLoggedIn(),
                    repository.getCurrentProfile(),
                    repository.getTampilkanIsi(),
                    repository.getApiBaseUrl()
                )
            }
            _uiState.update {
                it.copy(
                    sedangMemuat = false,
                    sudahLogin = loggedIn,
                    user = profile,
                    tampilkanIsi = tampilkan,
                    apiUrlInput = apiUrl,
                    apiUrlTersimpan = apiUrl
                )
            }
            if (loggedIn) {
                muatSemuaData()
            }
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    fun onEvent(event: AppEvent) {
        when (event) {
            is AppEvent.ModeRegisterBerubah ->
                _uiState.update { it.copy(modeRegister = event.register, pesan = null) }
            is AppEvent.NamaAuthBerubah ->
                _uiState.update { it.copy(namaAuthInput = event.nilai, pesan = null) }
            is AppEvent.EmailBerubah ->
                _uiState.update { it.copy(emailInput = event.nilai, pesan = null) }
            is AppEvent.PasswordBerubah ->
                _uiState.update { it.copy(passwordInput = event.nilai, pesan = null) }
            AppEvent.SubmitAuth -> submitAuth()
            AppEvent.Logout -> logout()

            AppEvent.UjiTanpaToken -> ujiTanpaToken()
            AppEvent.UjiAksesAdmin -> ujiAksesAdmin()

            is AppEvent.PilihTab ->
                _uiState.update { it.copy(tabAktif = event.tab, pesan = null) }
            AppEvent.MuatUlang -> muatSemuaData()

            is AppEvent.JudulBerubah ->
                _uiState.update { it.copy(judulInput = event.nilai, pesan = null) }
            is AppEvent.IsiBerubah ->
                _uiState.update { it.copy(isiInput = event.nilai, pesan = null) }
            AppEvent.SimpanCatatan -> simpanCatatan()
            is AppEvent.MulaiUbahCatatan -> _uiState.update {
                it.copy(
                    catatanYangDiedit = event.catatan,
                    judulInput = event.catatan.judul,
                    isiInput = event.catatan.isi,
                    pesan = null
                )
            }
            AppEvent.BatalUbahCatatan -> _uiState.update {
                it.copy(catatanYangDiedit = null, judulInput = "", isiInput = "", pesan = null)
            }
            is AppEvent.HapusCatatan -> hapusCatatan(event.id)

            is AppEvent.NamaMkBerubah ->
                _uiState.update { it.copy(namaMkInput = event.nilai, pesan = null) }
            is AppEvent.SksMkBerubah ->
                _uiState.update { it.copy(sksMkInput = event.nilai, pesan = null) }
            AppEvent.TambahMataKuliah -> tambahMataKuliah()
            is AppEvent.HapusMataKuliah -> hapusMataKuliah(event.id)

            is AppEvent.DeskripsiTugasBerubah ->
                _uiState.update { it.copy(deskripsiTugasInput = event.nilai, pesan = null) }
            AppEvent.TambahTugas -> tambahTugas()
            is AppEvent.ToggleTugas -> toggleTugas(event.id, event.selesai)
            is AppEvent.HapusTugas -> hapusTugas(event.id)

            is AppEvent.TampilkanIsiBerubah -> {
                repository.setTampilkanIsi(event.nilai)
                _uiState.update { it.copy(tampilkanIsi = event.nilai) }
            }
            is AppEvent.ApiUrlBerubah ->
                _uiState.update { it.copy(apiUrlInput = event.nilai, pesan = null) }
            AppEvent.SimpanApiUrl -> simpanApiUrl()
        }
    }

    private fun submitAuth() {
        val state = _uiState.value
        val email = state.emailInput.trim()
        val password = state.passwordInput
        val nama = state.namaAuthInput.trim()

        if (!email.contains("@")) {
            tampilkanPesan("Email harus valid dan mengandung '@'.", error = true)
            return
        }
        if (password.length < 6) {
            tampilkanPesan("Password minimal 6 karakter.", error = true)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesan = null) }
            val result = if (state.modeRegister) {
                repository.register(nama = nama, email = email, password = password)
            } else {
                repository.login(email = email, password = password)
            }

            result
                .onSuccess { res ->
                    val loggedInNow = repository.isLoggedIn()
                    _uiState.update {
                        it.copy(
                            sedangMemuat = false,
                            sudahLogin = loggedInNow,
                            user = repository.getCurrentProfile(),
                            passwordInput = "",
                            modeRegister = if (res.requiresEmailConfirmation) false else it.modeRegister,
                            pesan = res.message.ifBlank { "Berhasil masuk." },
                            pesanError = false,
                            hasilUjiSecurity = null
                        )
                    }
                    if (loggedInNow) muatSemuaData()
                }
                .onFailure { err ->
                    tampilkanPesan(err.message ?: "Autentikasi gagal.", error = true)
                }
        }
    }

    private fun logout() {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            repository.logout()
            _uiState.update {
                it.copy(
                    sedangMemuat = false,
                    sudahLogin = false,
                    user = repository.getCurrentProfile(),
                    daftarCatatan = emptyList(),
                    daftarMataKuliah = emptyList(),
                    daftarTugas = emptyList(),
                    pesan = "Berhasil logout. Token AES-256 telah dihapus dari EncryptedSharedPreferences.",
                    pesanError = false,
                    hasilUjiSecurity = null
                )
            }
        }
    }

    private fun ujiTanpaToken() {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, hasilUjiSecurity = null) }
            val hasil = repository.simulateUnauthorized()
            _uiState.update { it.copy(sedangMemuat = false, hasilUjiSecurity = hasil) }
        }
    }

    private fun ujiAksesAdmin() {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, hasilUjiSecurity = null) }
            repository.fetchAdminOverview()
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            sedangMemuat = false,
                            hasilUjiSecurity = "HTTP 200 OK (ADMIN AUTHORIZED)\n" +
                                "Total Catatan: ${res.summary.totalCatatan} | " +
                                "Mata Kuliah: ${res.summary.totalMataKuliah} | " +
                                "Tugas: ${res.summary.totalTugas}"
                        )
                    }
                }
                .onFailure { err ->
                    if (err is SessionExpiredException) {
                        tanganiSesiHabis(err.message)
                    } else {
                        val prefix = if (err is ForbiddenAccessException) "HTTP 403 [FORBIDDEN_ROLE]\n" else ""
                        _uiState.update {
                            it.copy(
                                sedangMemuat = false,
                                hasilUjiSecurity = "$prefix${err.message}"
                            )
                        }
                    }
                }
        }
    }

    private fun muatSemuaData() {
        if (!repository.isLoggedIn()) return
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesan = null) }
            val profileDef = async { repository.fetchProfile() }
            val catatanDef = async { repository.fetchCatatan() }
            val mkDef = async { repository.fetchMataKuliah() }
            val tugasDef = async { repository.fetchTugas() }

            val profileRes = profileDef.await()
            val catatanRes = catatanDef.await()
            val mkRes = mkDef.await()
            val tugasRes = tugasDef.await()

            val firstError = listOf(profileRes, catatanRes, mkRes, tugasRes)
                .firstNotNullOfOrNull { it.exceptionOrNull() }

            if (firstError is SessionExpiredException) {
                tanganiSesiHabis(firstError.message)
                return@launch
            }

            _uiState.update { state ->
                state.copy(
                    sedangMemuat = false,
                    user = profileRes.getOrElse { repository.getCurrentProfile() },
                    daftarCatatan = catatanRes.getOrElse { state.daftarCatatan },
                    daftarMataKuliah = mkRes.getOrElse { state.daftarMataKuliah },
                    daftarTugas = tugasRes.getOrElse { state.daftarTugas },
                    pesan = firstError?.message,
                    pesanError = firstError != null
                )
            }
        }
    }

    private fun simpanCatatan() {
        val state = _uiState.value
        val judul = state.judulInput.trim()
        val isi = state.isiInput.trim()
        if (judul.isBlank()) {
            tampilkanPesan("Judul catatan tidak boleh kosong.", error = true)
            return
        }
        val edit = state.catatanYangDiedit

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesan = null) }
            val saveRes = if (edit == null) {
                repository.createCatatan(judul, isi)
            } else {
                repository.updateCatatan(edit.copy(judul = judul, isi = isi))
            }

            saveRes
                .onSuccess {
                    val listRes = repository.fetchCatatan()
                    _uiState.update { s ->
                        s.copy(
                            sedangMemuat = false,
                            daftarCatatan = listRes.getOrElse { s.daftarCatatan },
                            judulInput = "",
                            isiInput = "",
                            catatanYangDiedit = null,
                            pesan = if (edit == null) "Catatan tersimpan (terproteksi JWT + RLS)" else "Catatan diperbarui",
                            pesanError = false
                        )
                    }
                }
                .onFailure { tanganiErrorOperasi(it) }
        }
    }

    private fun hapusCatatan(id: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            repository.deleteCatatan(id)
                .onSuccess {
                    val listRes = repository.fetchCatatan()
                    _uiState.update { s ->
                        val sedangEdit = s.catatanYangDiedit?.id == id
                        s.copy(
                            sedangMemuat = false,
                            daftarCatatan = listRes.getOrElse { s.daftarCatatan },
                            catatanYangDiedit = if (sedangEdit) null else s.catatanYangDiedit,
                            judulInput = if (sedangEdit) "" else s.judulInput,
                            isiInput = if (sedangEdit) "" else s.isiInput,
                            pesan = "Catatan dihapus",
                            pesanError = false
                        )
                    }
                }
                .onFailure { tanganiErrorOperasi(it) }
        }
    }

    private fun tambahMataKuliah() {
        val state = _uiState.value
        val nama = state.namaMkInput.trim()
        val sks = state.sksMkInput.trim().toIntOrNull()
        if (nama.isBlank()) {
            tampilkanPesan("Nama mata kuliah wajib diisi.", error = true)
            return
        }
        if (sks == null || sks !in 1..12) {
            tampilkanPesan("SKS harus berupa angka 1-12.", error = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            repository.createMataKuliah(nama, sks)
                .onSuccess {
                    val listRes = repository.fetchMataKuliah()
                    _uiState.update { s ->
                        s.copy(
                            sedangMemuat = false,
                            daftarMataKuliah = listRes.getOrElse { s.daftarMataKuliah },
                            namaMkInput = "",
                            sksMkInput = "3",
                            pesan = "Mata kuliah tersimpan",
                            pesanError = false
                        )
                    }
                }
                .onFailure { tanganiErrorOperasi(it) }
        }
    }

    private fun hapusMataKuliah(id: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            repository.deleteMataKuliah(id)
                .onSuccess {
                    val listRes = repository.fetchMataKuliah()
                    _uiState.update { s ->
                        s.copy(
                            sedangMemuat = false,
                            daftarMataKuliah = listRes.getOrElse { s.daftarMataKuliah },
                            pesan = "Mata kuliah dihapus",
                            pesanError = false
                        )
                    }
                }
                .onFailure { tanganiErrorOperasi(it) }
        }
    }

    private fun tambahTugas() {
        val deskripsi = _uiState.value.deskripsiTugasInput.trim()
        if (deskripsi.isBlank()) {
            tampilkanPesan("Deskripsi tugas wajib diisi.", error = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            repository.createTugas(deskripsi)
                .onSuccess {
                    val listRes = repository.fetchTugas()
                    _uiState.update { s ->
                        s.copy(
                            sedangMemuat = false,
                            daftarTugas = listRes.getOrElse { s.daftarTugas },
                            deskripsiTugasInput = "",
                            pesan = "Tugas tersimpan",
                            pesanError = false
                        )
                    }
                }
                .onFailure { tanganiErrorOperasi(it) }
        }
    }

    private fun toggleTugas(id: Long, selesai: Boolean) {
        viewModelScope.launch {
            repository.toggleTugas(id, selesai)
                .onSuccess {
                    val listRes = repository.fetchTugas()
                    _uiState.update { s ->
                        s.copy(
                            daftarTugas = listRes.getOrElse { s.daftarTugas },
                            pesanError = false
                        )
                    }
                }
                .onFailure { tanganiErrorOperasi(it) }
        }
    }

    private fun hapusTugas(id: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            repository.deleteTugas(id)
                .onSuccess {
                    val listRes = repository.fetchTugas()
                    _uiState.update { s ->
                        s.copy(
                            sedangMemuat = false,
                            daftarTugas = listRes.getOrElse { s.daftarTugas },
                            pesan = "Tugas dihapus",
                            pesanError = false
                        )
                    }
                }
                .onFailure { tanganiErrorOperasi(it) }
        }
    }

    private fun simpanApiUrl() {
        val url = _uiState.value.apiUrlInput.trim().trimEnd('/')
        if (!url.startsWith("https://") && !url.startsWith("http://10.0.2.2")) {
            tampilkanPesan(
                "Demi keamanan (Network Security Config), gunakan https:// (atau http://10.0.2.2 untuk emulator).",
                error = true
            )
            return
        }
        repository.setApiBaseUrl(url)
        _uiState.update {
            it.copy(apiUrlTersimpan = url, pesan = "URL backend disimpan: $url", pesanError = false)
        }
        if (_uiState.value.sudahLogin) muatSemuaData()
    }

    private fun tanganiErrorOperasi(err: Throwable) {
        if (err is SessionExpiredException) {
            tanganiSesiHabis(err.message)
        } else {
            tampilkanPesan(err.message ?: "Terjadi kesalahan.", error = true)
        }
    }

    private fun tanganiSesiHabis(pesan: String) {
        _uiState.update {
            it.copy(
                sedangMemuat = false,
                sudahLogin = false,
                daftarCatatan = emptyList(),
                daftarMataKuliah = emptyList(),
                daftarTugas = emptyList(),
                pesan = pesan,
                pesanError = true
            )
        }
    }

    private fun tampilkanPesan(teks: String, error: Boolean = false) {
        _uiState.update { it.copy(sedangMemuat = false, pesan = teks, pesanError = error) }
    }
}
