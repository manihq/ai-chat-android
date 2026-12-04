package com.maniramesh.aichat.data.repository

import com.maniramesh.aichat.data.remote.ApiResult
import com.maniramesh.aichat.data.remote.ChatApi
import com.maniramesh.aichat.data.remote.ChatResponse
import com.maniramesh.aichat.data.remote.ConversationDto
import com.maniramesh.aichat.data.remote.CreateConversationRequest
import com.maniramesh.aichat.data.remote.MessageDto
import com.maniramesh.aichat.data.remote.RenameConversationRequest
import com.maniramesh.aichat.data.remote.SendMessageRequest
import com.maniramesh.aichat.data.remote.safeApiCall
import retrofit2.HttpException

/**
 * Everything the chat screen needs from the backend. The interface lets tests
 * swap in a fake without a server.
 */
interface ChatRepository {
    suspend fun conversations(): ApiResult<List<ConversationDto>>
    suspend fun createConversation(): ApiResult<ConversationDto>
    suspend fun renameConversation(id: Int, title: String): ApiResult<ConversationDto>
    suspend fun deleteConversation(id: Int): ApiResult<Unit>
    suspend fun messages(conversationId: Int): ApiResult<List<MessageDto>>
    suspend fun sendMessage(conversationId: Int, content: String): ApiResult<ChatResponse>
}

class RemoteChatRepository(private val api: ChatApi) : ChatRepository {

    override suspend fun conversations() = safeApiCall { api.getConversations() }

    override suspend fun createConversation() = safeApiCall { api.createConversation(CreateConversationRequest()) }

    override suspend fun renameConversation(id: Int, title: String) =
        safeApiCall { api.renameConversation(id, RenameConversationRequest(title)) }

    override suspend fun deleteConversation(id: Int) = safeApiCall {
        val response = api.deleteConversation(id)
        if (!response.isSuccessful) throw HttpException(response)
    }

    override suspend fun messages(conversationId: Int) = safeApiCall { api.getMessages(conversationId) }

    override suspend fun sendMessage(conversationId: Int, content: String) =
        safeApiCall { api.sendMessage(conversationId, SendMessageRequest(content)) }
}
