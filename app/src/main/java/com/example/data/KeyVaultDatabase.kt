package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.AccessLog
import com.example.model.DigitalKey

@Database(
    entities = [DigitalKey::class, AccessLog::class],
    version = 1,
    exportSchema = false,
)
abstract class KeyVaultDatabase : RoomDatabase() {
    abstract fun keyVaultDao(): KeyVaultDao

    companion object {
        @Volatile
        private var INSTANCE: KeyVaultDatabase? = null

        fun getInstance(context: Context): KeyVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KeyVaultDatabase::class.java,
                    "keyvault.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
