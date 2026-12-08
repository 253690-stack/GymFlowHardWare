package com.upchiapas.gymflow.core.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RutinaEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GymFlowDatabase : RoomDatabase() {
    abstract fun rutinaDao(): RutinaDao


}