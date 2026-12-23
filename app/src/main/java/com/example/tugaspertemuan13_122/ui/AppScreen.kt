package com.example.tugaspertemuan13_122.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tugaspertemuan13_122.data.Catatan
import com.example.tugaspertemuan13_122.data.UserProfileDto
import com.example.tugaspertemuan13_122.ui.theme.CatatanAuthTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AppScreen(viewModel: AppViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AppContent(state = state, onEvent = viewModel::onEvent)
}

@Composable
fun AppContent(
    state: AppUiState,
    onEvent: (AppEvent) -> Unit
) {
    if (!state.sudahLogin) {
        LayarAuth(state = state, onEvent = onEvent)
    } else {
        LayarUtama(state = state, onEvent = onEvent)
    }
}

@Composable
private fun LayarAuth(
    state: AppUiState,
    onEvent: (AppEvent) -> Unit
) {
    var showPassword by remember { mutableStateOf(false) }
    var tampilkanUrl by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Catatan Kuliah Secure", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Pertemuan 13 (NIM 122) • AES-256 Storage • JWT Bearer • FLAG_SECURE",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (state.sedangMemuat) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        PrimaryTabRow(selectedTabIndex = if (state.modeRegister) 1 else 0) {
            Tab(
                selected = !state.modeRegister,
                onClick = { onEvent(AppEvent.ModeRegisterBerubah(false)) },
                text = { Text("Login") }
            )
            Tab(
                selected = state.modeRegister,
                onClick = { onEvent(AppEvent.ModeRegisterBerubah(true)) },
                text = { Text("Register") }
            )
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.modeRegister) {
                    OutlinedTextField(
                        value = state.namaAuthInput,
                        onValueChange = { onEvent(AppEvent.NamaAuthBerubah(it)) },
                        label = { Text("Nama lengkap") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = state.emailInput,
                    onValueChange = { onEvent(AppEvent.EmailBerubah(it)) },
                    label = { Text("Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.passwordInput,
                    onValueChange = { onEvent(AppEvent.PasswordBerubah(it)) },
                    label = { Text("Password (min. 6 karakter)") },
                    visualTransformation = if (showPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        TextButton(onClick = { showPassword = !showPassword }) {
                            Text(if (showPassword) "Tutup" else "Lihat")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = { onEvent(AppEvent.SubmitAuth) },
                    enabled = state.authFormValid && !state.sedangMemuat,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.modeRegister) "Daftar Akun Baru" else "Masuk (Dapatkan JWT)")
                }
                if (!state.authFormValid && (state.emailInput.isNotEmpty() || state.passwordInput.isNotEmpty())) {
                    Text(
                        "Masukkan email valid (@) dan password minimal 6 karakter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        state.pesan?.let { pesan ->
            Text(
                text = pesan,
                color = if (state.pesanError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Demo Security (Authentication 401)", fontWeight = FontWeight.SemiBold)
                Text(
                    "Uji akses /api/catatan tanpa Bearer Token untuk membuktikan server menolak dengan HTTP 401 Unauthorized.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = { onEvent(AppEvent.UjiTanpaToken) },
                    enabled = !state.sedangMemuat,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tes Akses Tanpa Token (401)")
                }
                state.hasilUjiSecurity?.let { hasil ->
                    Text(
                        text = hasil,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        TextButton(onClick = { tampilkanUrl = !tampilkanUrl }) {
            Text(if (tampilkanUrl) "Sembunyikan URL Server" else "Server: ${state.apiUrlTersimpan}")
        }
        if (tampilkanUrl) {
            OutlinedTextField(
                value = state.apiUrlInput,
                onValueChange = { onEvent(AppEvent.ApiUrlBerubah(it)) },
                label = { Text("URL Backend HTTPS") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedButton(
                onClick = { onEvent(AppEvent.SimpanApiUrl) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simpan URL Backend")
            }
        }
    }
}

@Composable
private fun LayarUtama(
    state: AppUiState,
    onEvent: (AppEvent) -> Unit
) {
    var bukaPanelSecurity by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Catatan Kuliah Secure", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "AES-256 Token • AuthInterceptor • NIM 122",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { bukaPanelSecurity = !bukaPanelSecurity }) {
                Text(if (bukaPanelSecurity) "Sembunyikan" else "Security")
            }
            TextButton(onClick = { onEvent(AppEvent.Logout) }) {
                Text("Logout", color = MaterialTheme.colorScheme.error)
            }
        }

        // Dashboard Profil
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val namaTampil = state.user.nama.ifBlank { state.user.email }
                    Text(namaTampil, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${state.user.email} • Role: ${state.user.role.uppercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Token tersimpan di EncryptedSharedPreferences (AES-256)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                OutlinedButton(onClick = { onEvent(AppEvent.MuatUlang) }) {
                    Text("Sinkron")
                }
            }
        }

        if (bukaPanelSecurity) {
            KartuSecurityDanPermission(state = state, onEvent = onEvent)
        }

        if (state.sedangMemuat) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.pesan?.let { pesan ->
            Text(
                text = pesan,
                color = if (state.pesanError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }

        PrimaryTabRow(selectedTabIndex = state.tabAktif.ordinal) {
            TabAktif.entries.forEach { tab ->
                Tab(
                    selected = state.tabAktif == tab,
                    onClick = { onEvent(AppEvent.PilihTab(tab)) },
                    text = { Text(tab.label) }
                )
            }
        }

        when (state.tabAktif) {
            TabAktif.CATATAN -> BagianCatatan(state = state, onEvent = onEvent)
            TabAktif.MATA_KULIAH -> BagianMataKuliah(state = state, onEvent = onEvent)
            TabAktif.TUGAS -> BagianTugas(state = state, onEvent = onEvent)
        }
    }
}

@Composable
private fun KartuSecurityDanPermission(
    state: AppUiState,
    onEvent: (AppEvent) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Runtime Permission Kamera (Slide 10 & 23)
            CameraPermissionSection()

            HorizontalDivider()

            // 2. Uji Authorization RBAC (/api/admin/overview)
            Text("Uji Authorization (RBAC)", fontWeight = FontWeight.SemiBold)
            Text(
                "Endpoint /api/admin/overview hanya mengizinkan role ADMIN (MAHASISWA ditolak 403 Forbidden).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { onEvent(AppEvent.UjiAksesAdmin) },
                enabled = !state.sedangMemuat,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tes Endpoint Admin (/api/admin/overview)")
            }
            state.hasilUjiSecurity?.let { hasil ->
                val ditolak = hasil.contains("403") || hasil.contains("401") || hasil.startsWith("Error")
                Text(
                    text = hasil,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (ditolak) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tampilkan isi catatan", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.tampilkanIsi,
                    onCheckedChange = { onEvent(AppEvent.TampilkanIsiBerubah(it)) }
                )
            }
        }
    }
}

@Composable
private fun BagianCatatan(
    state: AppUiState,
    onEvent: (AppEvent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (state.sedangMengeditCatatan) "Mengubah catatan" else "Catatan baru (pribadi)",
            style = MaterialTheme.typography.titleMedium
        )
        OutlinedTextField(
            value = state.judulInput,
            onValueChange = { onEvent(AppEvent.JudulBerubah(it)) },
            label = { Text("Judul") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = state.isiInput,
            onValueChange = { onEvent(AppEvent.IsiBerubah(it)) },
            label = { Text("Isi catatan") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onEvent(AppEvent.SimpanCatatan) },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (state.sedangMengeditCatatan) "Perbarui" else "Simpan Catatan")
            }
            if (state.sedangMengeditCatatan) {
                TextButton(onClick = { onEvent(AppEvent.BatalUbahCatatan) }) {
                    Text("Batal")
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text("${state.daftarCatatan.size} catatan milik Anda", style = MaterialTheme.typography.titleMedium)

        if (state.daftarCatatan.isEmpty() && !state.sedangMemuat) {
            Text("Belum ada catatan pada akun ini.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            state.daftarCatatan.forEach { catatan ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(catatan.judul, fontWeight = FontWeight.SemiBold)
                        Text(
                            formatWaktu(catatan.dibuatPada),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.tampilkanIsi && catatan.isi.isNotBlank()) {
                            Text(catatan.isi, modifier = Modifier.padding(top = 4.dp))
                        }
                        Row {
                            TextButton(onClick = { onEvent(AppEvent.MulaiUbahCatatan(catatan)) }) {
                                Text("Ubah")
                            }
                            TextButton(onClick = { onEvent(AppEvent.HapusCatatan(catatan.id)) }) {
                                Text("Hapus")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BagianMataKuliah(
    state: AppUiState,
    onEvent: (AppEvent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Tambah Mata Kuliah", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = state.namaMkInput,
            onValueChange = { onEvent(AppEvent.NamaMkBerubah(it)) },
            label = { Text("Nama mata kuliah") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = state.sksMkInput,
            onValueChange = { onEvent(AppEvent.SksMkBerubah(it)) },
            label = { Text("Bobot SKS (1-12)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = { onEvent(AppEvent.TambahMataKuliah) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Simpan Mata Kuliah")
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
            "${state.daftarMataKuliah.size} mata kuliah • Total ${state.totalSks} SKS",
            style = MaterialTheme.typography.titleMedium
        )

        if (state.daftarMataKuliah.isEmpty() && !state.sedangMemuat) {
            Text("Belum ada mata kuliah pada akun ini.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            state.daftarMataKuliah.forEach { mk ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mk.nama, fontWeight = FontWeight.SemiBold)
                            Text("${mk.sks} SKS", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { onEvent(AppEvent.HapusMataKuliah(mk.id)) }) {
                            Text("Hapus")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BagianTugas(
    state: AppUiState,
    onEvent: (AppEvent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Tambah Tugas Kuliah", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = state.deskripsiTugasInput,
            onValueChange = { onEvent(AppEvent.DeskripsiTugasBerubah(it)) },
            label = { Text("Deskripsi tugas") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = { onEvent(AppEvent.TambahTugas) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Simpan Tugas")
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        val selesaiCount = state.daftarTugas.count { it.selesai }
        Text(
            "Daftar Tugas ($selesaiCount/${state.daftarTugas.size} selesai)",
            style = MaterialTheme.typography.titleMedium
        )

        if (state.daftarTugas.isEmpty() && !state.sedangMemuat) {
            Text("Belum ada tugas pada akun ini.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            state.daftarTugas.forEach { tugas ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = tugas.selesai,
                            onCheckedChange = { onEvent(AppEvent.ToggleTugas(tugas.id, it)) }
                        )
                        Text(
                            text = tugas.deskripsi,
                            modifier = Modifier.weight(1f),
                            textDecoration = if (tugas.selesai) {
                                TextDecoration.LineThrough
                            } else {
                                TextDecoration.None
                            }
                        )
                        TextButton(onClick = { onEvent(AppEvent.HapusTugas(tugas.id)) }) {
                            Text("Hapus")
                        }
                    }
                }
            }
        }
    }
}

private fun formatWaktu(epochMillis: Long): String {
    val pemformat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
    return pemformat.format(Date(epochMillis))
}

@Preview(showBackground = true, name = "Login Screen")
@Composable
private fun AuthPreview() {
    CatatanAuthTheme {
        AppContent(state = AppUiState(), onEvent = {})
    }
}

@Preview(showBackground = true, name = "Logged In Screen")
@Composable
private fun MainPreview() {
    CatatanAuthTheme {
        AppContent(
            state = AppUiState(
                sudahLogin = true,
                user = UserProfileDto(email = "cevin@kampus.ac.id", nama = "Cevin", role = "mahasiswa"),
                daftarCatatan = listOf(
                    Catatan(1, "Security API", "AES-256 + AuthInterceptor + FLAG_SECURE", 1_764_000_000_000)
                )
            ),
            onEvent = {}
        )
    }
}
