# Tugas Pemrograman Mobile - Pertemuan 13 (Android Secured Client)

Aplikasi Android **Catatan Kuliah Secure** yang mengimplementasikan **7 Pilar Keamanan Mobile** (Authentication, Credential, JWT Bearer Token + OkHttp Interceptor, Runtime Permission, Privacy by Design, EncryptedSharedPreferences AES-256, dan Data Protection).

- **NIM**: `241080200122`
- **Package Name (`applicationId`)**: `com.example.tugaspertemuan13_122` *(menggunakan 3 digit NIM terakhir: `122`)*
- **Live Secured Backend (Vercel)**: https://tugas-pertemuan-13-api-122.vercel.app
- **Web Demo & Security Tester**: https://tugas-pertemuan-13-api-122.vercel.app
- **Backend Repository**: https://github.com/cevinnandika/tugas-pemmrograman-mobile-ke-13-backend

## 7 Pilar Keamanan yang Diterapkan

1. **Authentication**: Halaman Login & Register dengan validasi form (`email` mengandung `@`, `password >= 6` karakter), toggle Lihat/Tutup password (`PasswordVisualTransformation`), tidak pernah menyimpan password plaintext di perangkat.
2. **Credential Protection**: URL API dikonfigurasi lewat `BuildConfig` (tidak hardcode secret key di kode/Git).
3. **Token & OkHttp Interceptor**: `data/AuthInterceptor.kt` otomatis menyisipkan header `Authorization: Bearer <jwt>` pada setiap request Retrofit, dilengkapi auto-refresh token & penanganan sesi habis (`401 Unauthorized` → kembali ke layar Login).
4. **Runtime Permission (Just-in-Time)**: `ui/PermissionHelper.kt` meminta izin `CAMERA` via `rememberLauncherForActivityResult`, menampilkan pesan ramah saat ditolak, dan tombol **Buka Pengaturan Aplikasi** (`Settings.ACTION_APPLICATION_DETAILS_SETTINGS`) jika ditolak permanen.
5. **Privacy by Design**: Minimisasi PII, tanpa `Log.d` token/password (anti Logcat leak), serta `android:allowBackup="false"`.
6. **Secure Storage (AES-256 + Android Keystore)**: `security/TokenManager.kt` memakai `EncryptedSharedPreferences` (`AES256_SIV` untuk key, `AES256_GCM` untuk value, `MasterKey` di Android Keystore) → tersimpan terenkripsi di `shared_prefs/secure_auth_prefs.xml`.
7. **Data Protection**:
   - `res/xml/network_security_config.xml` (`cleartextTrafficPermitted="false"` untuk production; HTTP hanya diizinkan ke `10.0.2.2` saat development).
   - `WindowManager.LayoutParams.FLAG_SECURE` di `MainActivity.kt` (mencegah screenshot, screen recording, dan preview di Recent Apps).
   - R8 Obfuscation + `proguard-rules.pro` siap untuk Release Build.

## Struktur Kode (`com.example.tugaspertemuan13_122`)

- `MainActivity.kt` — Memasang `FLAG_SECURE` dan tema Compose
- `security/TokenManager.kt` — Penyimpanan JWT terenkripsi AES-256 (`secure_auth_prefs.xml`)
- `data/AuthDto.kt` — DTO `@Serializable` (Kotlinx Serialization)
- `data/AuthInterceptor.kt` — OkHttp Interceptor penyisip `Authorization: Bearer <token>`
- `data/AuthApiService.kt` — Definisi endpoint Retrofit
- `data/RetrofitClient.kt` — Factory OkHttp + Retrofit + Kotlinx Serialization
- `data/AuthRepository.kt` — Manajemen sesi, auto-refresh `401`, RBAC `403`, dan CRUD terproteksi
- `ui/PermissionHelper.kt` — Runtime Permission Kamera + penanganan penolakan permanen
- `ui/AppUiState.kt`, `ui/AppEvent.kt`, `ui/AppViewModel.kt`, `ui/AppScreen.kt` — MVVM UI Jetpack Compose

## Checklist 5 Uji Keamanan Wajib

1. **Uji Login Salah**: Masukkan password salah → muncul pesan error, token tidak tersimpan.
2. **Uji Session Persistence**: Login sukses → tutup app dari Recent Apps → buka lagi → langsung masuk Dashboard.
3. **Uji Encrypted Storage (Device Explorer)**: Buka `/data/data/com.example.tugaspertemuan13_122/shared_prefs/secure_auth_prefs.xml` → key & value tampak teracak/terenkripsi AES-256.
4. **Uji Runtime Permission**: Klik tombol **Aktifkan Kamera** → tolak → cek pesan ramah (dan tombol **Buka Pengaturan Aplikasi** jika ditolak 2x).
5. **Uji `FLAG_SECURE`**: Coba ambil screenshot di Emulator/HP → ditolak / hasil layar hitam.

## Bukti Screenshot Pengujian

| 1. Halaman Login & Uji 401 Unauthorized | 2. Dashboard Profil, Permission & Uji RBAC 403 |
| :---: | :---: |
| ![Halaman Login](screenshots/01_login.png) | ![Dashboard Profil](screenshots/02_dashboard_profil.png) |

### 3. Bukti File XML Terenkripsi (`secure_auth_prefs.xml` di Device Explorer — AES-256)
![Bukti EncryptedSharedPreferences AES-256](screenshots/03_encrypted_xml.png)

### 4. Bukti Proteksi `FLAG_SECURE` (Screenshot Internal Android Otomatis Diblokir / Layar Hitam)
![Bukti FLAG_SECURE](screenshots/04_flag_secure.png)

