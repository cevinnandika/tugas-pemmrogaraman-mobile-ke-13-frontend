# Tugas Pemrograman Mobile - Pertemuan 13 (Android Secured Client)

Aplikasi Android **Catatan Kuliah Secure** — lanjutan dari aplikasi REST API Pertemuan 12 dengan menambahkan lapisan **Security: Authentication (JWT Bearer Token)** dan **Authorization (RLS User Ownership + Role-Based Access Control)**.

- **NIM**: `241080200122`
- **Package Name (`applicationId`)**: `com.example.tugaspertemuan13_122` *(menggunakan 3 digit NIM terakhir: `122`)*
- **Live Secured Backend (Vercel)**: https://tugas-pertemuan-13-api-122.vercel.app
- **Web Demo & Security Tester**: https://tugas-pertemuan-13-api-122.vercel.app
- **Backend Repository**: https://github.com/cevinnandika/tugas-pemmrograman-mobile-ke-13-backend

## Arsitektur Keamanan

```text
[ Android App (com.example.tugaspertemuan13_122) ]
    │  1. Register / Login -> terima JWT access_token & refresh_token (DataStore)
    │  2. Setiap request data mengirim header: Authorization: Bearer <jwt>
    ▼
[ Vercel Serverless API (/api/*) ]
    │  3. requireAuth(): verifikasi JWT via Supabase Auth (gagal -> 401 Unauthorized)
    │  4. requireRole(): cek role di public.profiles (bukan admin -> 403 Forbidden)
    ▼
[ Supabase PostgreSQL + Strict RLS ]
       5. Row Level Security ((select auth.uid()) = user_id) mengisolasi data per pengguna
```

## Fitur Utama

1. **Authentication**
   - Halaman **Login** dan **Register** terintegrasi dengan Supabase Auth melalui backend Vercel.
   - Penyimpanan sesi token JWT (`access_token`, `refresh_token`, profil & role) di **Preferences DataStore** dengan **auto-refresh token** otomatis saat `401 Unauthorized`.
   - Tombol **Logout** yang mencabut sesi server dan menghapus token lokal.
   - Tombol **Tes Akses Tanpa Token (401)** di layar Login untuk demonstrasi langsung proteksi endpoint.
2. **Authorization**
   - **Per-User Ownership**: Setiap akun hanya dapat melihat, menambah, mengubah, dan menghapus **Catatan**, **Mata Kuliah**, dan **Tugas** miliknya sendiri.
   - **Role-Based Access Control (RBAC)**: Menampilkan badge role pengguna (`MAHASISWA` / `ADMIN`) serta tombol **Tes Endpoint Admin (`/api/admin/overview`)** di menu **Security** untuk mendemonstrasikan **`403 Forbidden`** vs **`200 OK`**.

## Cara Menjalankan

1. Buka folder `Tugaspertemuan13` di **Android Studio**.
2. Jalankan pada Emulator atau perangkat Android (URL backend default sudah mengarah ke `https://tugas-pertemuan-13-api-122.vercel.app`).
3. Coba tombol **Tes Akses Tanpa Token (401)** terlebih dahulu, lalu lakukan **Register / Login** untuk mulai mengelola data terproteksi.
