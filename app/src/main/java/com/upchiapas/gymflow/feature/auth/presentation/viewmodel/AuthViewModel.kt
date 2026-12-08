package com.upchiapas.gymflow.feature.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.gymflow.feature.auth.domain.model.UserRole
import com.upchiapas.gymflow.feature.auth.domain.repository.AuthRepository
import com.upchiapas.gymflow.feature.auth.presentation.state.AuthUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun checkSession(): Boolean = repository.hasValidSession()

    fun getCurrentRole(): UserRole = repository.getCurrentRole()

    fun login(correo: String, contrasena: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.login(correo, contrasena)
                _uiState.update { it.copy(isLoading = false, isSuccess = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = "Error: Credenciales inválidas o falla de red")
                }
            }
        }
    }

    fun register(nombre: String, correo: String, contrasena: String, rol: UserRole) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.register(nombre, correo, contrasena, rol)
                _uiState.update { it.copy(isLoading = false, isSuccess = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = "Error al registrar usuario")
                }
            }
        }
    }

    fun logout() {
        repository.logout()
        _uiState.update { AuthUiState() }
    }
}