package com.upchiapas.gymflow.feature.rutina.domain.repository

import com.upchiapas.gymflow.feature.rutina.domain.model.Rutina

interface RutinaRepository {
    suspend fun getRutinas(): List<Rutina>
    suspend fun getRutinaById(id: String): Rutina
    suspend fun createRutina(rutina: Rutina): Rutina
    suspend fun updateRutina(rutina: Rutina): Rutina
    suspend fun deleteRutina(id: String)
}