package com.maniramesh.aichat.data.repository

import com.maniramesh.aichat.data.local.TokenStore
import com.maniramesh.aichat.data.remote.ApiResult
import com.maniramesh.aichat.data.remote.ChatApi
import com.maniramesh.aichat.data.remote.LoginRequest
import com.maniramesh.aichat.data.remote.RegisterRequest
import com.maniramesh.aichat.data.remote.TokenResponse
import com.maniramesh.aichat.data.remote.UserDto
import com.maniramesh.aichat.data.remote.safeApiCall
import kotlinx.coroutines.flow.Flow

class AuthRepository(
    private val api: ChatApi,
    private val tokenStore: TokenStore,
) {
    /**
     * The current login token, or `null` when logged out. The UI switches between the
     * login screens and the chat based on this.
     */
    val session: Flow<String?> = tokenStore.token

    val userName: Flow<String?> = tokenStore.userName

    suspend fun login(email: String, password: String): ApiResult<UserDto> =
        saveSession(safeApiCall { api.login(LoginRequest(email.trim(), password)) })

    suspend fun register(name: String, email: String, password: String): ApiResult<UserDto> =
        saveSession(safeApiCall { api.register(RegisterRequest(email.trim(), password, name.trim())) })

    suspend fun currentUser(): ApiResult<UserDto> = safeApiCall { api.me() }

    suspend fun logout() {
        tokenStore.clear()
    }

    private suspend fun saveSession(result: ApiResult<TokenResponse>): ApiResult<UserDto> = when (result) {
        is ApiResult.Success -> {
            tokenStore.save(result.data.accessToken, result.data.user.name)
            ApiResult.Success(result.data.user)
        }
        is ApiResult.Error -> result
    }
}
