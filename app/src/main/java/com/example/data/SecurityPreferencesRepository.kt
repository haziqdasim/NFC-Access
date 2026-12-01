package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.securityDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "keyvault_security_prefs"
)

data class SecurityPreferences(
    val requireBiometricOnLaunch: Boolean = false,
    val hceArmDurationSeconds: Int = 60,
    val vibrateOnNfcTap: Boolean = true,
)

class SecurityPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.securityDataStore

    private object Keys {
        val REQUIRE_BIOMETRIC_LAUNCH = booleanPreferencesKey("require_biometric_launch")
        val HCE_ARM_DURATION_SEC = intPreferencesKey("hce_arm_duration_sec")
        val VIBRATE_ON_TAP = booleanPreferencesKey("vibrate_on_tap")
    }

    val preferences: Flow<SecurityPreferences> = dataStore.data.map { prefs ->
        SecurityPreferences(
            requireBiometricOnLaunch = prefs[Keys.REQUIRE_BIOMETRIC_LAUNCH] ?: false,
            hceArmDurationSeconds = prefs[Keys.HCE_ARM_DURATION_SEC] ?: 60,
            vibrateOnNfcTap = prefs[Keys.VIBRATE_ON_TAP] ?: true,
        )
    }

    suspend fun setRequireBiometricOnLaunch(enabled: Boolean) {
        dataStore.edit { it[Keys.REQUIRE_BIOMETRIC_LAUNCH] = enabled }
    }

    suspend fun setHceArmDurationSeconds(seconds: Int) {
        dataStore.edit { it[Keys.HCE_ARM_DURATION_SEC] = seconds.coerceIn(15, 180) }
    }

    suspend fun setVibrateOnNfcTap(enabled: Boolean) {
        dataStore.edit { it[Keys.VIBRATE_ON_TAP] = enabled }
    }
}
