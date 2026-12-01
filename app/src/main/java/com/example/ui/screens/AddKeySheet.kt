package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.KeyAccent
import com.example.model.KeyCategory
import com.example.model.NfcTechType
import com.example.nfc.NfcHardwareStatus
import com.example.nfc.ScannedNfcTag
import com.example.ui.components.NfcRadarCanvas
import com.example.ui.components.icon
import com.example.ui.components.primaryColor
import com.example.ui.theme.CyanNfc
import com.example.ui.theme.EmeraldVault

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddKeySheet(
    nfcStatus: NfcHardwareStatus,
    scannedTag: ScannedNfcTag?,
    initialScannedTag: ScannedNfcTag?,
    isSaving: Boolean,
    onSetAddScanMode: (Boolean) -> Unit,
    onOpenNfcSettings: () -> Unit,
    onDismiss: () -> Unit,
    onSaveKey: (
        name: String,
        doorLocation: String,
        nfcUid: String,
        techType: NfcTechType,
        category: KeyCategory,
        accent: KeyAccent,
        biometricRequired: Boolean,
        setAsDefault: Boolean,
        notes: String?,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    DisposableEffect(Unit) {
        onSetAddScanMode(true)
        onDispose {
            onSetAddScanMode(false)
        }
    }

    var name by remember { mutableStateOf("") }
    var doorLocation by remember { mutableStateOf("") }
    var nfcUid by remember { mutableStateOf(initialScannedTag?.uidHex ?: "") }
    var techType by remember {
        mutableStateOf(initialScannedTag?.techType ?: NfcTechType.ISO_DEP)
    }
    var category by remember { mutableStateOf(KeyCategory.HOME) }
    var accent by remember { mutableStateOf(KeyAccent.EMERALD) }
    var biometricRequired by remember { mutableStateOf(true) }
    var setAsDefault by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf(initialScannedTag?.ndefPayload ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(scannedTag) {
        if (scannedTag != null) {
            nfcUid = scannedTag.uidHex
            techType = scannedTag.techType
            if (!scannedTag.ndefPayload.isNullOrBlank() && notes.isBlank()) {
                notes = scannedTag.ndefPayload
            }
            validationError = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Add NFC Digital Key",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Live NFC Scan Box
            val activeTag = scannedTag ?: initialScannedTag
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (activeTag != null) EmeraldVault else CyanNfc.copy(alpha = 0.5f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                        NfcRadarCanvas(
                            active = nfcStatus == NfcHardwareStatus.READY && activeTag == null,
                            accentColor = if (activeTag != null) EmeraldVault else CyanNfc,
                            modifier = Modifier.size(64.dp),
                        )
                        Icon(
                            imageVector = when {
                                activeTag != null -> Icons.Rounded.CheckCircle
                                nfcStatus == NfcHardwareStatus.UNAVAILABLE -> Icons.Rounded.Warning
                                else -> Icons.Rounded.Nfc
                            },
                            contentDescription = "NFC scanner status",
                            tint = if (activeTag != null) EmeraldVault else CyanNfc,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        when {
                            activeTag != null -> {
                                Text(
                                    text = "NFC Card Captured",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldVault,
                                )
                                Text(
                                    text = "UID ${activeTag.uidHex} • ${activeTag.techList.joinToString(", ").ifBlank { activeTag.techType.label }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            nfcStatus == NfcHardwareStatus.READY -> {
                                Text(
                                    text = "Ready to Scan NFC Card",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Hold a physical keycard, fob, or smart tag against the back of your device.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            nfcStatus == NfcHardwareStatus.DISABLED -> {
                                Text(
                                    text = "NFC Is Turned Off",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                                Text(
                                    text = "Enable NFC in device settings to scan a physical card, or enter a credential UID below.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.clickable(onClick = onOpenNfcSettings),
                                )
                            }
                            else -> {
                                Text(
                                    text = "No NFC Radio Detected",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "This device lacks NFC hardware. Enter your smart door credential UID manually.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 50) name = it
                    validationError = null
                },
                label = { Text("Key Name") },
                placeholder = { Text("e.g., Front Door, Studio 4B") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_key_name_input"),
            )

            OutlinedTextField(
                value = doorLocation,
                onValueChange = {
                    if (it.length <= 60) doorLocation = it
                    validationError = null
                },
                label = { Text("Smart Door / Zone") },
                placeholder = { Text("e.g., Main Lobby Reader") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_key_door_input"),
            )

            OutlinedTextField(
                value = nfcUid,
                onValueChange = {
                    if (it.length <= 64) nfcUid = it.uppercase()
                    validationError = null
                },
                label = { Text("NFC Tag UID / Credential ID") },
                placeholder = { Text("Scan card or enter hex UID (e.g., 04:A3:8B:2C)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_key_uid_input"),
            )

            // Tech Type Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "NFC Protocol",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    NfcTechType.entries.forEach { item ->
                        FilterChip(
                            selected = techType == item,
                            onClick = { techType = item },
                            label = { Text(item.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        )
                    }
                }
            }

            // Category Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Door Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    KeyCategory.entries.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            leadingIcon = {
                                Icon(
                                    imageVector = item.icon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(item.label) },
                        )
                    }
                }
            }

            // Accent Color Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Card Finish",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KeyAccent.entries.forEach { item ->
                        val color = item.primaryColor()
                        val selected = accent == item
                        Surface(
                            shape = CircleShape,
                            color = color,
                            border = BorderStroke(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) Color.White else color.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { accent = item },
                        ) {}
                    }
                }
            }

            // Security Toggles
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = CyanNfc,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Require Biometric Auth",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Verify identity before NFC unlock or HCE arming",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = biometricRequired,
                            onCheckedChange = { biometricRequired = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldVault),
                            modifier = Modifier.testTag("add_key_biometric_switch"),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Set as Primary Key",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Pin to top of KeyVault deck",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = setAsDefault,
                            onCheckedChange = { setAsDefault = it },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 200) notes = it },
                label = { Text("Notes (Optional)") },
                placeholder = { Text("Access hours, NDEF tag payload, or lock ID") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    when {
                        name.isBlank() -> validationError = "Enter a key name."
                        doorLocation.isBlank() -> validationError = "Enter the smart door or zone name."
                        nfcUid.isBlank() -> validationError = "Scan an NFC card or enter a credential UID."
                        else -> onSaveKey(
                            name,
                            doorLocation,
                            nfcUid,
                            techType,
                            category,
                            accent,
                            biometricRequired,
                            setAsDefault,
                            notes.takeIf { it.isNotBlank() },
                        )
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldVault,
                    contentColor = Color(0xFF02261A),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_key_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color(0xFF02261A),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = "Save Key to Vault",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
