package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class KeyCategory(val wireValue: String, val label: String) {
    HOME("HOME", "Home"),
    OFFICE("OFFICE", "Office"),
    GARAGE("GARAGE", "Garage"),
    GATE("GATE", "Gate"),
    VAULT("VAULT", "Secure Room");

    companion object {
        fun fromWire(raw: String?): KeyCategory =
            entries.firstOrNull { it.wireValue == raw } ?: HOME
    }
}

enum class KeyAccent(val wireValue: String, val label: String) {
    EMERALD("EMERALD", "Emerald"),
    CYAN("CYAN", "Cyan"),
    AMBER("AMBER", "Amber"),
    VIOLET("VIOLET", "Violet"),
    SLATE("SLATE", "Titanium");

    companion object {
        fun fromWire(raw: String?): KeyAccent =
            entries.firstOrNull { it.wireValue == raw } ?: EMERALD
    }
}

enum class NfcTechType(val wireValue: String, val label: String) {
    ISO_DEP("ISO-DEP", "ISO-DEP"),
    MIFARE("MIFARE", "MIFARE"),
    NDEF("NDEF", "NDEF"),
    NFC_A("NFC-A", "NFC-A"),
    HCE_VIRTUAL("HCE-VIRTUAL", "HCE Virtual");

    companion object {
        fun fromWire(raw: String?): NfcTechType =
            entries.firstOrNull { it.wireValue == raw } ?: ISO_DEP
    }
}

enum class AccessEventType(val wireValue: String, val label: String) {
    HCE_TAP("HCE_TAP", "NFC Door Tap"),
    CARD_SCAN("CARD_SCAN", "Card Scan"),
    BIOMETRIC_ARM("BIOMETRIC_ARM", "Biometric Arm"),
    KEY_REGISTERED("KEY_REGISTERED", "Key Added"),
    CARD_TAP_USE("CARD_TAP_USE", "Card Unlock");

    companion object {
        fun fromWire(raw: String?): AccessEventType =
            entries.firstOrNull { it.wireValue == raw } ?: CARD_TAP_USE
    }
}

enum class AccessStatus(val wireValue: String, val label: String) {
    GRANTED("GRANTED", "Granted"),
    DENIED("DENIED", "Denied"),
    ARMED("ARMED", "Armed");

    companion object {
        fun fromWire(raw: String?): AccessStatus =
            entries.firstOrNull { it.wireValue == raw } ?: GRANTED
    }
}

@Entity(tableName = "digital_keys")
data class DigitalKey(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val doorLocation: String = "",
    val nfcUid: String = "",
    val techType: String = NfcTechType.ISO_DEP.wireValue,
    val category: String = KeyCategory.HOME.wireValue,
    val accentColor: String = KeyAccent.EMERALD.wireValue,
    val active: Boolean = true,
    val biometricRequired: Boolean = true,
    val defaultKey: Boolean = false,
    val notes: String? = null,
    val lastUsedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val categoryEnum: KeyCategory get() = KeyCategory.fromWire(category)
    val accentEnum: KeyAccent get() = KeyAccent.fromWire(accentColor)
    val techTypeEnum: NfcTechType get() = NfcTechType.fromWire(techType)
}

@Entity(tableName = "access_logs")
data class AccessLog(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val keyId: String = "",
    val keyName: String = "",
    val doorLocation: String = "",
    val nfcUid: String = "",
    val eventType: String = AccessEventType.CARD_TAP_USE.wireValue,
    val status: String = AccessStatus.GRANTED.wireValue,
    val detail: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val eventTypeEnum: AccessEventType get() = AccessEventType.fromWire(eventType)
    val statusEnum: AccessStatus get() = AccessStatus.fromWire(status)
}
