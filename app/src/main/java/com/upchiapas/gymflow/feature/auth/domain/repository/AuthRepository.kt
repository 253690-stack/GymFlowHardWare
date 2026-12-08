package com.upchiapas.gymflow.feature.auth.domain.repository

import com.upchiapas.gymflow.feature.auth.domain.model.UserRole

interface AuthRepository {
    suspend fun login(correo: String, contrasena: String): UserRole
    suspend fun register(nombre: String, correo: String, contrasena: String, rol: UserRole): UserRole
    fun logout()
    fun hasValidSession(): Boolean
    fun getCurrentRole(): UserRole
}
