package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KeyVaultRepository
import com.example.data.SecurityPreferences
import com.example.data.SecurityPreferencesRepository
import com.example.model.AccessEventType
import com.example.model.AccessLog
import com.example.model.AccessStatus
import com.example.model.DigitalKey
import com.example.model.KeyAccent
import com.example.model.KeyCategory
import com.example.model.NfcTechType
import com.example.nfc.ArmedKeySession
import com.example.nfc.HceSessionManager
import com.example.nfc.NfcForegroundBus
import com.example.nfc.ScannedNfcTag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface CardTapFeedback {
    data object Idle : CardTapFeedback
    data class PendingBiometric(val key: DigitalKey, val scannedTag: ScannedNfcTag) : CardTapFeedback
    data class VerifiedGrant(val key: DigitalKey, val message: String) : CardTapFeedback
    data class AccessDenied(val title: String, val reason: String, val uidHex: String) : CardTapFeedback
    data class UnregisteredCard(val scannedTag: ScannedNfcTag) : CardTapFeedback
}

class KeyVaultViewModel(
    private val repository: KeyVaultRepository,
    private val prefsRepository: SecurityPreferencesRepository,
) : ViewModel() {

    val keysState: StateFlow<UiState<List<DigitalKey>>> = repository.observeKeys()
        .map<List<DigitalKey>, UiState<List<DigitalKey>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing keys", error)
            emit(UiState.Error(error.message ?: "Failed to load digital keys"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val logsState: StateFlow<UiState<List<AccessLog>>> = repository.observeAccessLogs()
        .map<List<AccessLog>, UiState<List<AccessLog>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing access logs", error)
            emit(UiState.Error(error.message ?: "Failed to load access logs"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val securityPrefs: StateFlow<SecurityPreferences> = prefsRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SecurityPreferences(),
        )

    val armedSession: StateFlow<ArmedKeySession?> = HceSessionManager.armedSession

    private val _selectedKeyId = MutableStateFlow<String?>(null)
    val selectedKeyId: StateFlow<String?> = _selectedKeyId.asStateFlow()

    private val _remainingArmSeconds = MutableStateFlow(0)
    val remainingArmSeconds: StateFlow<Int> = _remainingArmSeconds.asStateFlow()

    private val _lastScannedTagForAdd = MutableStateFlow<ScannedNfcTag?>(null)
    val lastScannedTagForAdd: StateFlow<ScannedNfcTag?> = _lastScannedTagForAdd.asStateFlow()

    private val _isAddScanModeActive = MutableStateFlow(false)
    val isAddScanModeActive: StateFlow<Boolean> = _isAddScanModeActive.asStateFlow()

    private val _cardTapFeedback = MutableStateFlow<CardTapFeedback>(CardTapFeedback.Idle)
    val cardTapFeedback: StateFlow<CardTapFeedback> = _cardTapFeedback.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    init {
        viewModelScope.launch {
            keysState.collect { state ->
                val keys = (state as? UiState.Success)?.data
                val preferred = keys?.firstOrNull { it.active && it.defaultKey }
                    ?: keys?.firstOrNull { it.active }
                HceSessionManager.setAutoDefaultKey(preferred)
            }
        }

        viewModelScope.launch {
            NfcForegroundBus.tags.collect { tag ->
                onNfcTagScanned(tag)
            }
        }

        viewModelScope.launch {
            HceSessionManager.hceEvents.collect { event ->
                if (event.granted && event.keyId != "none") {
                    _actionMessage.value = "NFC unlock sent: ${event.keyName}"
                } else if (!event.granted) {
                    _actionMessage.value = event.detail
                }
            }
        }

        viewModelScope.launch {
            while (true) {
                val session = HceSessionManager.armedSession.value
                if (session != null) {
                    val remainingMs = session.expiresAtMillis - System.currentTimeMillis()
                    if (remainingMs <= 0L) {
                        HceSessionManager.disarm()
                        _remainingArmSeconds.value = 0
                    } else {
                        _remainingArmSeconds.value = ((remainingMs + 999L) / 1000L).toInt()
                    }
                } else {
                    _remainingArmSeconds.value = 0
                }
                delay(500L)
            }
        }
    }

    fun selectKey(keyId: String) {
        _selectedKeyId.value = keyId
    }

    fun setAddScanMode(active: Boolean) {
        _isAddScanModeActive.value = active
        if (!active) {
            _lastScannedTagForAdd.value = null
        }
    }

    fun clearScannedTagForAdd() {
        _lastScannedTagForAdd.value = null
    }

    fun dismissCardTapFeedback() {
        _cardTapFeedback.value = CardTapFeedback.Idle
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun onNfcTagScanned(tag: ScannedNfcTag) {
        if (_isAddScanModeActive.value) {
            _lastScannedTagForAdd.value = tag
            return
        }

        val currentKeys = (keysState.value as? UiState.Success)?.data ?: emptyList()
        val normalizedTagUid = KeyVaultRepository.normalizeUid(tag.uidHex)
        val matchedKey = currentKeys.firstOrNull {
            KeyVaultRepository.normalizeUid(it.nfcUid) == normalizedTagUid
        }

        if (matchedKey == null) {
            _cardTapFeedback.value = CardTapFeedback.UnregisteredCard(tag)
            viewModelScope.launch {
                repository.logAccessEvent(
                    keyId = "unregistered",
                    keyName = "Unknown NFC Card",
                    doorLocation = "Device NFC Sensor",
                    nfcUid = tag.uidHex,
                    eventType = AccessEventType.CARD_SCAN,
                    status = AccessStatus.DENIED,
                    detail = "Unregistered ${tag.techType.label} card scanned",
                )
            }
            return
        }

        _selectedKeyId.value = matchedKey.id

        if (!matchedKey.active) {
            _cardTapFeedback.value = CardTapFeedback.AccessDenied(
                title = matchedKey.name,
                reason = "This key is currently paused. Re-enable it to unlock.",
                uidHex = matchedKey.nfcUid,
            )
            viewModelScope.launch {
                repository.logAccessEvent(
                    keyId = matchedKey.id,
                    keyName = matchedKey.name,
                    doorLocation = matchedKey.doorLocation,
                    nfcUid = matchedKey.nfcUid,
                    eventType = AccessEventType.CARD_TAP_USE,
                    status = AccessStatus.DENIED,
                    detail = "Card tap blocked because key is paused",
                )
            }
            return
        }

        if (matchedKey.biometricRequired) {
            _cardTapFeedback.value = CardTapFeedback.PendingBiometric(matchedKey, tag)
        } else {
            completePhysicalCardGrant(matchedKey, biometricUsed = false)
        }
    }

    fun completePhysicalCardGrant(key: DigitalKey, biometricUsed: Boolean) {
        val reason = if (biometricUsed) {
            "Biometric verified • Physical NFC card matched"
        } else {
            "Physical NFC card matched at sensor"
        }
        _cardTapFeedback.value = CardTapFeedback.VerifiedGrant(key, reason)
        viewModelScope.launch {
            repository.recordKeyUsed(key.id)
            repository.logAccessEvent(
                keyId = key.id,
                keyName = key.name,
                doorLocation = key.doorLocation,
                nfcUid = key.nfcUid,
                eventType = AccessEventType.CARD_TAP_USE,
                status = AccessStatus.GRANTED,
                detail = reason,
            )
        }
    }

    fun recordBiometricDeniedForCardTap(key: DigitalKey, reason: String) {
        _cardTapFeedback.value = CardTapFeedback.AccessDenied(
            title = key.name,
            reason = reason,
            uidHex = key.nfcUid,
        )
        viewModelScope.launch {
            repository.logAccessEvent(
                keyId = key.id,
                keyName = key.name,
                doorLocation = key.doorLocation,
                nfcUid = key.nfcUid,
                eventType = AccessEventType.CARD_TAP_USE,
                status = AccessStatus.DENIED,
                detail = "Biometric verification failed: $reason".take(160),
            )
        }
    }

    fun armKeyForHce(key: DigitalKey, biometricVerified: Boolean) {
        val duration = securityPrefs.value.hceArmDurationSeconds
        HceSessionManager.armKey(key, duration)
        _remainingArmSeconds.value = duration
        viewModelScope.launch {
            repository.recordKeyUsed(key.id)
            repository.logAccessEvent(
                keyId = key.id,
                keyName = key.name,
                doorLocation = key.doorLocation,
                nfcUid = key.nfcUid,
                eventType = AccessEventType.BIOMETRIC_ARM,
                status = AccessStatus.ARMED,
                detail = if (biometricVerified) {
                    "Biometric verified • NFC HCE armed for ${duration}s"
                } else {
                    "NFC HCE armed for ${duration}s"
                },
            )
        }
    }

    fun disarmHce() {
        HceSessionManager.disarm()
        _remainingArmSeconds.value = 0
    }

    fun addKey(
        name: String,
        doorLocation: String,
        nfcUid: String,
        techType: NfcTechType,
        category: KeyCategory,
        accentColor: KeyAccent,
        biometricRequired: Boolean,
        setAsDefault: Boolean,
        notes: String?,
        onComplete: (Boolean) -> Unit,
    ) {
        val currentKeys = (keysState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.addKey(
                name = name,
                doorLocation = doorLocation,
                nfcUid = nfcUid,
                techType = techType,
                category = category,
                accentColor = accentColor,
                biometricRequired = biometricRequired,
                setAsDefault = setAsDefault,
                notes = notes,
                existingKeys = currentKeys,
            )
            _isMutating.value = false
            result.onSuccess { newId ->
                _selectedKeyId.value = newId
                _actionMessage.value = "Key added to vault"
                onComplete(true)
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not save key"
                onComplete(false)
            }
        }
    }

    fun updateKeyDetails(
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
        onComplete: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateKeyDetails(
                keyId = keyId,
                name = name,
                doorLocation = doorLocation,
                nfcUid = nfcUid,
                techType = techType,
                category = category,
                accentColor = accentColor,
                biometricRequired = biometricRequired,
                active = active,
                notes = notes,
            )
            _isMutating.value = false
            result.onSuccess {
                _actionMessage.value = "Key updated"
                onComplete(true)
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Failed to update key"
                onComplete(false)
            }
        }
    }

    fun toggleKeyActive(key: DigitalKey) {
        if (key.active && armedSession.value?.key?.id == key.id) {
            disarmHce()
        }
        viewModelScope.launch {
            repository.toggleKeyActive(key.id, !key.active)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun toggleKeyBiometric(key: DigitalKey) {
        viewModelScope.launch {
            repository.toggleKeyBiometric(key.id, !key.biometricRequired)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun setDefaultKey(key: DigitalKey) {
        viewModelScope.launch {
            repository.setDefaultKey(key.id)
                .onSuccess {
                    _selectedKeyId.value = key.id
                    _actionMessage.value = "${key.name} set as primary key"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not set primary key" }
        }
    }

    fun deleteKey(key: DigitalKey, onComplete: () -> Unit = {}) {
        if (armedSession.value?.key?.id == key.id) {
            disarmHce()
        }
        viewModelScope.launch {
            _isMutating.value = true
            repository.deleteKey(key.id)
                .onSuccess {
                    if (_selectedKeyId.value == key.id) {
                        _selectedKeyId.value = null
                    }
                    _actionMessage.value = "${key.name} removed"
                    onComplete()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not remove key" }
            _isMutating.value = false
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            _isMutating.value = true
            repository.clearAccessLogs()
                .onSuccess { _actionMessage.value = "Access history cleared" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not clear logs" }
            _isMutating.value = false
        }
    }

    fun setRequireBiometricOnLaunch(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setRequireBiometricOnLaunch(enabled) }
    }

    fun setHceArmDurationSeconds(seconds: Int) {
        viewModelScope.launch { prefsRepository.setHceArmDurationSeconds(seconds) }
    }

    fun setVibrateOnNfcTap(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setVibrateOnNfcTap(enabled) }
    }

    private companion object {
        const val TAG = "KeyVaultVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
