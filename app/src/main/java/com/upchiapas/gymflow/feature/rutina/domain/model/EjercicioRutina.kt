package com.upchiapas.gymflow.feature.rutina.domain.model

import java.util.UUID

data class EjercicioRutina(
    val id: String = UUID.randomUUID().toString(),
    val nombre: String,
    val grupoMuscular: String,
    val seriesObjetivo: Int,
    val kilosBase: Float,
    val seriesEjecucion: List<SerieEjecucion> = emptyList()
) {
    val todasLasSeriesCompletadas: Boolean
        get() = seriesEjecucion.isNotEmpty() && seriesEjecucion.all { it.completada }

    val progresoKilos: Float
        get() {
            val conPrevio = seriesEjecucion.filter { it.kilosPrevios > 0f && it.kilosActuales > 0f }
            if (conPrevio.isEmpty()) return 0f
            return conPrevio.maxOf { it.kilosActuales - it.kilosPrevios }
        }

    val progresoReps: Int
        get() {
            val conPrevio = seriesEjecucion.filter { it.repeticionesPrevias > 0 && it.repeticionesActuales > 0 }
            if (conPrevio.isEmpty()) return 0
            return conPrevio.maxOf { it.repeticionesActuales - it.repeticionesPrevias }
        }
}

data class SerieEjecucion(
    val numeroSerie: Int,
    val kilosActuales: Float,
    val repeticionesActuales: Int = 0,
    val kilosPrevios: Float = 0f,
    val repeticionesPrevias: Int = 0,
    val completada: Boolean = false
)