package com.upchiapas.gymflow.feature.hardware.domain.repositories

import com.upchiapas.gymflow.feature.hardware.domain.entities.AmigoRanking

interface HardwareRepository {
    fun activarVibracionDescanso(duracionMs: Long = 500L)
    fun guardarFotoProgreso(bytes: ByteArray): String
    suspend fun obtenerRankingAmigos(): List<AmigoRanking>
}