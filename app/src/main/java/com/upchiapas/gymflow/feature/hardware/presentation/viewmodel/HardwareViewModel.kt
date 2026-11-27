package com.upchiapas.gymflow.feature.hardware.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.gymflow.feature.hardware.domain.usecases.GuardarFotoProgresoUseCase
import com.upchiapas.gymflow.feature.hardware.domain.usecases.ObtenerRankingAmigosUseCase
import com.upchiapas.gymflow.feature.hardware.domain.usecases.VibrarDescansoUseCase
import com.upchiapas.gymflow.feature.hardware.presentation.state.HardwareUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HardwareViewModel @Inject constructor(
    private val vibrarDescansoUseCase: VibrarDescansoUseCase,
    private val guardarFotoProgresoUseCase: GuardarFotoProgresoUseCase,
    private val obtenerRankingAmigosUseCase: ObtenerRankingAmigosUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HardwareUiState())
    val uiState: StateFlow<HardwareUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun onSeleccionarTiempoDescanso(segundos: Int) {
        if (!_uiState.value.temporizadorActivo) {
            _uiState.update { it.copy(segundosDescansoElegidos = segundos) }
        }
    }

    fun onIniciarDescanso() {
        timerJob?.cancel()
        val totalSegundos = _uiState.value.segundosDescansoElegidos

        timerJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    temporizadorActivo = true,
                    segundosRestantes = totalSegundos,
                    mensajeAviso = null
                )
            }

            for (restante in totalSegundos downTo 1) {
                _uiState.update { it.copy(segundosRestantes = restante) }
                delay(1000L) // Suspende sin bloquear el hilo principal
            }

            // Al llegar a 0, activa el hardware (actuator)
            vibrarDescansoUseCase(600L)
            _uiState.update {
                it.copy(
                    temporizadorActivo = false,
                    segundosRestantes = 0,
                    mensajeAviso = "¡Descanso terminado! Siguiente serie."
                )
            }
        }
    }

    fun onCancelarDescanso() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                temporizadorActivo = false,
                segundosRestantes = 0
            )
        }
    }

    fun onFotoCapturada(bytes: ByteArray) {
        val ruta = guardarFotoProgresoUseCase(bytes)
        _uiState.update {
            it.copy(
                rutaFotoProgreso = ruta,
                mensajeAviso = "Foto de progreso guardada"
            )
        }
    }

    fun onCargarRankingContactos() {
        viewModelScope.launch {
            val ranking = obtenerRankingAmigosUseCase()
            _uiState.update {
                it.copy(
                    rankingAmigos = ranking,
                    mensajeAviso = if (ranking.size <= 1) "No se encontraron contactos con teléfono" else null
                )
            }
        }
    }

    fun onAvisoPermiso(mensaje: String) {
        _uiState.update { it.copy(mensajeAviso = mensaje) }
    }

    fun limpiarAviso() {
        _uiState.update { it.copy(mensajeAviso = null) }
    }
}