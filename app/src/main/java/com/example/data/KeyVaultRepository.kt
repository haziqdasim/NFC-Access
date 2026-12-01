package com.example.data

import android.content.Context
import com.example.model.AccessEventType
import com.example.model.AccessLog
import com.example.model.AccessStatus
import com.example.model.DigitalKey
import com.example.model.KeyAccent
import com.example.model.KeyCategory
import com.example.model.NfcTechType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class KeyVaultRepository(private val dao: KeyVaultDao) {

    constructor(context: Context) : this(KeyVaultDatabase.getInstance(context).keyVaultDao())

    fun observeKeys(): Flow<List<DigitalKey>> = dao.observeKeys()

    fun observeAccessLogs(): Flow<List<AccessLog>> = dao.observeAccessLogs()

    suspend fun addKey(
        name: String,
        doorLocation: String,
        nfcUid: String,
        techType: NfcTechType,
        category: KeyCategory,
        accentColor: KeyAccent,
        biometricRequired: Boolean,
        setAsDefault: Boolean,
        notes: String?,
        existingKeys: List<DigitalKey>,
    ): Result<String> {
        return try {
            val cleanName = name.trim().take(50)
            val cleanDoor = doorLocation.trim().take(60)
            val cleanUid = normalizeUid(nfcUid).take(64)
            val cleanNotes = notes?.trim()?.take(200)?.takeIf { it.isNotEmpty() }

            require(cleanName.isNotEmpty()) { "Key name must not be empty." }
            require(cleanDoor.isNotEmpty()) { "Door location must not be empty." }
            require(cleanUid.isNotEmpty()) { "NFC UID or credential ID must not be empty." }

            val now = System.currentTimeMillis()
            val keyId = UUID.randomUUID().toString()
            val shouldBeDefault = setAsDefault || existingKeys.isEmpty()

            val newKey = DigitalKey(
                id = keyId,
                name = cleanName,
                doorLocation = cleanDoor,
                nfcUid = cleanUid,
                techType = techType.wireValue,
                category = category.wireValue,
                accentColor = accentColor.wireValue,
                active = true,
                biometricRequired = biometricRequired,
                defaultKey = shouldBeDefault,
                notes = cleanNotes,
                lastUsedAtMillis = null,
                createdAtMillis = now,
                updatedAtMillis = now,
            )

            val log = AccessLog(
                id = UUID.randomUUID().toString(),
                keyId = keyId,
                keyName = cleanName,
                doorLocation = cleanDoor,
                nfcUid = cleanUid,
                eventType = AccessEventType.KEY_REGISTERED.wireValue,
                status = AccessStatus.GRANTED.wireValue,
                detail = "Registered ${techType.label} credential",
                createdAtMillis = now,
            )

            dao.insertKeyWithLog(
                key = newKey,
                log = log,
                clearPreviousDefault = shouldBeDefault && existingKeys.any { it.defaultKey },
            )
            Result.success(keyId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateKeyDetails(
        keyId: String,
        name: String,
        doorLocation: String,
        nfcUid: String,
        techType: NfcTechType,
        category: KeyCategory,
        accentColor: KeyAccent,
        biometricRequired: Boolean,
        active: Boolean,
        notes: String,
    ): Result<Unit> {
        return try {
            val cleanName = name.trim().take(50)
            val cleanDoor = doorLocation.trim().take(60)
            val cleanUid = normalizeUid(nfcUid).take(64)
            val cleanNotes = notes.trim().take(200).takeIf { it.isNotEmpty() }

            require(keyId.isNotBlank()) { "Key ID must not be blank." }
            require(cleanName.isNotEmpty()) { "Key name must not be empty." }
            require(cleanDoor.isNotEmpty()) { "Door location must not be empty." }
            require(cleanUid.isNotEmpty()) { "NFC UID must not be empty." }

            dao.updateKeyDetails(
                keyId = keyId,
                name = cleanName,
                doorLocation = cleanDoor,
                nfcUid = cleanUid,
                techType = techType.wireValue,
                category = category.wireValue,
                accentColor = accentColor.wireValue,
                biometricRequired = biometricRequired,
                active = active,
                notes = cleanNotes,
                updatedAtMillis = System.currentTimeMillis(),
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleKeyActive(keyId: String, active: Boolean): Result<Unit> {
        return try {
            dao.setKeyActive(keyId, active, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleKeyBiometric(keyId: String, biometricRequired: Boolean): Result<Unit> {
        return try {
            dao.setKeyBiometric(keyId, biometricRequired, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setDefaultKey(targetKeyId: String): Result<Unit> {
        return try {
            dao.setDefaultKey(targetKeyId, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordKeyUsed(keyId: String): Result<Unit> {
        return try {
            dao.markKeyUsed(keyId, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteKey(keyId: String): Result<Unit> {
        return try {
            dao.deleteKey(keyId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logAccessEvent(
        keyId: String,
        keyName: String,
        doorLocation: String,
        nfcUid: String,
        eventType: AccessEventType,
        status: AccessStatus,
        detail: String,
    ): Result<Unit> {
        return try {
            dao.insertAccessLog(
                AccessLog(
                    id = UUID.randomUUID().toString(),
                    keyId = keyId.ifBlank { "unregistered" }.take(128),
                    keyName = keyName.ifBlank { "Unknown Card" }.take(50),
                    doorLocation = doorLocation.ifBlank { "Device NFC Sensor" }.take(60),
                    nfcUid = normalizeUid(nfcUid).ifBlank { "N/A" }.take(64),
                    eventType = eventType.wireValue,
                    status = status.wireValue,
                    detail = detail.take(160),
                    createdAtMillis = System.currentTimeMillis(),
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearAccessLogs(): Result<Unit> {
        return try {
            dao.clearAccessLogs()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun normalizeUid(raw: String): String =
            raw.trim().uppercase().replace(" ", "").replace("-", ":")
    }
}
