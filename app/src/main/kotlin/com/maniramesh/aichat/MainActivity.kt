package com.maniramesh.aichat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.maniramesh.aichat.ui.auth.AuthViewModel
import com.maniramesh.aichat.ui.auth.LoginScreen
import com.maniramesh.aichat.ui.auth.RegisterScreen
import com.maniramesh.aichat.ui.chat.ChatScreen
import com.maniramesh.aichat.ui.chat.ChatViewModel
import com.maniramesh.aichat.ui.theme.AiChatTheme
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AiChatApp).container

        setContent {
            AiChatTheme {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding()) {
                        AiChatRoot(container)
                    }
                }
            }
        }
    }
}

/**
 * Shows the login flow or the chat depending on whether a token is stored.
 * Logging in, logging out and an expired token all just change the stored token,
 * and this switches screens by itself.
 */
@Composable
private fun AiChatRoot(container: AppContainer) {
    // Starts as Loading until DataStore has been read, so a logged-in user never sees the login screen flash.
    val sessionFlow = remember(container) {
        container.authRepository.session.map { token ->
            if (token == null) SessionState.LoggedOut else SessionState.LoggedIn(token)
        }
    }
    val session by sessionFlow.collectAsStateWithLifecycle<SessionState>(initialValue = SessionState.Loading)

    when (val current = session) {
        SessionState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        SessionState.LoggedOut -> AuthFlow(container)
        is SessionState.LoggedIn -> ChatFlow(container, sessionKey = current.token.hashCode().toString())
    }
}

private sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val token: String) : SessionState
}

private object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
}

@Composable
private fun AuthFlow(container: AppContainer) {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory { initializer { AuthViewModel(container.authRepository) } },
    )

    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(
                viewModel = authViewModel,
                onGoToRegister = {
                    authViewModel.resetForm()
                    navController.navigate(Routes.REGISTER)
                },
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                viewModel = authViewModel,
                onGoToLogin = {
                    authViewModel.resetForm()
                    navController.popBackStack()
                },
            )
        }
    }
}

@Composable
private fun ChatFlow(container: AppContainer, sessionKey: String) {
    // A new key per login gives every session a fresh ViewModel, so after logging out
    // and in as someone else, the previous user's chats are never shown.
    val chatViewModel: ChatViewModel = viewModel(
        key = "chat-$sessionKey",
        factory = viewModelFactory { initializer { ChatViewModel(container.chatRepository) } },
    )
    val userName by container.authRepository.userName.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()

    ChatScreen(
        viewModel = chatViewModel,
        userName = userName,
        onLogout = { scope.launch { container.authRepository.logout() } },
    )
}
