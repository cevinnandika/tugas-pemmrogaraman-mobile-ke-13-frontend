package com.example.tugaspertemuan13_122.data

import com.example.tugaspertemuan13_122.security.TokenManager
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun createApi(baseUrl: String, tokenManager: TokenManager): AuthApiService {
        val normalized = baseUrl.trim().trimEnd('/') + "/"
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(tokenManager))
            .build()

        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AuthApiService::class.java)
    }

    fun parseErrorMessage(rawJson: String?): ErrorResponseDto {
        if (rawJson.isNullOrBlank()) return ErrorResponseDto()
        return runCatching { json.decodeFromString<ErrorResponseDto>(rawJson) }
            .getOrDefault(ErrorResponseDto())
    }
}
