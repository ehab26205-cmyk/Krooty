package com.krooty.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CardEntity::class, StatementEntity::class, SmsLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KrootyDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao
    abstract fun statementDao(): StatementDao
    abstract fun smsLogDao(): SmsLogDao

    companion object {
        @Volatile
        private var INSTANCE: KrootyDatabase? = null

        fun getInstance(context: Context): KrootyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KrootyDatabase::class.java,
                    "krooty.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
