package com.example.dam_t2ep.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dam_t2ep.domain.model.Operator
import com.example.dam_t2ep.domain.repository.OperatorRepository
import com.example.dam_t2ep.util.PasswordHasher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Outcome of a credential check.
 *
 * Field-level problems ("you left the user empty") are deliberately NOT modelled
 * here — deciding whether a form is filled in is a presentation concern and stays
 * in the screen. Only what the data layer can answer lives in this sealed type.
 */
sealed class AuthState {
    data object Idle : AuthState()
    data object Loading : AuthState()
    data class Success(val operator: Operator) : AuthState()
    data class Error(val message: String) : AuthState()
}

/** Outcome of creating a new operator account. */
sealed class RegisterState {
    data object Idle : RegisterState()
    data object Loading : RegisterState()
    data class Success(val operator: Operator) : RegisterState()
    data class Error(val message: String) : RegisterState()
}

class AuthViewModel(
    private val operatorRepository: OperatorRepository
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _registerState = MutableStateFlow<RegisterState>(RegisterState.Idle)
    val registerState: StateFlow<RegisterState> = _registerState.asStateFlow()

    fun login(username: String, password: String) {
        _authState.value = AuthState.Loading
        viewModelScope.launch {
            try {
                val found = operatorRepository.getOperatorByUsername(username.trim())
                if (found == null || !PasswordHasher.verify(password, found.salt, found.passwordHash)) {
                    _authState.value = AuthState.Error("Usuario o contraseña incorrectos")
                } else {
                    _authState.value = AuthState.Success(found)
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "No se pudo iniciar sesión")
            }
        }
    }

    /**
     * Creates an operator account.
     *
     * Only the cross-field rule (password confirmation) is enforced here; the
     * per-field rules are validated by the registration screen so it can mark the
     * offending field instead of showing a generic banner.
     */
    fun register(
        fullName: String,
        username: String,
        password: String,
        confirmPassword: String
    ) {
        if (password != confirmPassword) {
            _registerState.value = RegisterState.Error("Las contraseñas no coinciden")
            return
        }

        _registerState.value = RegisterState.Loading
        viewModelScope.launch {
            try {
                val cleanUsername = username.trim()
                if (operatorRepository.getOperatorByUsername(cleanUsername) != null) {
                    _registerState.value = RegisterState.Error("Este usuario ya existe")
                    return@launch
                }

                val salt = PasswordHasher.newSalt()
                val operator = Operator(
                    username = cleanUsername,
                    fullName = fullName.trim(),
                    passwordHash = PasswordHasher.hash(password, salt),
                    salt = salt,
                    createdAt = System.currentTimeMillis()
                )
                operatorRepository.insertOperator(operator)
                _registerState.value = RegisterState.Success(operator)
            } catch (e: Exception) {
                _registerState.value =
                    RegisterState.Error(e.message ?: "No se pudo completar el registro")
            }
        }
    }

    /** Clears a previous login error so the form stops showing a stale message. */
    fun clearLoginError() {
        if (_authState.value is AuthState.Error) _authState.value = AuthState.Idle
    }

    /** Clears a previous registration error. */
    fun clearRegisterError() {
        if (_registerState.value is RegisterState.Error) _registerState.value = RegisterState.Idle
    }

    fun logout() {
        _authState.value = AuthState.Idle
        _registerState.value = RegisterState.Idle
    }
}
