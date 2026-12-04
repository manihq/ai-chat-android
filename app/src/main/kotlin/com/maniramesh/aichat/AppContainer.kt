package com.maniramesh.aichat

import android.content.Context
import com.maniramesh.aichat.data.local.TokenStore
import com.maniramesh.aichat.data.remote.AuthInterceptor
import com.maniramesh.aichat.data.remote.ChatApi
import com.maniramesh.aichat.data.repository.AuthRepository
import com.maniramesh.aichat.data.repository.ChatRepository
import com.maniramesh.aichat.data.repository.RemoteChatRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Creates the app's shared objects in one place (simple manual dependency injection).
 * One instance lives in [AiChatApp].
 */
class AppContainer(context: Context) {

    val tokenStore = TokenStore(context)

    private val json = Json {
        ignoreUnknownKeys = true // new backend fields won't break older app versions
        explicitNulls = false
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(tokenStore))
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                // Log requests in debug builds only; never log tokens in release.
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
                redactHeader("Authorization")
            },
        )
        .connectTimeout(15, TimeUnit.SECONDS)
        // AI replies can take a while. The backend gives up on the AI after about 80 s
        // (40 s timeout, one retry), so wait a little longer than that.
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val api: ChatApi = Retrofit.Builder()
        .baseUrl(normalizedBaseUrl(BuildConfig.BASE_URL))
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ChatApi::class.java)

    val authRepository = AuthRepository(api, tokenStore)
    val chatRepository: ChatRepository = RemoteChatRepository(api)

    private fun normalizedBaseUrl(url: String): String = if (url.endsWith("/")) url else "$url/"
}
