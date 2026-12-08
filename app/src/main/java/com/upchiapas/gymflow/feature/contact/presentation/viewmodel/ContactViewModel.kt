package com.upchiapas.gymflow.feature.contact.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.gymflow.core.data.local.TokenStorage
import com.upchiapas.gymflow.feature.contact.domain.repository.ContactRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactUiState(
    val nombreInicial: String = "",
    val correoInicial: String = "",
    val isLoading: Boolean = false,
    val mensajeExito: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class ContactViewModel @Inject constructor(
    private val repository: ContactRepository,
    tokenStorage: TokenStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ContactUiState(
            nombreInicial = tokenStorage.getUserName(),
            correoInicial = tokenStorage.getUserEmail()
        )
    )
    val uiState: StateFlow<ContactUiState> = _uiState.asStateFlow()

    fun enviarMensaje(nombre: String, correo: String, mensaje: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, mensajeExito = null) }
            try {
                val respuesta = repository.enviarMensaje(nombre, correo, mensaje)
                _uiState.update { it.copy(isLoading = false, mensajeExito = respuesta) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "No se pudo enviar el mensaje. Verifica tu conexión."
                    )
                }
            }
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeExito = null, errorMessage = null) }
    }
}