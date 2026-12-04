package com.maniramesh.aichat.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maniramesh.aichat.data.remote.ConversationDto
import kotlinx.coroutines.launch

private const val WIDE_SCREEN_DP = 840

/**
 * The main screen: chat history in a drawer, messages in the middle, input at the bottom.
 * On tablets and wide screens the history stays visible as a permanent sidebar.
 */
@Composable
fun ChatScreen(viewModel: ChatViewModel, userName: String?, onLogout: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isWideScreen = LocalConfiguration.current.screenWidthDp >= WIDE_SCREEN_DP
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var conversationToDelete by remember { mutableStateOf<ConversationDto?>(null) }
    var conversationToRename by remember { mutableStateOf<ConversationDto?>(null) }

    val sidebar: @Composable () -> Unit = {
        ChatHistorySidebar(
            conversations = state.conversations,
            selectedId = state.selectedConversationId,
            isLoading = state.isLoadingConversations,
            loadFailed = state.conversationsFailed,
            userName = userName,
            onNewChat = {
                viewModel.startNewChat()
                scope.launch { drawerState.close() }
            },
            onSelect = { conversation ->
                viewModel.openConversation(conversation.id)
                scope.launch { drawerState.close() }
            },
            onRename = { conversationToRename = it },
            onDelete = { conversationToDelete = it },
            onRetry = viewModel::loadConversations,
            onLogout = onLogout,
        )
    }

    val content: @Composable () -> Unit = {
        ChatContent(
            state = state,
            showMenuButton = !isWideScreen,
            onMenuClick = { scope.launch { drawerState.open() } },
            onNewChat = viewModel::startNewChat,
            onInputChange = viewModel::onInputChange,
            onSend = viewModel::sendMessage,
            onErrorShown = viewModel::errorShown,
            onRetryMessages = viewModel::retryLoadMessages,
        )
    }

    if (isWideScreen) {
        Row(Modifier.fillMaxSize()) {
            PermanentDrawerSheet(Modifier.widthIn(max = 300.dp)) { sidebar() }
            VerticalDivider()
            content()
        }
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = { ModalDrawerSheet(Modifier.widthIn(max = 320.dp)) { sidebar() } },
            content = content,
        )
    }

    conversationToRename?.let { conversation ->
        RenameDialog(
            currentTitle = conversation.title,
            onDismiss = { conversationToRename = null },
            onConfirm = { title ->
                viewModel.renameConversation(conversation.id, title)
                conversationToRename = null
            },
        )
    }

    conversationToDelete?.let { conversation ->
        AlertDialog(
            onDismissRequest = { conversationToDelete = null },
            title = { Text("Delete chat?") },
            text = { Text("\"${conversation.title}\" and all its messages will be deleted. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteConversation(conversation.id)
                    conversationToDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { conversationToDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatContent(
    state: ChatUiState,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    onNewChat: () -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onErrorShown: () -> Unit,
    onRetryMessages: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            onErrorShown()
        }
    }

    Scaffold(
        topBar = {
            Column {
                CenterAlignedTopAppBar(
                    title = {
                        Text(state.selectedTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = {
                        if (showMenuButton) {
                            IconButton(onClick = onMenuClick) {
                                Icon(Icons.Filled.Menu, contentDescription = "Chat history")
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = onNewChat) {
                            Icon(Icons.Filled.Create, contentDescription = "New chat")
                        }
                    },
                )
                if (state.isLoadingMessages) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Messages are capped at a comfortable reading width on big screens.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 800.dp)
                    .fillMaxWidth(),
            ) {
                if (state.messagesFailed) {
                    LoadFailed(onRetry = onRetryMessages)
                } else if (state.messages.isEmpty() && !state.isLoadingMessages) {
                    EmptyChat()
                } else {
                    MessageList(messages = state.messages, isWaitingForReply = state.isWaitingForReply)
                }
            }
            MessageInput(
                value = state.input,
                onValueChange = onInputChange,
                onSend = onSend,
                canSend = state.canSend,
                isSending = state.isWaitingForReply,
                modifier = Modifier.widthIn(max = 800.dp),
            )
        }
    }
}

@Composable
private fun EmptyChat() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("How can I help you today?", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Ask anything. Your chats are saved in the menu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun LoadFailed(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Couldn't load this chat", style = MaterialTheme.typography.titleMedium)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) { Text("Try again") }
    }
}

@Composable
private fun RenameDialog(currentTitle: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var title by remember { mutableStateOf(currentTitle) }
    val canSave = title.isNotBlank() && title.trim() != currentTitle

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename chat") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= MAX_TITLE_LENGTH) title = it },
                singleLine = true,
                label = { Text("Title") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (canSave) onConfirm(title) }),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title) }, enabled = canSave) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/** Matches the backend's limit on conversation titles. */
private const val MAX_TITLE_LENGTH = 200
