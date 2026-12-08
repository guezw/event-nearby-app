package ru.eventnearby.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.eventnearby.data.dto.UserDto
import ru.eventnearby.data.repository.AuthRepository

sealed interface LoginState {
    data object Idle : LoginState
    data object Loading : LoginState
    data class Error(val message: String) : LoginState
}

class LoginViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow<LoginState>(LoginState.Idle)
    val state: StateFlow<LoginState> = _state.asStateFlow()

    private val _loggedIn = MutableSharedFlow<UserDto>()
    val loggedIn: SharedFlow<UserDto> = _loggedIn.asSharedFlow()

    fun submit(
        email: String,
        password: String,
        displayName: String,
        isRegistration: Boolean
    ) {
        if (_state.value is LoginState.Loading) return

        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim()

        val localError = validate(cleanEmail, password, cleanName, isRegistration)
        if (localError != null) {
            _state.value = LoginState.Error(localError)
            return
        }

        viewModelScope.launch {
            _state.value = LoginState.Loading

            val result = if (isRegistration) {
                repository.register(cleanEmail, cleanName, password)
            } else {
                repository.login(cleanEmail, password)
            }

            result
                .onSuccess {
                    _state.value = LoginState.Idle
                    _loggedIn.emit(it)
                }
                .onFailure {
                    _state.value = LoginState.Error(friendly(it.message))
                }
        }
    }

    fun clearError() {
        if (_state.value is LoginState.Error) _state.value = LoginState.Idle
    }

    private fun validate(
        email: String,
        password: String,
        displayName: String,
        isRegistration: Boolean
    ): String? {
        if (!EMAIL.matches(email)) {
            return "Введите корректный адрес почты — например, name@example.com"
        }
        if (password.length < 6) {
            return "Пароль должен быть не короче 6 символов"
        }
        if (password.length > 72) {
            return "Пароль слишком длинный — не более 72 символов"
        }
        if (isRegistration) {
            if (displayName.length < 2) {
                return "Имя должно быть не короче 2 символов"
            }
            if (displayName.length > 40) {
                return "Имя слишком длинное — не более 40 символов"
            }
        }
        return null
    }

    private fun friendly(raw: String?): String {
        val message = raw.orEmpty()
        return when {
            message.contains("401") || message.contains("403") ->
                "Неверная почта или пароль"
            message.contains("409") ->
                "Такая почта уже зарегистрирована"
            message.contains("422") ->
                "Проверьте правильность заполнения полей"
            message.contains("timeout", ignoreCase = true) ->
                "Сервер не отвечает. Попробуйте ещё раз"
            message.isBlank() -> "Не удалось выполнить вход"
            else -> message
        }
    }

    companion object {
        private val EMAIL =
            Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        fun factory(repository: AuthRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                LoginViewModel(repository) as T
        }
    }
}