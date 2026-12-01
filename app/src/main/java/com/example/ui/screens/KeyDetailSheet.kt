package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.example.model.DigitalKey
import com.example.model.KeyAccent
import com.example.model.KeyCategory
import com.example.model.NfcTechType
import com.example.ui.components.icon
import com.example.ui.components.primaryColor
import com.example.ui.theme.AmberSecurity
import com.example.ui.theme.CyanNfc
import com.example.ui.theme.EmeraldVault
import com.example.ui.theme.RoseDenied
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyDetailSheet(
    key: DigitalKey,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveChanges: (
        name: String,
        doorLocation: String,
        nfcUid: String,
        techType: NfcTechType,
        category: KeyCategory,
        accent: KeyAccent,
        biometricRequired: Boolean,
        active: Boolean,
        notes: String,
    ) -> Unit,
    onSetAsDefault: () -> Unit,
    onDeleteKey: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(key.id) { mutableStateOf(key.name) }
    var doorLocation by remember(key.id) { mutableStateOf(key.doorLocation) }
    var nfcUid by remember(key.id) { mutableStateOf(key.nfcUid) }
    var techType by remember(key.id) { mutableStateOf(key.techTypeEnum) }
    var category by remember(key.id) { mutableStateOf(key.categoryEnum) }
    var accent by remember(key.id) { mutableStateOf(key.accentEnum) }
    var biometricRequired by remember(key.id) { mutableStateOf(key.biometricRequired) }
    var active by remember(key.id) { mutableStateOf(key.active) }
    var notes by remember(key.id) { mutableStateOf(key.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val formatter = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Manage Key",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (!key.defaultKey) {
                    OutlinedButton(
                        onClick = onSetAsDefault,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = AmberSecurity,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Set Primary")
                    }
                }
            }

            if (key.lastUsedAtMillis != null) {
                Text(
                    text = "Last used: ${formatter.format(Date(key.lastUsedAtMillis))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 50) name = it },
                label = { Text("Key Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = doorLocation,
                onValueChange = { if (it.length <= 60) doorLocation = it },
                label = { Text("Smart Door / Zone") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = nfcUid,
                onValueChange = { if (it.length <= 64) nfcUid = it.uppercase() },
                label = { Text("NFC UID / Credential ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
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
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                KeyCategory.entries.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        leadingIcon = {
                            Icon(item.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(item.label) },
                    )
                }
            }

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
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { accent = item },
                    ) {}
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = CyanNfc)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric Verification", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Require biometric prompt before unlocking",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = biometricRequired,
                            onCheckedChange = { biometricRequired = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldVault),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Key Active", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Pause key temporarily without deleting it",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = active,
                            onCheckedChange = { active = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldVault),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 200) notes = it },
                label = { Text("Notes") },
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RoseDenied.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseDenied),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("delete_key_button"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete key")
                }

                Button(
                    onClick = {
                        when {
                            name.isBlank() -> validationError = "Key name cannot be empty."
                            doorLocation.isBlank() -> validationError = "Door location cannot be empty."
                            nfcUid.isBlank() -> validationError = "NFC UID cannot be empty."
                            else -> onSaveChanges(
                                name,
                                doorLocation,
                                nfcUid,
                                techType,
                                category,
                                accent,
                                biometricRequired,
                                active,
                                notes,
                            )
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldVault,
                        contentColor = Color(0xFF02261A),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("update_key_button"),
                ) {
                    Text(
                        text = "Save Changes",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove Digital Key?") },
            text = { Text("\"${key.name}\" will be removed from your KeyVault and can no longer be armed for NFC access.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteKey()
                    }
                ) {
                    Text("Remove", color = RoseDenied)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
