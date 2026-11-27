package com.upchiapas.gymflow.feature.hardware.data.repositories

import com.upchiapas.gymflow.feature.hardware.data.datasources.HardwareLocalDataSource
import com.upchiapas.gymflow.feature.hardware.domain.entities.AmigoRanking
import com.upchiapas.gymflow.feature.hardware.domain.repositories.HardwareRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.abs

class HardwareRepositoryImpl @Inject constructor(
    private val localDataSource: HardwareLocalDataSource
) : HardwareRepository {

    override fun activarVibracionDescanso(duracionMs: Long) {
        localDataSource.vibrar(duracionMs)
    }

    override fun guardarFotoProgreso(bytes: ByteArray): String {
        return localDataSource.guardarFoto(bytes)
    }

    override suspend fun obtenerRankingAmigos(): List<AmigoRanking> = withContext(Dispatchers.IO) {
        val contactos = localDataSource.leerContactos()

        // Tomamos hasta 5 contactos que "tienen la app" y les asignamos métricas consistentes
        val amigosConApp = contactos.take(5).map { contacto ->
            val hash = abs(contacto.nombre.hashCode())
            AmigoRanking(
                posicion = 0,
                nombre = contacto.nombre,
                telefono = contacto.telefono,
                rachaDias = (hash % 25) + 2,       // Racha entre 2 y 26 días
                seriesTotales = (hash % 180) + 40, // Series acumuladas
                esUsuarioActual = false
            )
        }.toMutableList()

        // Agregamos al usuario actual para competir en la tabla
        amigosConApp.add(
            AmigoRanking(
                posicion = 0,
                nombre = "Tú (GymFlow)",
                telefono = "",
                rachaDias = 14,
                seriesTotales = 128,
                esUsuarioActual = true
            )
        )

        // Ordenamos por racha diaria (criterio principal) y series totales (desempate)
        amigosConApp
            .sortedWith(compareByDescending<AmigoRanking> { it.rachaDias }.thenByDescending { it.seriesTotales })
            .mapIndexed { index, amigo -> amigo.copy(posicion = index + 1) }
    }
}
