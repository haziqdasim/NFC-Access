package com.example.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import android.util.Log
import com.example.data.KeyVaultDatabase
import com.example.data.KeyVaultRepository
import com.example.model.AccessEventType
import com.example.model.AccessStatus
import com.example.model.DigitalKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Host-based Card Emulation (HCE) service for smart door NFC readers.
 * Supports both:
 * 1) Custom KeyVault ISO-DEP AIDs (F04B45595641554C54, F0010203040506)
 * 2) Standard NFC Forum Type 4 Tag NDEF AID (D2760000850101)
 */
class KeyVaultHceService : HostApduService() {

    private enum class SelectedFile {
        NONE,
        CC,
        NDEF,
        CUSTOM_AID,
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repository by lazy {
        KeyVaultRepository(KeyVaultDatabase.getInstance(applicationContext).keyVaultDao())
    }

    private var selectedFile: SelectedFile = SelectedFile.NONE
    private var lastGrantedEventMillis: Long = 0L
    private var lastDeniedEventMillis: Long = 0L

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            try {
                val keys = KeyVaultDatabase.getInstance(applicationContext).keyVaultDao().getKeysSnapshot()
                val preferred = keys.firstOrNull { it.active && it.defaultKey }
                    ?: keys.firstOrNull { it.active }
                HceSessionManager.setAutoDefaultKey(preferred)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to preload keys for HCE", e)
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        if (commandApdu == null || commandApdu.size < 4) {
            return STATUS_WRONG_LENGTH
        }

        // 1. SELECT AID (00 A4 04 00/0C Lc <AID> [Le])
        if (isSelectByNameApdu(commandApdu)) {
            val aidHex = extractSelectPayloadHex(commandApdu)
            Log.d(TAG, "SELECT AID: $aidHex")

            if (aidHex == AID_NDEF_TYPE4) {
                selectedFile = SelectedFile.NONE
                return STATUS_SUCCESS
            }

            if (aidHex == AID_KEYVAULT_PRIMARY || aidHex == AID_KEYVAULT_LEGACY) {
                selectedFile = SelectedFile.CUSTOM_AID
                val activeKey = HceSessionManager.activeArmedKey()
                if (activeKey == null) {
                    emitDeniedOnce("Key must be authenticated and armed before NFC unlock")
                    return STATUS_SECURITY_NOT_SATISFIED
                }
                emitGrantedOnce(activeKey, "ISO-DEP smart door reader verified credential")
                val uidBytes = activeKey.nfcUid.replace(":", "").toByteArray(Charsets.US_ASCII)
                return uidBytes + STATUS_SUCCESS
            }

            return STATUS_FILE_NOT_FOUND
        }

        // 2. NDEF Type 4 SELECT FILE (00 A4 00 0C/00 02 <FileId> [Le])
        if (isSelectFileApdu(commandApdu)) {
            if (commandApdu.size < 7) return STATUS_WRONG_LENGTH
            val fileIdHigh = commandApdu[5].toInt() and 0xFF
            val fileIdLow = commandApdu[6].toInt() and 0xFF
            return when {
                fileIdHigh == 0xE1 && fileIdLow == 0x03 -> {
                    selectedFile = SelectedFile.CC
                    STATUS_SUCCESS
                }
                fileIdHigh == 0xE1 && fileIdLow == 0x04 -> {
                    selectedFile = SelectedFile.NDEF
                    STATUS_SUCCESS
                }
                else -> STATUS_FILE_NOT_FOUND
            }
        }

        // 3. READ BINARY (00 B0 P1 P2 Le)
        if (commandApdu[0] == 0x00.toByte() && commandApdu[1] == 0xB0.toByte()) {
            val offset = ((commandApdu[2].toInt() and 0xFF) shl 8) or (commandApdu[3].toInt() and 0xFF)
            val le = if (commandApdu.size >= 5) {
                val rawLe = commandApdu[4].toInt() and 0xFF
                if (rawLe == 0) 256 else rawLe
            } else {
                256
            }

            return when (selectedFile) {
                SelectedFile.CC -> {
                    sliceWithStatus(TYPE4_CAPABILITY_CONTAINER, offset, le)
                }
                SelectedFile.NDEF -> {
                    val activeKey = HceSessionManager.activeArmedKey()
                    if (activeKey == null) {
                        emitDeniedOnce("Authenticate & Arm key before scanning with NDEF reader")
                        return STATUS_SECURITY_NOT_SATISFIED
                    }
                    val ndefFile = buildNdefFile(activeKey)
                    if (offset >= 2 || (offset == 0 && le > 2)) {
                        emitGrantedOnce(activeKey, "NFC Type-4 NDEF credential read by reader")
                    }
                    sliceWithStatus(ndefFile, offset, le)
                }
                SelectedFile.CUSTOM_AID, SelectedFile.NONE -> {
                    val activeKey = HceSessionManager.activeArmedKey()
                    if (activeKey == null) {
                        emitDeniedOnce("Key must be authenticated and armed before reading")
                        return STATUS_SECURITY_NOT_SATISFIED
                    }
                    emitGrantedOnce(activeKey, "ISO-DEP credential read by door reader")
                    val uidBytes = activeKey.nfcUid.replace(":", "").toByteArray(Charsets.US_ASCII)
                    uidBytes + STATUS_SUCCESS
                }
            }
        }

        // 4. Proprietary GET KEY CREDENTIAL (80 CA 00 00)
        if (commandApdu[0] == 0x80.toByte() && commandApdu[1] == 0xCA.toByte()) {
            val activeKey = HceSessionManager.activeArmedKey()
            if (activeKey == null) {
                emitDeniedOnce("Biometric arming expired before reader credential exchange")
                return STATUS_SECURITY_NOT_SATISFIED
            }
            emitGrantedOnce(activeKey, "ISO-DEP HCE credential transmitted to door reader")
            val tokenPayload = activeKey.nfcUid.replace(":", "").toByteArray(Charsets.US_ASCII)
            return tokenPayload + STATUS_SUCCESS
        }

        return STATUS_INS_NOT_SUPPORTED
    }

