package com.upchiapas.gymflow.feature.hardware.domain.usecases

import com.upchiapas.gymflow.feature.hardware.domain.entities.AmigoRanking
import com.upchiapas.gymflow.feature.hardware.domain.repositories.HardwareRepository
import javax.inject.Inject

class VibrarDescansoUseCase @Inject constructor(
    private val repository: HardwareRepository
) {
    operator fun invoke(duracionMs: Long = 500L) {
        repository.activarVibracionDescanso(duracionMs)
    }
}

class GuardarFotoProgresoUseCase @Inject constructor(
    private val repository: HardwareRepository
) {
    operator fun invoke(bytes: ByteArray): String {
        return repository.guardarFotoProgreso(bytes)
    }
}

class ObtenerRankingAmigosUseCase @Inject constructor(
    private val repository: HardwareRepository
) {
    suspend operator fun invoke(): List<AmigoRanking> {
        return repository.obtenerRankingAmigos()
    }
}