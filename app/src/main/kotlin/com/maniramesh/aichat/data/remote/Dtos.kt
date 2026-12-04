package com.maniramesh.aichat.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// These classes mirror the backend's JSON exactly (see app/schemas.py in ai-chat-backend).

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val name: String,
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String,
    val user: UserDto,
)

@Serializable
data class UserDto(
    val id: Int,
    val email: String,
    val name: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class CreateConversationRequest(
    val title: String? = null,
)

@Serializable
data class RenameConversationRequest(
    val title: String,
)

@Serializable
data class ConversationDto(
    val id: Int,
    val title: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
)

@Serializable
data class SendMessageRequest(
    val content: String,
)

@Serializable
data class MessageDto(
    val id: Int,
    val role: String,
    val content: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class ChatResponse(
    @SerialName("user_message") val userMessage: MessageDto,
    @SerialName("assistant_message") val assistantMessage: MessageDto,
    val conversation: ConversationDto,
)
