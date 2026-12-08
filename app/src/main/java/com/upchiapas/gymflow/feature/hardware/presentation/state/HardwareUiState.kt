package com.upchiapas.gymflow.feature.hardware.presentation.state

import com.upchiapas.gymflow.feature.hardware.domain.entities.AmigoRanking

data class HardwareUiState(
    val segundosDescansoElegidos: Int = 30,
    val segundosRestantes: Int = 0,
    val temporizadorActivo: Boolean = false,
    val rutaFotoProgreso: String? = null,
    val miNumeroTelefono: String = "",
    val amigosConectados: Boolean = false,
    val rankingAmigos: List<AmigoRanking> = emptyList(),
    val mensajeAviso: String? = null
)