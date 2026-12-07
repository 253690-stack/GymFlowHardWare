package com.upchiapas.gymflow.feature.contact.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class ContactRequestDto(
    val nombre: String,
    val correo: String,
    val mensaje: String
)

@Serializable
data class ContactResponseDto(
    val status: String,
    val detail: String? = null
)