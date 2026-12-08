package com.upchiapas.gymflow.feature.auth.domain.model

enum class UserRole(val valorApi: String, val etiqueta: String) {
    ATLETA("ATLETA", "Atleta"),
    COACH("COACH", "Coach");

    companion object {
        fun fromString(raw: String?): UserRole {
            return entries.find { it.valorApi.equals(raw?.trim(), ignoreCase = true) } ?: ATLETA
        }

    }
}