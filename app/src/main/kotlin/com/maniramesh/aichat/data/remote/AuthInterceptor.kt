package com.maniramesh.aichat.data.remote

import com.maniramesh.aichat.data.local.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds `Authorization: Bearer <token>` to every request once the user is logged in.
 *
 * If the server answers 401 to an authenticated request, the token is no longer valid
 * (expired, or the user was deleted), so it's cleared. The app watches the token and
 * returns to the login screen automatically.
 */
class AuthInterceptor(private val tokenStore: TokenStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        // OkHttp calls this on a background thread, so blocking briefly here is fine.
        // DataStore keeps the value in memory after the first read.
        val token = runBlocking { tokenStore.currentToken() }

        val request = if (token != null) {
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        } else {
            chain.request()
        }

        val response = chain.proceed(request)
        if (response.code == 401 && token != null) {
            runBlocking { tokenStore.clearIfCurrent(token) }
        }
        return response
    }
}
