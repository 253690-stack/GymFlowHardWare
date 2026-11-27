package com.upchiapas.gymflow.feature.hardware.domain.entities

data class AmigoRanking(
    val posicion: Int,
    val nombre: String,
    val telefono: String,
    val rachaDias: Int,
    val seriesTotales: Int,
    val esUsuarioActual: Boolean = false
)