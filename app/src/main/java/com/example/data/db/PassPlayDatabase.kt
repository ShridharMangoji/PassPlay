package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerEntity::class,
        GroupPresetEntity::class,
        CustomItemEntity::class,
        SessionResultEntity::class,
        ScoreEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PassPlayDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun groupPresetDao(): GroupPresetDao
    abstract fun customItemDao(): CustomItemDao
    abstract fun scoreboardDao(): ScoreboardDao

    companion object {
        @Volatile
        private var INSTANCE: PassPlayDatabase? = null

        fun getInstance(context: Context): PassPlayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PassPlayDatabase::class.java,
                    "passplay_database.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}
