package com.example.tugaspertemuan13_122.data

import com.example.tugaspertemuan13_122.security.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp Interceptor yang otomatis menyisipkan header `Authorization: Bearer <token>`
 * pada setiap request Retrofit ke endpoint terproteksi.
 *
 * Endpoint publik (`/api/auth/login`, `/api/auth/register`, `/api/auth/refresh`, `/api/health`)
 * dan request dengan header `X-Skip-Auth: true` (untuk simulasi uji 401) dikecualikan.
 */
class AuthInterceptor(
    private val tokenManager: TokenManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath
        val skipAuthHeader = original.header("X-Skip-Auth") == "true"

        val builder = original.newBuilder().removeHeader("X-Skip-Auth")

        val isPublicAuthPath = path.endsWith("/auth/login") ||
            path.endsWith("/auth/register") ||
            path.endsWith("/auth/refresh") ||
            path.endsWith("/health")

        val token = tokenManager.getToken()
        if (!skipAuthHeader && !isPublicAuthPath && !token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }

        return chain.proceed(builder.build())
    }
}
