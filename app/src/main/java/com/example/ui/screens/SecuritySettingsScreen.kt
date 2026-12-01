package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.biometric.BiometricCapability
import com.example.data.SecurityPreferences
import com.example.nfc.NfcHardwareStatus
import com.example.ui.theme.AmberSecurity
import com.example.ui.theme.CyanNfc
import com.example.ui.theme.EmeraldVault
import com.example.ui.theme.RoseDenied

@Composable
fun SecuritySettingsScreen(
    biometricCapability: BiometricCapability,
    nfcStatus: NfcHardwareStatus,
    hceSupported: Boolean,
    isDefaultHceService: Boolean,
    securityPrefs: SecurityPreferences,
    onToggleLaunchBiometric: (Boolean) -> Unit,
    onSelectHceTimeout: (Int) -> Unit,
    onToggleVibrate: (Boolean) -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onOpenNfcSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Biometric Security Card
            item {
                val (bioTitle, bioDesc, bioColor) = when (biometricCapability) {
                    BiometricCapability.AVAILABLE -> Triple(
                        "Biometric Hardware Ready",
                        "Fingerprint, face, or device credential authentication is active.",
                        EmeraldVault,
                    )
                    BiometricCapability.NONE_ENROLLED -> Triple(
                        "No Biometrics Enrolled",
                        "Add a fingerprint, face unlock, or PIN in Android Settings to enable vault locking.",
                        AmberSecurity,
                    )
                    BiometricCapability.UNAVAILABLE -> Triple(
                        "Biometric Sensor Unavailable",
                        "Hardware biometric authentication is not available on this device.",
                        RoseDenied,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, bioColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = bioColor,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bioTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    bioDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (biometricCapability == BiometricCapability.NONE_ENROLLED) {
                            OutlinedButton(
                                onClick = onOpenSecuritySettings,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Open Device Security Settings")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Lock KeyVault on Launch",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "Require biometric authentication when opening the app",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = securityPrefs.requireBiometricOnLaunch,
                                enabled = biometricCapability == BiometricCapability.AVAILABLE,
                                onCheckedChange = onToggleLaunchBiometric,
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldVault),
                                modifier = Modifier.testTag("launch_biometric_switch"),
                            )
                        }
                    }
                }
            }

            // NFC & HCE Configuration Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Nfc,
                                contentDescription = null,
                                tint = CyanNfc,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("NFC & Card Emulation", style = MaterialTheme.typography.titleMedium)
                                val statusLine = buildString {
                                    append("Radio: ${nfcStatus.name}")
                                    append(" • HCE: ${if (hceSupported) "Supported" else "Unavailable"}")
                                    if (hceSupported) {
                                        append(if (isDefaultHceService) " (Active)" else " (Background)")
                                    }
                                }
                                Text(
                                    text = statusLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (nfcStatus != NfcHardwareStatus.UNAVAILABLE) {
                            OutlinedButton(
                                onClick = onOpenNfcSettings,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    if (nfcStatus == NfcHardwareStatus.DISABLED) "Enable NFC in Settings" else "Open NFC System Settings"
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "HCE Arm Window",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(30, 60, 120).forEach { seconds ->
                                    FilterChip(
                                        selected = securityPrefs.hceArmDurationSeconds == seconds,
                                        onClick = { onSelectHceTimeout(seconds) },
                                        label = { Text("${seconds}s") },
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Haptic Feedback on NFC Tap", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Vibrate when an NFC card or door reader is detected",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = securityPrefs.vibrateOnNfcTap,
                                onCheckedChange = onToggleVibrate,
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldVault),
                            )
                        }
                    }
                }
            }

            // Local Vault Storage Info Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = EmeraldVault,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "On-Device KeyVault Storage",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Your digital keys and access logs are stored privately in Android's app sandbox on this device—no external account required.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}
