package com.steppebyte.codepulse.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steppebyte.codepulse.data.repository.AuthRepository
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isRegisterMode: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    val sessionStatus: StateFlow<SessionStatus> = repository.sessionStatus

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun toggleMode() {
        setRegisterMode(!_uiState.value.isRegisterMode)
    }

    fun setRegisterMode(isRegister: Boolean) {
        if (_uiState.value.isRegisterMode == isRegister) return
        _uiState.update {
            it.copy(isRegisterMode = isRegister, errorMessage = null)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun submit(email: String, password: String, username: String) {
        val trimmedEmail = email.trim()
        val trimmedUsername = username.trim()
        val isRegister = _uiState.value.isRegisterMode

        if (isRegister && (trimmedUsername.length < 2 || trimmedUsername.length > 24)) {
            _uiState.update {
                it.copy(errorMessage = "Никнейм должен содержать от 2 до 24 символов")
            }
            return
        }

        if (trimmedEmail.isEmpty() || !emailRegex.matches(trimmedEmail)) {
            _uiState.update {
                it.copy(errorMessage = "Введите корректный адрес электронной почты")
            }
            return
        }

        if (isRegister && password.length < 6) {
            _uiState.update {
                it.copy(errorMessage = "Пароль должен содержать минимум 6 символов")
            }
            return
        }

        if (!isRegister && password.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Введите пароль")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                if (isRegister) {
                    repository.signUp(trimmedEmail, password, trimmedUsername)
                } else {
                    repository.signIn(trimmedEmail, password)
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update {
                    it.copy(errorMessage = mapAuthError(e))
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
        }
    }

    private fun mapAuthError(error: Throwable): String {
        val raw = error.message.orEmpty().lowercase()
        return when {
            "invalid login credentials" in raw || "invalid_credentials" in raw ->
                "Неверный email или пароль"
            "user already registered" in raw || "email_exists" in raw || "already exists" in raw ->
                "Аккаунт с таким email уже существует"
            "email not confirmed" in raw ->
                "Подтвердите email по ссылке из письма и попробуйте снова"
            "rate limit" in raw || "too many requests" in raw ->
                "Слишком много попыток. Подождите немного и повторите"
            "weak password" in raw || "password should be at least" in raw ->
                "Слишком слабый пароль — используйте минимум 6 символов"
            "duplicate key" in raw || "profiles_username" in raw ->
                "Этот никнейм уже занят"
            "unable to resolve host" in raw || "failed to connect" in raw || "timeout" in raw || "network" in raw ->
                "Нет связи с сервером. Проверьте подключение к интернету"
            else ->
                error.localizedMessage?.takeIf { it.isNotBlank() } ?: "Ошибка авторизации. Попробуйте ещё раз"
        }
    }
}