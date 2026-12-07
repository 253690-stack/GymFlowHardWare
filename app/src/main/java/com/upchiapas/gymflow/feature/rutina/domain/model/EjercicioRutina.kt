package com.upchiapas.gymflow.feature.rutina.domain.model

import java.util.UUID

data class EjercicioRutina(
    val id: String = UUID.randomUUID().toString(),
    val nombre: String,
    val grupoMuscular: String = "General",
    val seriesObjetivo: Int,
    val kilosBase: Float,
    val seriesEjecucion: List<SerieEjecucion> = emptyList()
) {
    val todasLasSeriesCompletadas: Boolean
        get() = seriesEjecucion.isNotEmpty() && seriesEjecucion.all { it.completada }

    // Sumatoria de diferencia de kilos en todas las series que tienen registro previo y actual
    val progresoKilosTotal: Float
        get() {
            val comparables = seriesEjecucion.filter { it.kilosPrevios > 0f && it.kilosActuales > 0f }
            if (comparables.isEmpty()) return 0f
            return comparables.sumOf { (it.kilosActuales - it.kilosPrevios).toDouble() }.toFloat()
        }

    // Sumatoria de diferencia de repeticiones en todas las series comparables
    val progresoRepsTotal: Int
        get() {
            val comparables = seriesEjecucion.filter { it.repeticionesPrevias > 0 && it.repeticionesActuales > 0 }
            if (comparables.isEmpty()) return 0
            return comparables.sumOf { it.repeticionesActuales - it.repeticionesPrevias }
        }
}

data class SerieEjecucion(
    val numeroSerie: Int,
    val kilosActuales: Float = 0f,
    val repeticionesActuales: Int = 0,
    val kilosPrevios: Float = 0f,
    val repeticionesPrevias: Int = 0,
    val completada: Boolean = false
)

data class FotoProgreso(
    val id: String = UUID.randomUUID().toString(),
    val rutaArchivo: String,
    val fecha: String, // Formato dd/MM/yyyy (ej. 11/07/2026)
    val rutinaNombre: String
)