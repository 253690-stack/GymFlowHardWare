package com.upchiapas.gymflow.feature.rutina.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.gymflow.core.data.local.TokenStorage
import com.upchiapas.gymflow.core.data.remote.GymApiService
import com.upchiapas.gymflow.feature.rutina.data.local.EntrenamientoLocalStorage
import com.upchiapas.gymflow.feature.rutina.domain.repository.RutinaRepository
import com.upchiapas.gymflow.feature.rutina.domain.model.EjercicioRutina
import com.upchiapas.gymflow.feature.rutina.domain.model.Rutina
import com.upchiapas.gymflow.feature.rutina.domain.model.SerieEjecucion
import com.upchiapas.gymflow.feature.rutina.presentation.state.RutinaUiState
import com.upchiapas.gymflow.feature.auth.domain.model.UserRole
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RutinaViewModel @Inject constructor(
    private val apiService: GymApiService,
    private val repository: RutinaRepository,
    private val localStorage: EntrenamientoLocalStorage,
    private val tokenStorage: TokenStorage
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

    fun esUsuarioCoach(): Boolean = tokenStorage.getUserRole() == UserRole.COACH
    fun limpiarEstadoAlCerrarSesion() {
        _uiState.value = RutinaUiState()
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

    fun cargarAtletasSiEsCoach() {
        if (!esUsuarioCoach()) return
        viewModelScope.launch {
            runCatching { apiService.getAtletas() }
                .onSuccess { lista ->
                    _uiState.update { it.copy(atletasDisponibles = lista) }
                }
        }
    }

    fun updateRutinaConEjercicios(rutina: Rutina, ejercicios: List<EjercicioRutina>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.updateRutina(rutina)
                localStorage.guardarEjerciciosDeRutina(rutina.id, ejercicios)
                localStorage.limpiarProgresoEnCurso(rutina.id)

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

    // FLUJO DE ENTRENAMIENTO ACTIVO

    fun iniciarSesionEntrenamiento(rutinaId: String) {
        val rutina = _uiState.value.rutinas.find { it.id == rutinaId } ?: return

        // Si existe una sesión en curso (salió sin terminar), la reanudamos exactamente donde iba
        val borrador = localStorage.obtenerProgresoEnCurso(rutina.id)
        if (borrador != null && borrador.first.isNotEmpty()) {
            val (ejerciciosGuardados, indiceGuardado) = borrador
            _uiState.update {
                it.copy(
                    rutinaActivaDetalle = rutina,
                    ejerciciosEntrenamiento = ejerciciosGuardados,
                    ejercicioActualIndex = indiceGuardado.coerceIn(0, ejerciciosGuardados.lastIndex),
                    operacionExitosa = false
                )
            }
            return
        }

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

    private fun persistirBorradorActual() {
        val state = _uiState.value
        val rutina = state.rutinaActivaDetalle ?: return
        if (state.ejerciciosEntrenamiento.isNotEmpty()) {
            localStorage.guardarProgresoEnCurso(
                rutinaId = rutina.id,
                ejercicios = state.ejerciciosEntrenamiento,
                ejercicioActualIndex = state.ejercicioActualIndex
            )
        }
    }

    fun guardarProgresoAlSalir() {
        persistirBorradorActual()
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
        persistirBorradorActual()
    }

    fun agregarSerieExtra(ejercicioId: String) {
        var ejerciciosActualizados: List<EjercicioRutina> = emptyList()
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
                    val nuevasSeries = ejercicio.seriesEjecucion + nuevaSerie
                    ejercicio.copy(
                        seriesObjetivo = nuevasSeries.size,
                        seriesEjecucion = nuevasSeries
                    )
                } else ejercicio
            }
            ejerciciosActualizados = actualizados
            state.copy(ejerciciosEntrenamiento = actualizados)
        }

        // Guardamos el cambio en la estructura de la rutina para futuros entrenamientos y en el borrador
        _uiState.value.rutinaActivaDetalle?.let { rutina ->
            localStorage.guardarEjerciciosDeRutina(rutina.id, ejerciciosActualizados)
        }
        persistirBorradorActual()
    }

    fun eliminarSerie(ejercicioId: String, numeroSerie: Int) {
        var ejerciciosActualizados: List<EjercicioRutina> = emptyList()
        _uiState.update { state ->
            val actualizados = state.ejerciciosEntrenamiento.map { ejercicio ->
                // Siempre conservamos al menos 1 serie en el ejercicio
                if (ejercicio.id == ejercicioId && ejercicio.seriesEjecucion.size > 1) {
                    val filtradas = ejercicio.seriesEjecucion
                        .filterNot { it.numeroSerie == numeroSerie }
                        .mapIndexed { idx, serie -> serie.copy(numeroSerie = idx + 1) }

                    ejercicio.copy(
                        seriesObjetivo = filtradas.size,
                        seriesEjecucion = filtradas
                    )
                } else ejercicio
            }
            ejerciciosActualizados = actualizados
            state.copy(ejerciciosEntrenamiento = actualizados)
        }

        // Actualizamos la estructura permanente de la rutina y el borrador en curso
        _uiState.value.rutinaActivaDetalle?.let { rutina ->
            localStorage.guardarEjerciciosDeRutina(rutina.id, ejerciciosActualizados)
        }
        persistirBorradorActual()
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
        persistirBorradorActual()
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
        persistirBorradorActual()
        return seAcabaDeCompletar
    }

    fun avanzarSiguienteEjercicio() {
        _uiState.update { state ->
            if (state.ejercicioActualIndex < state.ejerciciosEntrenamiento.lastIndex) {
                state.copy(ejercicioActualIndex = state.ejercicioActualIndex + 1)
            } else state
        }
        persistirBorradorActual()
    }

    fun terminarEntrenamiento() {
        val rutina = _uiState.value.rutinaActivaDetalle ?: return
        val ejerciciosCompletados = _uiState.value.ejerciciosEntrenamiento

        // Guardamos marcas finales para referencia de la próxima sesión
        localStorage.guardarHistorialSesion(rutina.id, ejerciciosCompletados)
        // Guardamos la cantidad final de series por ejercicio
        localStorage.guardarEjerciciosDeRutina(rutina.id, ejerciciosCompletados)
        // Limpiamos el borrador de sesión en curso para que la próxima vez empiece limpio desde S1
        localStorage.limpiarProgresoEnCurso(rutina.id)

        val rutinaInactiva = rutina.copy(
            series = ejerciciosCompletados.sumOf { it.seriesObjetivo },
            activa = false
        )
        _uiState.update { it.copy(rutinaActivaDetalle = rutinaInactiva) }
        updateRutina(rutinaInactiva)
    }

    fun resetOperacion() {
        _uiState.update { it.copy(operacionExitosa = false, errorMessage = null) }
    }
}