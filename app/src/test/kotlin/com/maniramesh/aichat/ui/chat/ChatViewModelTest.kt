package com.maniramesh.aichat.ui.chat

import com.maniramesh.aichat.data.remote.ApiResult
import com.maniramesh.aichat.data.remote.ChatResponse
import com.maniramesh.aichat.data.remote.ConversationDto
import com.maniramesh.aichat.data.remote.MessageDto
import com.maniramesh.aichat.data.repository.ChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private val repository = FakeChatRepository()

    @Before
    fun setUp() {
        // viewModelScope runs on Dispatchers.Main; replace it with an immediate test dispatcher.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads conversations on start`() {
        repository.conversations += conversation(1, "Old chat")

        val viewModel = ChatViewModel(repository)

        assertEquals(listOf("Old chat"), viewModel.state.value.conversations.map { it.title })
    }

    @Test
    fun `first message creates a conversation and shows the reply`() {
        val viewModel = ChatViewModel(repository)

        viewModel.onInputChange("Hello")
        viewModel.sendMessage()

        val state = viewModel.state.value
        assertEquals(1, state.selectedConversationId)
        assertEquals(listOf("Hello", "Hi! How can I help?"), state.messages.map { it.text })
        assertEquals(listOf(true, false), state.messages.map { it.isFromUser })
        assertEquals("Hello", state.conversations.first().title)
        assertEquals("", state.input)
        assertFalse(state.isWaitingForReply)
    }

    @Test
    fun `a failed send puts the text back and shows the error`() {
        val viewModel = ChatViewModel(repository)
        repository.failSendWith = "The AI service is unavailable right now. Please try again."

        viewModel.onInputChange("Hello")
        viewModel.sendMessage()

        val state = viewModel.state.value
        assertEquals("Hello", state.input)
        assertEquals(emptyList<ChatMessage>(), state.messages)
        assertEquals("The AI service is unavailable right now. Please try again.", state.error)
    }

    @Test
    fun `blank messages are not sent`() {
        val viewModel = ChatViewModel(repository)

        viewModel.onInputChange("   ")
        viewModel.sendMessage()

        assertEquals(0, repository.sendCalls)
    }

    @Test
    fun `deleting the open chat starts a new one`() {
        repository.conversations += conversation(7, "Doomed")
        val viewModel = ChatViewModel(repository)
        viewModel.openConversation(7)

        viewModel.deleteConversation(7)

        val state = viewModel.state.value
        assertNull(state.selectedConversationId)
        assertEquals(emptyList<ConversationDto>(), state.conversations)
    }

    @Test
    fun `renaming updates the title in the list`() {
        repository.conversations += conversation(3, "Old title")
        val viewModel = ChatViewModel(repository)
        viewModel.openConversation(3)

        viewModel.renameConversation(3, "  New title  ")

        assertEquals("New title", viewModel.state.value.conversations.single().title)
        assertEquals("New title", viewModel.state.value.selectedTitle)
    }

    @Test
    fun `a failed rename keeps the old title and shows the error`() {
        repository.conversations += conversation(3, "Old title")
        repository.failRenameWith = "Conversation not found"
        val viewModel = ChatViewModel(repository)

        viewModel.renameConversation(3, "New title")

        assertEquals("Old title", viewModel.state.value.conversations.single().title)
        assertEquals("Conversation not found", viewModel.state.value.error)
    }

    @Test
    fun `a failed chat list load can be retried`() {
        repository.conversations += conversation(1, "Old chat")
        repository.failConversations = true
        val viewModel = ChatViewModel(repository)
        assertTrue(viewModel.state.value.conversationsFailed)

        repository.failConversations = false
        viewModel.loadConversations()

        assertFalse(viewModel.state.value.conversationsFailed)
        assertEquals(listOf("Old chat"), viewModel.state.value.conversations.map { it.title })
    }

    @Test
    fun `a chat that failed to load blocks sending until a retry succeeds`() {
        repository.conversations += conversation(5, "Notes")
        repository.failMessages = true
        val viewModel = ChatViewModel(repository)
        viewModel.openConversation(5)
        viewModel.onInputChange("Hello")

        assertTrue(viewModel.state.value.messagesFailed)
        assertFalse(viewModel.state.value.canSend)
        viewModel.sendMessage()
        assertEquals(0, repository.sendCalls)

        repository.failMessages = false
        viewModel.retryLoadMessages()

        assertFalse(viewModel.state.value.messagesFailed)
        assertEquals(listOf("Earlier question"), viewModel.state.value.messages.map { it.text })
        assertTrue(viewModel.state.value.canSend)
    }

    private fun conversation(id: Int, title: String) = ConversationDto(id, title, NOW, NOW)

    private class FakeChatRepository : ChatRepository {
        val conversations = mutableListOf<ConversationDto>()
        var failSendWith: String? = null
        var failRenameWith: String? = null
        var failConversations = false
        var failMessages = false
        var sendCalls = 0
        private var nextId = 1

        override suspend fun conversations(): ApiResult<List<ConversationDto>> =
            if (failConversations) ApiResult.Error("Can't reach the server.") else ApiResult.Success(conversations.toList())

        override suspend fun createConversation(): ApiResult<ConversationDto> {
            val created = ConversationDto(nextId++, "New chat", NOW, NOW)
            conversations += created
            return ApiResult.Success(created)
        }

        override suspend fun renameConversation(id: Int, title: String): ApiResult<ConversationDto> {
            failRenameWith?.let { return ApiResult.Error(it, 404) }
            val renamed = conversations.first { it.id == id }.copy(title = title)
            conversations[conversations.indexOfFirst { it.id == id }] = renamed
            return ApiResult.Success(renamed)
        }

        override suspend fun deleteConversation(id: Int): ApiResult<Unit> {
            conversations.removeAll { it.id == id }
            return ApiResult.Success(Unit)
        }

        override suspend fun messages(conversationId: Int): ApiResult<List<MessageDto>> = when {
            failMessages -> ApiResult.Error("Can't reach the server.")
            conversationId == 5 -> ApiResult.Success(listOf(MessageDto(50, "user", "Earlier question", NOW)))
            else -> ApiResult.Success(emptyList())
        }

        override suspend fun sendMessage(conversationId: Int, content: String): ApiResult<ChatResponse> {
            sendCalls++
            failSendWith?.let { return ApiResult.Error(it, 502) }
            return ApiResult.Success(
                ChatResponse(
                    userMessage = MessageDto(100, "user", content, NOW),
                    assistantMessage = MessageDto(101, "assistant", "Hi! How can I help?", NOW),
                    conversation = ConversationDto(conversationId, content, NOW, NOW),
                ),
            )
        }
    }

    private companion object {
        const val NOW = "2026-01-01T00:00:00"
    }
}
