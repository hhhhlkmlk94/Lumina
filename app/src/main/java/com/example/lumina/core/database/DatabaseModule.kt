package com.example.lumina.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

/**
 * Hilt module that provides database-related dependencies.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val DATABASE_NAME = "lumina-database-v2"

    /**
     * Provides a singleton instance of [LuminaDatabase].
     *
     * @param context The application context.
     * @return The built [LuminaDatabase] instance.
     */
    @Provides
    @Singleton
    fun provideLuminaDatabase(@ApplicationContext context: Context): LuminaDatabase {
        System.loadLibrary("sqlcipher")

        // Get or create the hardware-wrapped encryption key (migrating legacy DB if needed)
        val passphrase = SecurityUtils.getOrCreateDatabaseKey(context, DATABASE_NAME)
        val factory = SupportOpenHelperFactory(passphrase)

        return Room.databaseBuilder(
            context,
            LuminaDatabase::class.java,
            DATABASE_NAME
        )
            .openHelperFactory(factory)
            .addMigrations(
                LuminaDatabase.MIGRATION_1_2,
                LuminaDatabase.MIGRATION_2_3,
                LuminaDatabase.MIGRATION_3_4
            )
            .fallbackToDestructiveMigration(false)
            .build()
    }

    @Provides
    fun provideLuminaDao(database: LuminaDatabase): LuminaDao = database.luminaDao()

    @Provides
    fun provideProfileDao(database: LuminaDatabase): ProfileDao = database.profileDao()
}
