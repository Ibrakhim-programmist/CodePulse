package com.steppebyte.codepulse.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steppebyte.codepulse.data.repository.AuthRepository
import io.github.jan.supabase.auth.status.SessionStatus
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

    fun toggleMode() {
        _uiState.update {
            it.copy(isRegisterMode = !it.isRegisterMode, errorMessage = null)
        }
    }

    fun submit(email: String, password: String, username: String) {
        if (email.isBlank() || password.length < 6) {
            _uiState.update {
                it.copy(errorMessage = "Введите корректный email и пароль (минимум 6 символов)")
            }
            return
        }
        if (_uiState.value.isRegisterMode && username.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Укажите имя пользователя для рейтинга")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                if (_uiState.value.isRegisterMode) {
                    repository.signUp(email, password, username)
                } else {
                    repository.signIn(email, password)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Ошибка авторизации")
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
}