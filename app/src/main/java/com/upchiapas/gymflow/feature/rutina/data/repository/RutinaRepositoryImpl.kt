package com.upchiapas.gymflow.feature.rutina.data.repository

import com.upchiapas.gymflow.core.data.local.TokenStorage
import com.upchiapas.gymflow.core.data.local.db.RutinaDao
import com.upchiapas.gymflow.core.data.local.db.toDomain
import com.upchiapas.gymflow.core.data.local.db.toEntity
import com.upchiapas.gymflow.core.data.remote.GymApiService
import com.upchiapas.gymflow.feature.rutina.domain.model.Rutina
import com.upchiapas.gymflow.feature.rutina.domain.repository.RutinaRepository
import com.upchiapas.gymflow.feature.rutina.data.mapper.toDomain
import com.upchiapas.gymflow.feature.rutina.data.mapper.toDto
import jakarta.inject.Inject

class RutinaRepositoryImpl @Inject constructor(
    private val apiService: GymApiService,
    private val rutinaDao: RutinaDao,
    private val tokenStorage: TokenStorage
) : RutinaRepository {

    override suspend fun getRutinas(): List<Rutina> {
        val emailActual = tokenStorage.getUserEmail()
        return try {
            val remotas = apiService.getRutinas().map { it.toDomain() }
            // Sincronizamos caché local de Room para este usuario
            rutinaDao.clearByUser(emailActual)
            rutinaDao.insertAll(remotas.map { it.toEntity(emailActual) })
            remotas
        } catch (e: Exception) {
            // Respaldo Offline-First: si no hay red, leemos desde SQLite
            val cacheadas = rutinaDao.getRutinasByUser(emailActual).map { it.toDomain() }
            if (cacheadas.isNotEmpty()) cacheadas else throw e
        }
    }

    override suspend fun getRutinaById(id: String): Rutina {
        val emailActual = tokenStorage.getUserEmail()
        return try {
            val remota = apiService.getRutinaById(id).toDomain()
            rutinaDao.insert(remota.toEntity(emailActual))
            remota
        } catch (e: Exception) {
            rutinaDao.getRutinaById(id, emailActual)?.toDomain() ?: throw e
        }
    }

    override suspend fun createRutina(rutina: Rutina): Rutina {
        val emailActual = tokenStorage.getUserEmail()
        val creada = apiService.createRutina(rutina.toDto()).toDomain()
        rutinaDao.insert(creada.toEntity(emailActual))
        return creada
    }

    override suspend fun updateRutina(rutina: Rutina): Rutina {
        val emailActual = tokenStorage.getUserEmail()
        val actualizada = apiService.updateRutina(rutina.id, rutina.toDto()).toDomain()
        rutinaDao.insert(actualizada.toEntity(emailActual))
        return actualizada
    }

    override suspend fun deleteRutina(id: String) {
        apiService.deleteRutina(id)
        rutinaDao.deleteById(id)
    }
}