package com.upchiapas.gymflow.core.data.local

import android.content.Context
import com.upchiapas.gymflow.feature.auth.domain.model.UserRole

interface TokenStorage {
    fun saveSession(token: String, email: String, nombre: String, rol: UserRole)
    fun saveToken(token: String)
    fun getToken(): String?
    fun getUserEmail(): String
    fun getUserName(): String
    fun getUserRole(): UserRole
    fun clearToken()
}

class TokenStorageImpl(context: Context) : TokenStorage {
    private val prefs = context.getSharedPreferences("gymflow_auth_prefs", Context.MODE_PRIVATE)

    override fun saveSession(token: String, email: String, nombre: String, rol: UserRole) {
        prefs.edit()
            .putString("jwt_token", token)
            .putString("user_email", email.trim().lowercase())
            .putString("user_name", nombre.trim())
            .putString("user_role", rol.valorApi)

            .apply()
    }

    override fun saveToken(token: String) {
        prefs.edit().putString("jwt_token", token).apply()
    }

    override fun getToken(): String? = prefs.getString("jwt_token", null)

    override fun getUserEmail(): String = prefs.getString("user_email", "") ?: ""

    override fun getUserName(): String = prefs.getString("user_name", "Usuario") ?: "Usuario"

    override fun getUserRole(): UserRole = UserRole.fromString(prefs.getString("user_role", null))

    override fun clearToken() {
        prefs.edit().clear().apply()
    }
}