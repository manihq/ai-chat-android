package com.maniramesh.aichat.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maniramesh.aichat.data.remote.ApiResult
import com.maniramesh.aichat.data.remote.ConversationDto
import com.maniramesh.aichat.data.remote.MessageDto
import com.maniramesh.aichat.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A message as the screen shows it. `isPending` marks one that hasn't reached the server yet. */
data class ChatMessage(
    val id: Int,
    val isFromUser: Boolean,
    val text: String,
    val isPending: Boolean = false,
)

data class ChatUiState(
    val conversations: List<ConversationDto> = emptyList(),
    val selectedConversationId: Int? = null,
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val isLoadingConversations: Boolean = false,
    val isLoadingMessages: Boolean = false,
    val isWaitingForReply: Boolean = false,
    /** Shown once in a snackbar, then cleared with [ChatViewModel.errorShown]. */
    val error: String? = null,
) {
    val selectedTitle: String
        get() = conversations.firstOrNull { it.id == selectedConversationId }?.title ?: "New chat"

    val canSend: Boolean
        get() = input.isNotBlank() && !isWaitingForReply
}

class ChatViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    // Pending messages get negative ids so they never clash with the server's ids.
    private var nextTempId = -1

    init {
        loadConversations()
    }

    fun onInputChange(text: String) = _state.update { it.copy(input = text) }

    fun errorShown() = _state.update { it.copy(error = null) }

    fun loadConversations() {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingConversations = true) }
            when (val result = repository.conversations()) {
                is ApiResult.Success -> _state.update {
                    it.copy(conversations = result.data, isLoadingConversations = false)
                }
                is ApiResult.Error -> _state.update {
                    it.copy(isLoadingConversations = false, error = result.message)
                }
            }
        }
    }

    fun openConversation(id: Int) {
        if (id == _state.value.selectedConversationId) return
        _state.update { it.copy(selectedConversationId = id, messages = emptyList(), isLoadingMessages = true) }
        viewModelScope.launch {
            val result = repository.messages(id)
            // Ignore the result if the user already switched to another chat.
            if (_state.value.selectedConversationId != id) return@launch
            when (result) {
                is ApiResult.Success -> _state.update {
                    it.copy(messages = result.data.map(::toChatMessage), isLoadingMessages = false)
                }
                is ApiResult.Error -> _state.update { it.copy(isLoadingMessages = false, error = result.message) }
            }
        }
    }

    /**
     * Starts a fresh, empty chat. Like ChatGPT, the conversation is only created
     * on the server when the first message is sent, so empty chats don't pile up.
     */
    fun startNewChat() {
        _state.update { it.copy(selectedConversationId = null, messages = emptyList(), isLoadingMessages = false) }
    }

    fun sendMessage() {
        val text = _state.value.input.trim()
        if (text.isEmpty() || _state.value.isWaitingForReply) return

        val pending = ChatMessage(id = nextTempId--, isFromUser = true, text = text, isPending = true)
        _state.update {
            it.copy(input = "", messages = it.messages + pending, isWaitingForReply = true)
        }

        viewModelScope.launch {
            val conversationId = _state.value.selectedConversationId ?: createConversation() ?: run {
                restoreAfterFailure(pending, text)
                return@launch
            }

            when (val result = repository.sendMessage(conversationId, text)) {
                is ApiResult.Success -> {
                    val reply = result.data
                    _state.update { state ->
                        // Only touch the screen if the user is still looking at this chat.
                        val messages = if (state.selectedConversationId == conversationId) {
                            state.messages.filterNot { it.id == pending.id } +
                                toChatMessage(reply.userMessage) +
                                toChatMessage(reply.assistantMessage)
                        } else {
                            state.messages
                        }
                        state.copy(
                            messages = messages,
                            isWaitingForReply = false,
                            // Move the chat to the top of the list with its (possibly new) title.
                            conversations = listOf(reply.conversation) +
                                state.conversations.filterNot { it.id == reply.conversation.id },
                        )
                    }
                }
                is ApiResult.Error -> {
                    restoreAfterFailure(pending, text)
                    _state.update { it.copy(error = result.message) }
                }
            }
        }
    }

    fun deleteConversation(id: Int) {
        viewModelScope.launch {
            when (val result = repository.deleteConversation(id)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(conversations = it.conversations.filterNot { c -> c.id == id }) }
                    if (_state.value.selectedConversationId == id) startNewChat()
                }
                is ApiResult.Error -> _state.update { it.copy(error = result.message) }
            }
        }
    }

    private suspend fun createConversation(): Int? = when (val result = repository.createConversation()) {
        is ApiResult.Success -> {
            val conversation = result.data
            _state.update {
                it.copy(
                    selectedConversationId = conversation.id,
                    conversations = listOf(conversation) + it.conversations,
                )
            }
            conversation.id
        }
        is ApiResult.Error -> {
            _state.update { it.copy(error = result.message) }
            null
        }
    }

    /** Takes the unsent message off the screen and puts the text back in the input box. */
    private fun restoreAfterFailure(pending: ChatMessage, text: String) {
        _state.update {
            it.copy(
                messages = it.messages.filterNot { m -> m.id == pending.id },
                input = it.input.ifEmpty { text },
                isWaitingForReply = false,
            )
        }
    }

    private fun toChatMessage(dto: MessageDto) = ChatMessage(
        id = dto.id,
        isFromUser = dto.role == "user",
        text = dto.content,
    )
}
