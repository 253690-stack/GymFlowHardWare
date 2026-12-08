package com.upchiapas.gymflow.core.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.upchiapas.gymflow.feature.rutina.domain.model.Rutina

@Entity(tableName = "rutinas")
data class RutinaEntity(
    @PrimaryKey val id: String,
    val userEmail: String, // Aísla las rutinas cacheadas por cuenta en SQLite
    val nombre: String,
    val grupoMuscular: String,
    val series: Int,
    val repeticiones: Int,
    val activa: Boolean,
    val fechaCreacion: String,
    val atletaCorreo: String? = null
)

fun RutinaEntity.toDomain(): Rutina = Rutina(
    id = id,
    nombre = nombre,
    grupoMuscular = grupoMuscular,
    series = series,
    repeticiones = repeticiones,
    activa = activa,
    fechaCreacion = fechaCreacion,
    atletaCorreo = atletaCorreo
)

fun Rutina.toEntity(userEmail: String): RutinaEntity = RutinaEntity(
    id = id,
    userEmail = userEmail.trim().lowercase(),
    nombre = nombre,
    grupoMuscular = grupoMuscular,
    series = series,
    repeticiones = repeticiones,
    activa = activa,
    fechaCreacion = fechaCreacion,
    atletaCorreo = atletaCorreo

)