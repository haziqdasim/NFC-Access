package com.example.nfc

import android.content.ComponentName
import android.content.Context
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.cardemulation.CardEmulation
import android.nfc.tech.Ndef
import com.example.model.DigitalKey
import com.example.model.NfcTechType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.Charset

enum class NfcHardwareStatus {
    READY,
    DISABLED,
    UNAVAILABLE,
}

data class ScannedNfcTag(
    val uidHex: String,
    val techType: NfcTechType,
    val techList: List<String>,
    val ndefPayload: String? = null,
    val detectedAtMillis: Long = System.currentTimeMillis(),
)

data class ArmedKeySession(
    val key: DigitalKey,
    val armedAtMillis: Long,
    val expiresAtMillis: Long,
)

data class HceApduEvent(
    val keyId: String,
    val keyName: String,
    val doorLocation: String,
    val nfcUid: String,
    val granted: Boolean,
    val detail: String,
    val timestampMillis: Long = System.currentTimeMillis(),
)

object NfcForegroundBus {
    private val _tags = MutableSharedFlow<ScannedNfcTag>(extraBufferCapacity = 8)
    val tags: SharedFlow<ScannedNfcTag> = _tags.asSharedFlow()

    fun emitTag(tag: ScannedNfcTag) {
        _tags.tryEmit(tag)
    }
}

object HceSessionManager {
    private val _armedSession = MutableStateFlow<ArmedKeySession?>(null)
    val armedSession: StateFlow<ArmedKeySession?> = _armedSession.asStateFlow()

    private val _hceEvents = MutableSharedFlow<HceApduEvent>(extraBufferCapacity = 16)
    val hceEvents: SharedFlow<HceApduEvent> = _hceEvents.asSharedFlow()

    @Volatile
    private var autoDefaultKey: DigitalKey? = null

    fun setAutoDefaultKey(key: DigitalKey?) {
        autoDefaultKey = key
    }

    fun armKey(key: DigitalKey, durationSeconds: Int) {
        val now = System.currentTimeMillis()
        _armedSession.value = ArmedKeySession(
            key = key,
            armedAtMillis = now,
            expiresAtMillis = now + durationSeconds * 1000L,
        )
    }

    fun disarm() {
        _armedSession.value = null
    }

    fun activeArmedKey(): DigitalKey? {
        val session = _armedSession.value
        if (session != null) {
            if (System.currentTimeMillis() <= session.expiresAtMillis) {
                return session.key
            }
            _armedSession.value = null
        }
        val fallback = autoDefaultKey
        return if (fallback != null && fallback.active && !fallback.biometricRequired) {
            fallback
        } else {
            null
        }
    }

    fun hasLockedDefaultKey(): DigitalKey? {
        val fallback = autoDefaultKey
        return if (fallback != null && fallback.active && fallback.biometricRequired) fallback else null
    }

    fun emitApduEvent(event: HceApduEvent) {
        _hceEvents.tryEmit(event)
    }
}

object NfcAdapterHelper {
    fun getHardwareStatus(context: Context): NfcHardwareStatus {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return NfcHardwareStatus.UNAVAILABLE
        return if (adapter.isEnabled) NfcHardwareStatus.READY else NfcHardwareStatus.DISABLED
    }

    fun isHceSupported(context: Context): Boolean {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return false
        return try {
            CardEmulation.getInstance(adapter)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isDefaultHceService(context: Context): Boolean {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return false
        return try {
            val cardEmulation = CardEmulation.getInstance(adapter)
            val component = ComponentName(context, KeyVaultHceService::class.java)
            cardEmulation.isDefaultServiceForCategory(component, CardEmulation.CATEGORY_OTHER)
        } catch (_: Exception) {
            false
        }
    }

    fun parseTag(tag: Tag): ScannedNfcTag {
        val uidHex = tag.id?.joinToString(":") { byte -> "%02X".format(byte) } ?: ""
        val simpleTechs = tag.techList.map { it.substringAfterLast('.') }
        val resolvedTech = when {
            simpleTechs.any { it.equals("IsoDep", ignoreCase = true) } -> NfcTechType.ISO_DEP
            simpleTechs.any { it.contains("Mifare", ignoreCase = true) } -> NfcTechType.MIFARE
            simpleTechs.any { it.equals("Ndef", ignoreCase = true) } -> NfcTechType.NDEF
            else -> NfcTechType.NFC_A
        }
        val ndefText = extractNdefPayload(tag)
        return ScannedNfcTag(
            uidHex = uidHex.ifBlank { "UNAVAILABLE" },
            techType = resolvedTech,
            techList = simpleTechs,
            ndefPayload = ndefText,
        )
    }

    private fun extractNdefPayload(tag: Tag): String? {
        val ndef = Ndef.get(tag) ?: return null
        val cached = ndef.cachedNdefMessage
        if (cached != null) {
            return parseNdefMessage(cached)
        }
        return try {
            ndef.connect()
            val message: NdefMessage? = ndef.ndefMessage
            message?.let(::parseNdefMessage)
        } catch (_: Exception) {
            null
        } finally {
            try {
                if (ndef.isConnected) ndef.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun parseNdefMessage(message: NdefMessage): String? {
        val record = message.records.firstOrNull() ?: return null
        val payload = record.payload
        if (payload.isEmpty()) return null
        return when {
            record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_TEXT) -> {
                val status = payload[0].toInt()
                val isUtf16 = (status and 0x80) != 0
                val langCodeLength = status and 0x3F
                val charset = if (isUtf16) Charset.forName("UTF-16") else Charsets.UTF_8
                if (payload.size > 1 + langCodeLength) {
                    String(payload, 1 + langCodeLength, payload.size - 1 - langCodeLength, charset)
                } else {
                    null
                }
            }
            record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_URI) -> {
                record.toUri()?.toString()
            }
            else -> String(payload, Charsets.UTF_8).trim().take(120)
        }
    }
}
