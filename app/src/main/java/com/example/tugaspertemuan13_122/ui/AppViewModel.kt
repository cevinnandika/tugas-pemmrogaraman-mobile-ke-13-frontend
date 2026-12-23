package com.example.tugaspertemuan13_122.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tugaspertemuan13_122.data.ApiClient
import com.example.tugaspertemuan13_122.data.ApiException
import com.example.tugaspertemuan13_122.data.AuthDataStore
import com.example.tugaspertemuan13_122.data.SecuredRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SecuredRepository(
        api = ApiClient(),
        store = AuthDataStore(application)
    )

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var inisialisasiSelesai = false
    private var tokenTerakhirDimuat = ""

    init {
        viewModelScope.launch {
            combine(
                repository.session,
                repository.tampilkanIsi,
                repository.apiBaseUrl
            ) { session, tampilkan, url ->
                Triple(session, tampilkan, url)
            }.collect { (session, tampilkan, url) ->
                val baruPertama = !inisialisasiSelesai
                inisialisasiSelesai = true

                _uiState.update { state ->
                    state.copy(
                        session = session,
                        tampilkanIsi = tampilkan,
                        apiUrlTersimpan = url,
                        apiUrlInput = if (baruPertama) url else state.apiUrlInput
                    )
                }

                if (session.isLoggedIn && session.accessToken != tokenTerakhirDimuat) {
                    tokenTerakhirDimuat = session.accessToken
                    muatSemuaData()
                } else if (!session.isLoggedIn) {
                    tokenTerakhirDimuat = ""
                    _uiState.update {
                        it.copy(
                            daftarCatatan = emptyList(),
                            daftarMataKuliah = emptyList(),
                            daftarTugas = emptyList()
                        )
                    }
                }
            }
        }
    }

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

            is AppEvent.TampilkanIsiBerubah -> viewModelScope.launch {
                repository.simpanTampilkanIsi(event.nilai)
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

        if (email.isBlank() || !email.contains("@")) {
            tampilkanPesan("Email tidak valid.", error = true)
            return
        }
        if (password.length < 6) {
            tampilkanPesan("Password minimal 6 karakter.", error = true)
            return
        }

        val url = state.apiUrlTersimpan
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesan = null) }
            try {
                val res = if (state.modeRegister) {
                    repository.register(url, nama, email, password)
                } else {
                    repository.login(url, email, password)
                }

                _uiState.update {
                    it.copy(
                        sedangMemuat = false,
                        passwordInput = "",
                        modeRegister = if (res.requiresEmailConfirmation) false else it.modeRegister,
                        pesan = res.message,
                        pesanError = false,
                        hasilUjiSecurity = null
                    )
                }
            } catch (e: Exception) {
                tampilkanPesan(formatError(e), error = true)
            }
        }
    }

    private fun logout() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            repository.logout(state.apiUrlTersimpan, state.session.accessToken)
            _uiState.update {
                it.copy(
                    sedangMemuat = false,
                    pesan = "Berhasil logout. Token JWT telah dihapus.",
                    pesanError = false,
                    hasilUjiSecurity = null
                )
            }
        }
    }

    private fun ujiTanpaToken() {
        val url = _uiState.value.apiUrlTersimpan
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, hasilUjiSecurity = null) }
            try {
                val hasil = repository.ujiAksesTanpaToken(url)
                _uiState.update { it.copy(sedangMemuat = false, hasilUjiSecurity = hasil) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(sedangMemuat = false, hasilUjiSecurity = "Error: ${e.message}")
                }
            }
        }
    }

    private fun ujiAksesAdmin() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, hasilUjiSecurity = null) }
            try {
                val overview = repository.ambilAdminOverview(state.apiUrlTersimpan, state.session)
                _uiState.update {
                    it.copy(
                        sedangMemuat = false,
                        hasilUjiSecurity = "HTTP 200 OK (ADMIN AUTHORIZED)\n" +
                            "Total Catatan: ${overview.totalCatatan} | " +
                            "Mata Kuliah: ${overview.totalMataKuliah} | " +
                            "Tugas: ${overview.totalTugas}"
                    )
                }
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        sedangMemuat = false,
                        hasilUjiSecurity = "HTTP ${e.statusCode} [${e.errorCode.ifBlank { "DENIED" }}]\n${e.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(sedangMemuat = false, hasilUjiSecurity = "Error: ${e.message}")
                }
            }
        }
    }

    private fun muatSemuaData() {
        val state = _uiState.value
        if (!state.sudahLogin) return
        val url = state.apiUrlTersimpan
        val session = state.session

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesan = null) }
            try {
                val profilDeferred = async { repository.ambilProfil(url, session) }
                val catatanDeferred = async { repository.ambilCatatan(url, session) }
                val mkDeferred = async { repository.ambilMataKuliah(url, session) }
                val tugasDeferred = async { repository.ambilTugas(url, session) }

                profilDeferred.await()
                _uiState.update {
                    it.copy(
                        sedangMemuat = false,
                        daftarCatatan = catatanDeferred.await(),
                        daftarMataKuliah = mkDeferred.await(),
                        daftarTugas = tugasDeferred.await(),
                        pesanError = false
                    )
                }
            } catch (e: Exception) {
                tampilkanPesan("Gagal memuat data: ${formatError(e)}", error = true)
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
        val url = state.apiUrlTersimpan
        val session = state.session
        val edit = state.catatanYangDiedit

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesan = null) }
            try {
                if (edit == null) {
                    repository.tambahCatatan(url, session, judul, isi)
                } else {
                    repository.ubahCatatan(url, session, edit.copy(judul = judul, isi = isi))
                }
                val terbaru = repository.ambilCatatan(url, session)
                _uiState.update {
                    it.copy(
                        sedangMemuat = false,
                        daftarCatatan = terbaru,
                        judulInput = "",
                        isiInput = "",
                        catatanYangDiedit = null,
                        pesan = if (edit == null) "Catatan tersimpan (terproteksi milik Anda)" else "Catatan diperbarui",
                        pesanError = false
                    )
                }
            } catch (e: Exception) {
                tampilkanPesan(formatError(e), error = true)
            }
        }
    }

    private fun hapusCatatan(id: Long) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            try {
                repository.hapusCatatan(state.apiUrlTersimpan, state.session, id)
                val terbaru = repository.ambilCatatan(state.apiUrlTersimpan, state.session)
                _uiState.update { s ->
                    val sedangEdit = s.catatanYangDiedit?.id == id
                    s.copy(
                        sedangMemuat = false,
                        daftarCatatan = terbaru,
                        catatanYangDiedit = if (sedangEdit) null else s.catatanYangDiedit,
                        judulInput = if (sedangEdit) "" else s.judulInput,
                        isiInput = if (sedangEdit) "" else s.isiInput,
                        pesan = "Catatan dihapus",
                        pesanError = false
                    )
                }
            } catch (e: Exception) {
                tampilkanPesan(formatError(e), error = true)
            }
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
            try {
                repository.tambahMataKuliah(state.apiUrlTersimpan, state.session, nama, sks)
                val terbaru = repository.ambilMataKuliah(state.apiUrlTersimpan, state.session)
                _uiState.update {
                    it.copy(
                        sedangMemuat = false,
                        daftarMataKuliah = terbaru,
                        namaMkInput = "",
                        sksMkInput = "3",
                        pesan = "Mata kuliah tersimpan",
                        pesanError = false
                    )
                }
            } catch (e: Exception) {
                tampilkanPesan(formatError(e), error = true)
            }
        }
    }

    private fun hapusMataKuliah(id: Long) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            try {
                repository.hapusMataKuliah(state.apiUrlTersimpan, state.session, id)
                val terbaru = repository.ambilMataKuliah(state.apiUrlTersimpan, state.session)
                _uiState.update {
                    it.copy(sedangMemuat = false, daftarMataKuliah = terbaru, pesan = "Mata kuliah dihapus", pesanError = false)
                }
            } catch (e: Exception) {
                tampilkanPesan(formatError(e), error = true)
            }
        }
    }

    private fun tambahTugas() {
        val state = _uiState.value
        val deskripsi = state.deskripsiTugasInput.trim()
        if (deskripsi.isBlank()) {
            tampilkanPesan("Deskripsi tugas wajib diisi.", error = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            try {
                repository.tambahTugas(state.apiUrlTersimpan, state.session, deskripsi)
                val terbaru = repository.ambilTugas(state.apiUrlTersimpan, state.session)
                _uiState.update {
                    it.copy(
                        sedangMemuat = false,
                        daftarTugas = terbaru,
                        deskripsiTugasInput = "",
                        pesan = "Tugas tersimpan",
                        pesanError = false
                    )
                }
            } catch (e: Exception) {
                tampilkanPesan(formatError(e), error = true)
            }
        }
    }

    private fun toggleTugas(id: Long, selesai: Boolean) {
        val state = _uiState.value
        viewModelScope.launch {
            try {
                repository.ubahStatusTugas(state.apiUrlTersimpan, state.session, id, selesai)
                val terbaru = repository.ambilTugas(state.apiUrlTersimpan, state.session)
                _uiState.update { it.copy(daftarTugas = terbaru, pesanError = false) }
            } catch (e: Exception) {
                tampilkanPesan(formatError(e), error = true)
            }
        }
    }

    private fun hapusTugas(id: Long) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            try {
                repository.hapusTugas(state.apiUrlTersimpan, state.session, id)
                val terbaru = repository.ambilTugas(state.apiUrlTersimpan, state.session)
                _uiState.update {
                    it.copy(sedangMemuat = false, daftarTugas = terbaru, pesan = "Tugas dihapus", pesanError = false)
                }
            } catch (e: Exception) {
                tampilkanPesan(formatError(e), error = true)
            }
        }
    }

    private fun simpanApiUrl() {
        val url = _uiState.value.apiUrlInput.trim().trimEnd('/')
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            tampilkanPesan("URL harus diawali http:// atau https://", error = true)
            return
        }
        viewModelScope.launch {
            repository.simpanApiBaseUrl(url)
            tampilkanPesan("URL backend disimpan: $url")
            if (_uiState.value.sudahLogin) muatSemuaData()
        }
    }

    private fun formatError(e: Exception): String = when (e) {
        is ApiException -> "HTTP ${e.statusCode}: ${e.message}"
        else -> e.message ?: "Terjadi kesalahan jaringan."
    }

    private fun tampilkanPesan(teks: String, error: Boolean = false) {
        _uiState.update { it.copy(sedangMemuat = false, pesan = teks, pesanError = error) }
    }
}
