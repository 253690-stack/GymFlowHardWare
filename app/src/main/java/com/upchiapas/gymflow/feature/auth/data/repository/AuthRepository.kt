package com.upchiapas.gymflow.feature.auth.data.repository

import com.upchiapas.gymflow.core.data.local.TokenStorage
import com.upchiapas.gymflow.core.data.remote.GymApiService
import com.upchiapas.gymflow.feature.auth.data.dto.AuthRequestDto
import com.upchiapas.gymflow.feature.auth.domain.model.UserRole
import jakarta.inject.Inject

interface AuthRepository {
    suspend fun login(correo: String, contrasena: String): UserRole
    suspend fun register(nombre: String, correo: String, contrasena: String, rol: UserRole): UserRole
    fun logout()
    fun hasValidSession(): Boolean
    fun getCurrentRole(): UserRole
}

class AuthRepositoryImpl @Inject constructor(
    private val apiService: GymApiService,
    private val tokenStorage: TokenStorage
) : AuthRepository {

    override suspend fun login(correo: String, contrasena: String): UserRole {
        val correoLimpio = correo.trim().lowercase()
        val response = apiService.login(AuthRequestDto(correoLimpio, contrasena))
        // Si el backend aún no devuelve rol, conservamos el último rol registrado para ese correo o ATLETA
        val rolFinal = UserRole.fromString(response.rol)
        val nombreFinal = response.nombre ?: correoLimpio.substringBefore("@")
        tokenStorage.saveSession(response.token, correoLimpio, nombreFinal, rolFinal)
        return rolFinal
    }

    override suspend fun register(nombre: String, correo: String, contrasena: String, rol: UserRole): UserRole {
        val correoLimpio = correo.trim().lowercase()
        val response = apiService.register(
            AuthRequestDto(
                correo = correoLimpio,
                contrasena = contrasena,
                nombre = nombre.trim(),
                rol = rol.valorApi
            )
        )
        tokenStorage.saveSession(response.token, correoLimpio, nombre.trim(), rol)
        return rol
    }

    override fun logout() {
        tokenStorage.clearToken()
    }

    override fun hasValidSession(): Boolean {
        return tokenStorage.getToken() != null
    }

    override fun getCurrentRole(): UserRole {
        return tokenStorage.getUserRole()
    }
}