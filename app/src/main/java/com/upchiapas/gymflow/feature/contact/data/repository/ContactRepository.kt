package com.upchiapas.gymflow.feature.contact.data.repository

import com.upchiapas.gymflow.core.data.remote.GymApiService
import com.upchiapas.gymflow.feature.contact.data.dto.ContactRequestDto
import javax.inject.Inject

interface ContactRepository {
    suspend fun enviarMensaje(nombre: String, correo: String, mensaje: String): String
}

class ContactRepositoryImpl @Inject constructor(
    private val apiService: GymApiService
) : ContactRepository {

    override suspend fun enviarMensaje(nombre: String, correo: String, mensaje: String): String {
        val response = apiService.sendContact(
            ContactRequestDto(
                nombre = nombre.trim(),
                correo = correo.trim(),
                mensaje = mensaje.trim()
            )
        )
        return response.detail ?: "Mensaje enviado correctamente"
    }
}