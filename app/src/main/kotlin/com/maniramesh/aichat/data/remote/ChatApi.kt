package com.maniramesh.aichat.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * The backend's REST endpoints. Retrofit generates the implementation.
 * The JWT is added to every request by [AuthInterceptor], so it doesn't appear here.
 */
interface ChatApi {

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): TokenResponse

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): TokenResponse

    @GET("api/auth/me")
    suspend fun me(): UserDto

    @POST("api/conversations")
    suspend fun createConversation(@Body body: CreateConversationRequest): ConversationDto

    @GET("api/conversations")
    suspend fun getConversations(): List<ConversationDto>

    @PATCH("api/conversations/{id}")
    suspend fun renameConversation(
        @Path("id") id: Int,
        @Body body: RenameConversationRequest,
    ): ConversationDto

    // 204 No Content has no body, so this returns the raw Response.
    @DELETE("api/conversations/{id}")
    suspend fun deleteConversation(@Path("id") id: Int): Response<Unit>

    @POST("api/chat/{conversationId}/message")
    suspend fun sendMessage(
        @Path("conversationId") conversationId: Int,
        @Body body: SendMessageRequest,
    ): ChatResponse

    @GET("api/chat/{conversationId}/messages")
    suspend fun getMessages(@Path("conversationId") conversationId: Int): List<MessageDto>
}
