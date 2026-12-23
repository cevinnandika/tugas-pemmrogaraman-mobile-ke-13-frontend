package com.example.tugaspertemuan13_122.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface AuthApiService {

    // --- Authentication ---
    @POST("api/auth/register")
    suspend fun register(@Body req: RegisterRequest): AuthResponseDto

    @POST("api/auth/login")
    suspend fun login(@Body req: LoginRequest): AuthResponseDto

    @POST("api/auth/refresh")
    suspend fun refresh(@Body req: RefreshRequest): RefreshResponseDto

    @POST("api/auth/logout")
    suspend fun logout(): MessageResponseDto

    @GET("api/auth/me")
    suspend fun getProfile(): ProfileResponseDto

    // --- Simulasi Security 401 (tanpa header Authorization) ---
    @Headers("X-Skip-Auth: true")
    @GET("api/catatan")
    suspend fun testUnauthorizedCatatan(): CatatanListResponse

    // --- Authorization RBAC (Admin Only: 403 untuk mahasiswa, 200 untuk admin) ---
    @GET("api/admin/overview")
    suspend fun getAdminOverview(): AdminOverviewResponseDto

    // --- Protected CRUD: Catatan ---
    @GET("api/catatan")
    suspend fun getCatatan(): CatatanListResponse

    @POST("api/catatan")
    suspend fun createCatatan(@Body req: CatatanRequest): CatatanItemResponse

    @PUT("api/catatan/{id}")
    suspend fun updateCatatan(@Path("id") id: Long, @Body req: CatatanRequest): CatatanItemResponse

    @DELETE("api/catatan/{id}")
    suspend fun deleteCatatan(@Path("id") id: Long): DeleteResponseDto

    // --- Protected CRUD: Mata Kuliah ---
    @GET("api/mata-kuliah")
    suspend fun getMataKuliah(): MataKuliahListResponse

    @POST("api/mata-kuliah")
    suspend fun createMataKuliah(@Body req: MataKuliahRequest): MataKuliahItemResponse

    @DELETE("api/mata-kuliah/{id}")
    suspend fun deleteMataKuliah(@Path("id") id: Long): DeleteResponseDto

    // --- Protected CRUD: Tugas ---
    @GET("api/tugas")
    suspend fun getTugas(): TugasListResponse

    @POST("api/tugas")
    suspend fun createTugas(@Body req: TugasCreateRequest): TugasItemResponse

    @PUT("api/tugas/{id}")
    suspend fun updateTugas(@Path("id") id: Long, @Body req: TugasUpdateRequest): TugasItemResponse

    @DELETE("api/tugas/{id}")
    suspend fun deleteTugas(@Path("id") id: Long): DeleteResponseDto
}