    override fun onDeactivated(reason: Int) {
        selectedFile = SelectedFile.NONE
        Log.d(TAG, "HCE deactivated, reason=$reason")
    }

    private fun buildNdefFile(key: DigitalKey): ByteArray {
        val textRecord = NdefRecord.createTextRecord("en", "KEYVAULT:${key.nfcUid}")
        val msgBytes = NdefMessage(arrayOf(textRecord)).toByteArray()
        val lenHigh = ((msgBytes.size shr 8) and 0xFF).toByte()
        val lenLow = (msgBytes.size and 0xFF).toByte()
        return byteArrayOf(lenHigh, lenLow) + msgBytes
    }

    private fun sliceWithStatus(source: ByteArray, offset: Int, le: Int): ByteArray {
        if (offset < 0 || offset >= source.size) {
            return STATUS_WRONG_PARAMS
        }
        val end = minOf(offset + le, source.size)
        return source.copyOfRange(offset, end) + STATUS_SUCCESS
    }

    private fun emitGrantedOnce(key: DigitalKey, detail: String) {
        val now = System.currentTimeMillis()
        if (now - lastGrantedEventMillis < EVENT_THROTTLE_MS) return
        lastGrantedEventMillis = now
        val event = HceApduEvent(
            keyId = key.id,
            keyName = key.name,
            doorLocation = key.doorLocation,
            nfcUid = key.nfcUid,
            granted = true,
            detail = detail,
            timestampMillis = now,
        )
        persistEvent(event)
        HceSessionManager.emitApduEvent(event)
    }

