package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.model.AccessLog
import com.example.model.DigitalKey
import kotlinx.coroutines.flow.Flow

@Dao
interface KeyVaultDao {
    @Query("SELECT * FROM digital_keys ORDER BY defaultKey DESC, active DESC, createdAtMillis DESC")
    fun observeKeys(): Flow<List<DigitalKey>>

    @Query("SELECT * FROM digital_keys ORDER BY defaultKey DESC, active DESC, createdAtMillis DESC")
    suspend fun getKeysSnapshot(): List<DigitalKey>

    @Query("SELECT * FROM access_logs ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeAccessLogs(): Flow<List<AccessLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKey(key: DigitalKey)

    @Query(
        "UPDATE digital_keys SET " +
            "name = :name, doorLocation = :doorLocation, nfcUid = :nfcUid, " +
            "techType = :techType, category = :category, accentColor = :accentColor, " +
            "biometricRequired = :biometricRequired, active = :active, notes = :notes, " +
            "updatedAtMillis = :updatedAtMillis WHERE id = :keyId"
    )
    suspend fun updateKeyDetails(
        keyId: String,
        name: String,
        doorLocation: String,
        nfcUid: String,
        techType: String,
        category: String,
        accentColor: String,
        biometricRequired: Boolean,
        active: Boolean,
        notes: String?,
        updatedAtMillis: Long,
    )

    @Query("UPDATE digital_keys SET defaultKey = 0, updatedAtMillis = :now WHERE defaultKey = 1")
    suspend fun clearDefaultKeys(now: Long)

    @Query("UPDATE digital_keys SET defaultKey = CASE WHEN id = :targetKeyId THEN 1 ELSE 0 END, updatedAtMillis = :now")
    suspend fun setDefaultKey(targetKeyId: String, now: Long)

    @Query("UPDATE digital_keys SET active = :active, updatedAtMillis = :now WHERE id = :keyId")
    suspend fun setKeyActive(keyId: String, active: Boolean, now: Long)

    @Query("UPDATE digital_keys SET biometricRequired = :required, updatedAtMillis = :now WHERE id = :keyId")
    suspend fun setKeyBiometric(keyId: String, required: Boolean, now: Long)

    @Query("UPDATE digital_keys SET lastUsedAtMillis = :now, updatedAtMillis = :now WHERE id = :keyId")
    suspend fun markKeyUsed(keyId: String, now: Long)

    @Query("DELETE FROM digital_keys WHERE id = :keyId")
    suspend fun deleteKey(keyId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccessLog(log: AccessLog)

    @Query("DELETE FROM access_logs")
    suspend fun clearAccessLogs()

    @Transaction
    suspend fun insertKeyWithLog(
        key: DigitalKey,
        log: AccessLog,
        clearPreviousDefault: Boolean,
    ) {
        if (clearPreviousDefault) {
            clearDefaultKeys(key.createdAtMillis)
        }
        insertKey(key)
        insertAccessLog(log)
    }
}
