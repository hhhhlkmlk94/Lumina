package com.example.lumina.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * The Room database for this app.
 *
 * It contains [LuminaInfo] and [Profile] entities.
 */
@Database(entities = [LuminaInfo::class, Profile::class], version = 4, exportSchema = false)
abstract class LuminaDatabase : RoomDatabase() {
    /**
     * Gets the DAO for lumina-related operations.
     */
    abstract fun luminaDao(): LuminaDao

    /**
     * Gets the DAO for profile-related operations.
     */
    abstract fun profileDao(): ProfileDao
}
