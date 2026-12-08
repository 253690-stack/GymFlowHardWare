package com.upchiapas.gymflow.core.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface RutinaDao {
    @Query("SELECT * FROM rutinas WHERE userEmail = :email ORDER BY fechaCreacion DESC")
    suspend fun getRutinasByUser(email: String): List<RutinaEntity>

    @Query("SELECT * FROM rutinas WHERE id = :id AND userEmail = :email LIMIT 1")
    suspend fun getRutinaById(id: String, email: String): RutinaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rutinas: List<RutinaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rutina: RutinaEntity)

    @Query("DELETE FROM rutinas WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM rutinas WHERE userEmail = :email")
    suspend fun clearByUser(email: String)

}