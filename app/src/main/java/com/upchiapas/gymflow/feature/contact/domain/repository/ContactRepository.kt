package com.upchiapas.gymflow.feature.contact.domain.repository

interface ContactRepository {
    suspend fun enviarMensaje(nombre: String, correo: String, mensaje: String): String
}


