package com.upchiapas.gymflow.feature.rutina.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.gymflow.feature.rutina.data.local.EntrenamientoLocalStorage
import com.upchiapas.gymflow.feature.rutina.data.repository.RutinaRepository
import com.upchiapas.gymflow.feature.rutina.domain.model.EjercicioRutina
import com.upchiapas.gymflow.feature.rutina.domain.model.Rutina
import com.upchiapas.gymflow.feature.rutina.domain.model.SerieEjecucion
import com.upchiapas.gymflow.feature.rutina.presentation.state.RutinaUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RutinaViewModel @Inject constructor(
    private val repository: RutinaRepository,
    private val localStorage: EntrenamientoLocalStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(RutinaUiState())
    val uiState: StateFlow<RutinaUiState> = _uiState.asStateFlow()

    init {
        loadRutinas()
        cargarFotosProgreso()
    }

    fun loadRutinas() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, operacionExitosa = false) }
            try {
                val lista = repository.getRutinas()
                _uiState.update { it.copy(isLoading = false, rutinas = lista) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Error al cargar rutinas: ${e.message}") }
            }
        }
    }

    fun cargarFotosProgreso() {
        val fotos = localStorage.obtenerFotosProgreso()
        _uiState.update { it.copy(fotosProgreso = fotos) }
    }

    fun registrarFotoEnGaleria(rutaArchivo: String) {
        val nombreRutina = _uiState.value.rutinaActivaDetalle?.nombre ?: "Entrenamiento"
        localStorage.guardarFotoProgreso(rutaArchivo, nombreRutina)
        cargarFotosProgreso()
    }

    fun createRutinaConEjercicios(rutina: Rutina, ejercicios: List<EjercicioRutina>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val creada = repository.createRutina(rutina)
                val clave = creada.id.ifBlank { rutina.nombre }
                localStorage.guardarEjerciciosDeRutina(clave, ejercicios)

                val listaActualizada = repository.getRutinas()
                listaActualizada.find { it.nombre == rutina.nombre }?.let { servidor ->
                    localStorage.guardarEjerciciosDeRutina(servidor.id, ejercicios)
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        operacionExitosa = true,
                        rutinas = listaActualizada
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Error al crear: ${e.message}") }
            }
        }
    }

    fun updateRutinaConEjercicios(rutina: Rutina, ejercicios: List<EjercicioRutina>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.updateRutina(rutina)
                localStorage.guardarEjerciciosDeRutina(rutina.id, ejercicios)

                val listaActualizada = repository.getRutinas()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        operacionExitosa = true,
                        rutinas = listaActualizada
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Error al actualizar: ${e.message}") }
            }
        }
    }

    fun updateRutina(rutina: Rutina) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.updateRutina(rutina)
                val listaActualizada = repository.getRutinas()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        operacionExitosa = true,
                        rutinas = listaActualizada
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Error al actualizar: ${e.message}") }
            }
        }
    }

    fun deleteRutina(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.deleteRutina(id)
                localStorage.eliminarDatosDeRutina(id)
                _uiState.update { it.copy(isLoading = false, operacionExitosa = true) }
                loadRutinas()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Error al eliminar") }
            }
        }
    }

    // --- FLUJO DE ENTRENAMIENTO ACTIVO ---

    fun iniciarSesionEntrenamiento(rutinaId: String) {
        val rutina = _uiState.value.rutinas.find { it.id == rutinaId } ?: return
        val ejercicios = localStorage.obtenerEjerciciosConHistorial(
            rutinaId = rutina.id,
            nombreRutinaFallback = rutina.nombre,
            grupoFallback = rutina.grupoMuscular,
            seriesFallback = rutina.series
        )
        _uiState.update {
            it.copy(
                rutinaActivaDetalle = rutina,
                ejerciciosEntrenamiento = ejercicios,
                ejercicioActualIndex = 0,
                operacionExitosa = false
            )
        }
    }

    fun limpiarSesionEntrenamiento() {
        _uiState.update {
            it.copy(
                rutinaActivaDetalle = null,
                ejerciciosEntrenamiento = emptyList(),
                ejercicioActualIndex = 0
            )
        }
    }

    fun obtenerEjerciciosGuardados(rutina: Rutina): List<EjercicioRutina> {
        return localStorage.obtenerEjerciciosConHistorial(
            rutinaId = rutina.id,
            nombreRutinaFallback = rutina.nombre,
            grupoFallback = rutina.grupoMuscular,
            seriesFallback = rutina.series
        )
    }

    fun seleccionarEjercicio(index: Int) {
        _uiState.update { state ->
            if (index in state.ejerciciosEntrenamiento.indices) {
                state.copy(ejercicioActualIndex = index)
            } else state
        }
    }

    fun agregarSerieExtra(ejercicioId: String) {
        _uiState.update { state ->
            val actualizados = state.ejerciciosEntrenamiento.map { ejercicio ->
                if (ejercicio.id == ejercicioId) {
                    val ultima = ejercicio.seriesEjecucion.lastOrNull()
                    val nuevoNumero = (ultima?.numeroSerie ?: 0) + 1
                    val kilosHeredados = ultima?.kilosActuales?.takeIf { it > 0f }
                        ?: ultima?.kilosPrevios ?: ejercicio.kilosBase
                    val repsHeredadas = ultima?.repeticionesActuales?.takeIf { it > 0 }
                        ?: ultima?.repeticionesPrevias ?: 0

                    val nuevaSerie = SerieEjecucion(
                        numeroSerie = nuevoNumero,
                        kilosActuales = kilosHeredados,
                        repeticionesActuales = repsHeredadas,
                        kilosPrevios = ultima?.kilosPrevios ?: ejercicio.kilosBase,
                        repeticionesPrevias = ultima?.repeticionesPrevias ?: 0,
                        completada = false
                    )
                    ejercicio.copy(seriesEjecucion = ejercicio.seriesEjecucion + nuevaSerie)
                } else ejercicio
            }
            state.copy(ejerciciosEntrenamiento = actualizados)
        }
    }

    fun actualizarSerie(ejercicioId: String, numeroSerie: Int, nuevosKilos: Float, nuevasReps: Int) {
        _uiState.update { state ->
            val actualizados = state.ejerciciosEntrenamiento.map { ejercicio ->
                if (ejercicio.id == ejercicioId) {
                    val seriesModificadas = ejercicio.seriesEjecucion.map { serie ->
                        if (serie.numeroSerie == numeroSerie) {
                            serie.copy(kilosActuales = nuevosKilos, repeticionesActuales = nuevasReps)
                        } else serie
                    }
                    ejercicio.copy(seriesEjecucion = seriesModificadas)
                } else ejercicio
            }
            state.copy(ejerciciosEntrenamiento = actualizados)
        }
    }

    fun toggleSerieCompletada(ejercicioId: String, numeroSerie: Int): Boolean {
        var seAcabaDeCompletar = false
        _uiState.update { state ->
            val actualizados = state.ejerciciosEntrenamiento.map { ejercicio ->
                if (ejercicio.id == ejercicioId) {
                    val seriesModificadas = ejercicio.seriesEjecucion.map { serie ->
                        if (serie.numeroSerie == numeroSerie) {
                            val nuevoEstado = !serie.completada
                            if (nuevoEstado) seAcabaDeCompletar = true
                            serie.copy(completada = nuevoEstado)
                        } else serie
                    }
                    ejercicio.copy(seriesEjecucion = seriesModificadas)
                } else ejercicio
            }

            // Si completó todas las series del ejercicio actual, minimiza este y despliega el siguiente
            val ejercicioEnTurno = actualizados.getOrNull(state.ejercicioActualIndex)
            val nuevoIndice = if (
                seAcabaDeCompletar &&
                ejercicioEnTurno?.id == ejercicioId &&
                ejercicioEnTurno.todasLasSeriesCompletadas &&
                state.ejercicioActualIndex < actualizados.lastIndex
            ) {
                state.ejercicioActualIndex + 1
            } else {
                state.ejercicioActualIndex
            }

            state.copy(
                ejerciciosEntrenamiento = actualizados,
                ejercicioActualIndex = nuevoIndice
            )
        }
        return seAcabaDeCompletar
    }

    fun avanzarSiguienteEjercicio() {
        _uiState.update { state ->
            if (state.ejercicioActualIndex < state.ejerciciosEntrenamiento.lastIndex) {
                state.copy(ejercicioActualIndex = state.ejercicioActualIndex + 1)
            } else state
        }
    }

    fun terminarEntrenamiento() {
        val rutina = _uiState.value.rutinaActivaDetalle ?: return
        val ejerciciosCompletados = _uiState.value.ejerciciosEntrenamiento

        localStorage.guardarHistorialSesion(rutina.id, ejerciciosCompletados)

        val rutinaInactiva = rutina.copy(activa = false)
        _uiState.update { it.copy(rutinaActivaDetalle = rutinaInactiva) }
        updateRutina(rutinaInactiva)
    }

    fun resetOperacion() {
        _uiState.update { it.copy(operacionExitosa = false, errorMessage = null) }
    }
}