package com.maniramesh.aichat.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maniramesh.aichat.data.remote.ApiResult
import com.maniramesh.aichat.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
)

/**
 * Shared by the login and register screens. On success the token is saved and
 * MainActivity switches to the chat screen on its own; nothing to navigate here.
 */
class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun onNameChange(value: String) = _state.update { it.copy(name = value, error = null) }
    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun login() {
        val s = _state.value
        val problem = when {
            s.email.isBlank() || s.password.isBlank() -> "Enter your email and password."
            else -> null
        }
        if (problem != null) return showError(problem)
        submit { authRepository.login(s.email, s.password) }
    }

    fun register() {
        val s = _state.value
        val problem = when {
            s.name.isBlank() -> "Enter your name."
            !EMAIL.matches(s.email.trim()) -> "Enter a valid email address."
            s.password.length < MIN_PASSWORD -> "Password must be at least $MIN_PASSWORD characters."
            else -> null
        }
        if (problem != null) return showError(problem)
        submit { authRepository.register(s.name, s.email, s.password) }
    }

    /** Clears the error and password when switching between login and register. */
    fun resetForm() = _state.update { it.copy(password = "", error = null) }

    private fun submit(action: suspend () -> ApiResult<*>) {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = action()
            _state.update {
                when (result) {
                    is ApiResult.Success -> it.copy(isLoading = false, password = "")
                    is ApiResult.Error -> it.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    private fun showError(message: String) = _state.update { it.copy(error = message) }

    private companion object {
        const val MIN_PASSWORD = 8
        val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}
