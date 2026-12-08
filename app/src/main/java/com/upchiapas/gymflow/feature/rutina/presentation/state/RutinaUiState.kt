package com.upchiapas.gymflow.feature.rutina.presentation.state

import com.upchiapas.gymflow.feature.rutina.domain.model.EjercicioRutina
import com.upchiapas.gymflow.feature.rutina.domain.model.FotoProgreso
import com.upchiapas.gymflow.feature.rutina.domain.model.Rutina

data class RutinaUiState(
    val atletasDisponibles: List<com.upchiapas.gymflow.core.data.remote.AtletaResumenDto> = emptyList(),
    val isLoading: Boolean = false,
    val rutinas: List<Rutina> = emptyList(),
    val fotosProgreso: List<FotoProgreso> = emptyList(),
    val errorMessage: String? = null,
    val operacionExitosa: Boolean = false,
    // Estado para la ejecución del entrenamiento en RutinaDetailScreen
    val rutinaActivaDetalle: Rutina? = null,
    val ejerciciosEntrenamiento: List<EjercicioRutina> = emptyList(),
    val ejercicioActualIndex: Int = 0
) {
    val ejercicioActual: EjercicioRutina?
        get() = ejerciciosEntrenamiento.getOrNull(ejercicioActualIndex)

    val esUltimoEjercicio: Boolean
        get() = ejerciciosEntrenamiento.isNotEmpty() && ejercicioActualIndex >= ejerciciosEntrenamiento.lastIndex
}