    private fun emitDeniedOnce(detail: String) {
        val now = System.currentTimeMillis()
        if (now - lastDeniedEventMillis < EVENT_THROTTLE_MS) return
        lastDeniedEventMillis = now
        val lockedDefault = HceSessionManager.hasLockedDefaultKey()
        val event = HceApduEvent(
            keyId = lockedDefault?.id ?: "none",
            keyName = lockedDefault?.name ?: "Locked Vault",
            doorLocation = lockedDefault?.doorLocation ?: "Smart Door Reader",
            nfcUid = lockedDefault?.nfcUid ?: "UNARMED",
            granted = false,
            detail = detail,
            timestampMillis = now,
        )
        persistEvent(event)
        HceSessionManager.emitApduEvent(event)
    }

    private fun persistEvent(event: HceApduEvent) {
        serviceScope.launch {
            repository.logAccessEvent(
                keyId = event.keyId,
                keyName = event.keyName,
                doorLocation = event.doorLocation,
                nfcUid = event.nfcUid,
                eventType = AccessEventType.HCE_TAP,
                status = if (event.granted) AccessStatus.GRANTED else AccessStatus.DENIED,
                detail = event.detail,
            )
            if (event.granted && event.keyId != "none") {
                repository.recordKeyUsed(event.keyId)
            }
        }
    }

    private fun isSelectByNameApdu(apdu: ByteArray): Boolean =
        apdu.size >= 5 &&
            apdu[0] == 0x00.toByte() &&
            apdu[1] == 0xA4.toByte() &&
            apdu[2] == 0x04.toByte() &&
            (apdu[3] == 0x00.toByte() || apdu[3] == 0x0C.toByte())

    private fun isSelectFileApdu(apdu: ByteArray): Boolean =
        apdu.size >= 7 &&
            apdu[0] == 0x00.toByte() &&
            apdu[1] == 0xA4.toByte() &&
            apdu[2] == 0x00.toByte() &&
            (apdu[3] == 0x0C.toByte() || apdu[3] == 0x00.toByte())

    private fun extractSelectPayloadHex(apdu: ByteArray): String {
        val lc = apdu[4].toInt() and 0xFF
        val start = 5
        val end = minOf(start + lc, apdu.size)
        if (start >= end) return ""
        return apdu.copyOfRange(start, end).joinToString("") { "%02X".format(it) }
    }

    private companion object {
        const val TAG = "KeyVaultHceService"
        const val EVENT_THROTTLE_MS = 1800L
        const val AID_KEYVAULT_PRIMARY = "F04B45595641554C54"
        const val AID_KEYVAULT_LEGACY = "F0010203040506"
        const val AID_NDEF_TYPE4 = "D2760000850101"

        val TYPE4_CAPABILITY_CONTAINER = byteArrayOf(
            0x00, 0x0F, // CCLEN = 15 bytes
            0x20,       // Mapping version 2.0
            0x00, 0xFF.toByte(), // MLe max R-APDU
            0x00, 0xFF.toByte(), // MLc max C-APDU
            0x04, 0x06, // NDEF File Control TLV (T=04, L=06)
            0xE1.toByte(), 0x04, // File ID E104
            0x04, 0x00, // Max NDEF size = 1024 bytes
            0x00,       // Read access: always granted
            0xFF.toByte(), // Write access: read-only
        )

        val STATUS_SUCCESS = byteArrayOf(0x90.toByte(), 0x00.toByte())
        val STATUS_SECURITY_NOT_SATISFIED = byteArrayOf(0x69.toByte(), 0x82.toByte())
        val STATUS_FILE_NOT_FOUND = byteArrayOf(0x6A.toByte(), 0x82.toByte())
        val STATUS_WRONG_PARAMS = byteArrayOf(0x6B.toByte(), 0x00.toByte())
        val STATUS_INS_NOT_SUPPORTED = byteArrayOf(0x6D.toByte(), 0x00.toByte())
        val STATUS_WRONG_LENGTH = byteArrayOf(0x67.toByte(), 0x00.toByte())
    }
}
