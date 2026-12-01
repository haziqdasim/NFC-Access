package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.DigitalKey
import com.example.nfc.ArmedKeySession
import com.example.nfc.NfcHardwareStatus
import com.example.nfc.ScannedNfcTag
import com.example.ui.components.CompactKeyTile
import com.example.ui.components.DigitalKeyHeroCard
import com.example.ui.components.NfcRadarCanvas
import com.example.ui.theme.AmberSecurity
import com.example.ui.theme.CyanNfc
import com.example.ui.theme.EmeraldVault
import com.example.ui.theme.RoseDenied
import com.example.ui.viewmodel.CardTapFeedback
import com.example.ui.viewmodel.UiState

@Composable
fun KeysWalletScreen(
    keysState: UiState<List<DigitalKey>>,
    selectedKeyId: String?,
    armedSession: ArmedKeySession?,
    remainingArmSeconds: Int,
    hceDurationSeconds: Int,
    nfcStatus: NfcHardwareStatus,
    cardTapFeedback: CardTapFeedback,
    onSelectKey: (DigitalKey) -> Unit,
    onArmOrDisarmKey: (DigitalKey) -> Unit,
    onToggleKeyActive: (DigitalKey) -> Unit,
    onOpenKeyDetails: (DigitalKey) -> Unit,
    onOpenAddKey: (ScannedNfcTag?) -> Unit,
    onOpenNfcSettings: () -> Unit,
    onDismissFeedback: () -> Unit,
    onRetryBiometricForCardTap: (DigitalKey) -> Unit,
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
            // NFC Sensor Live Status Pill
            item {
                NfcSensorBanner(
                    nfcStatus = nfcStatus,
                    isArmed = armedSession != null,
                    onOpenNfcSettings = onOpenNfcSettings,
                )
            }

            // Live Physical NFC Card Tap Feedback Banner
            item {
                AnimatedVisibility(
                    visible = cardTapFeedback !is CardTapFeedback.Idle,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    CardTapFeedbackBanner(
                        feedback = cardTapFeedback,
                        onDismiss = onDismissFeedback,
                        onRegisterUnknownCard = { tag ->
                            onDismissFeedback()
                            onOpenAddKey(tag)
                        },
                        onVerifyBiometric = onRetryBiometricForCardTap,
                    )
                }
            }

            when (keysState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = EmeraldVault)
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = keysState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    val keys = keysState.data
                    if (keys.isEmpty()) {
                        item {
                            EmptyKeysState(
                                nfcStatus = nfcStatus,
                                onAddKeyClick = { onOpenAddKey(null) },
                            )
                        }
                    } else {
                        val heroKey = keys.firstOrNull { it.id == selectedKeyId } ?: keys.first()
                        val isHeroArmed = armedSession?.key?.id == heroKey.id

                        item {
                            DigitalKeyHeroCard(
                                key = heroKey,
                                isArmed = isHeroArmed,
                                remainingSeconds = if (isHeroArmed) remainingArmSeconds else 0,
                                maxSeconds = hceDurationSeconds,
                                onArmOrDisarm = { onArmOrDisarmKey(heroKey) },
                                onOpenDetails = { onOpenKeyDetails(heroKey) },
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "ALL KEYS (${keys.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(
                                    onClick = { onOpenAddKey(null) },
                                    modifier = Modifier.testTag("add_key_inline_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Scan / Add Key")
                                }
                            }
                        }

                        items(keys, key = { it.id }) { keyItem ->
                            CompactKeyTile(
                                key = keyItem,
                                isSelected = keyItem.id == heroKey.id,
                                isArmed = armedSession?.key?.id == keyItem.id,
                                onSelect = { onSelectKey(keyItem) },
                                onToggleActive = { onToggleKeyActive(keyItem) },
                                onOpenDetails = { onOpenKeyDetails(keyItem) },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun NfcSensorBanner(
    nfcStatus: NfcHardwareStatus,
    isArmed: Boolean,
    onOpenNfcSettings: () -> Unit,
) {
    val (bgColor, accent, title, subtitle) = when {
        isArmed -> Quad(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            EmeraldVault,
            "NFC HCE Transmitting Credential",
            "Hold the back of your device against the smart door NFC reader.",
        )
        nfcStatus == NfcHardwareStatus.READY -> Quad(
            MaterialTheme.colorScheme.surface,
            CyanNfc,
            "NFC Sensor Ready",
            "Hold an NFC keycard near your device sensor to verify or unlock.",
        )
        nfcStatus == NfcHardwareStatus.DISABLED -> Quad(
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
            AmberSecurity,
            "NFC Is Turned Off",
            "Tap here to enable NFC in system settings.",
        )
        else -> Quad(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "NFC Hardware Unavailable",
            "This device/emulator has no NFC radio; manage cloud keys & logs below.",
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (nfcStatus == NfcHardwareStatus.DISABLED) {
                    Modifier.clickable(onClick = onOpenNfcSettings)
                } else {
                    Modifier
                }
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (nfcStatus == NfcHardwareStatus.UNAVAILABLE) Icons.Rounded.SensorsOff else Icons.Rounded.Nfc,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CardTapFeedbackBanner(
    feedback: CardTapFeedback,
    onDismiss: () -> Unit,
    onRegisterUnknownCard: (ScannedNfcTag) -> Unit,
    onVerifyBiometric: (DigitalKey) -> Unit,
) {
    when (feedback) {
        CardTapFeedback.Idle -> Unit
        is CardTapFeedback.VerifiedGrant -> {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, EmeraldVault),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldVault,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${feedback.key.name} • Access Granted",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = feedback.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                    }
                }
            }
        }

        is CardTapFeedback.AccessDenied -> {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.5.dp, RoseDenied),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = RoseDenied,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${feedback.title} • Denied",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = feedback.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                    }
                }
            }
        }

        is CardTapFeedback.PendingBiometric -> {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.5.dp, CyanNfc),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = CyanNfc,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Card Detected: ${feedback.key.name}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Biometric verification required to complete unlock.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                        }
                    }
                    Button(
                        onClick = { onVerifyBiometric(feedback.key) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Verify Identity")
                    }
                }
            }
        }

        is CardTapFeedback.UnregisteredCard -> {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, AmberSecurity.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Nfc, contentDescription = null, tint = AmberSecurity)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unregistered NFC Card Scanned", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "UID ${feedback.scannedTag.uidHex} • ${feedback.scannedTag.techType.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Ignore")
                        }
                        Button(
                            onClick = { onRegisterUnknownCard(feedback.scannedTag) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldVault,
                                contentColor = Color(0xFF02261A),
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Register Key", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyKeysState(
    nfcStatus: NfcHardwareStatus,
    onAddKeyClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(110.dp)) {
                NfcRadarCanvas(
                    active = nfcStatus == NfcHardwareStatus.READY,
                    accentColor = EmeraldVault,
                    modifier = Modifier.size(110.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.Nfc,
                    contentDescription = null,
                    tint = EmeraldVault,
                    modifier = Modifier.size(38.dp),
                )
            }

            Text(
                text = "Your KeyVault Is Empty",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )

            Text(
                text = "Scan an NFC keycard or smart tag to register your first door credential with biometric protection.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onAddKeyClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldVault,
                    contentColor = Color(0xFF02261A),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("empty_state_add_key_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Scan or Add First Key",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
