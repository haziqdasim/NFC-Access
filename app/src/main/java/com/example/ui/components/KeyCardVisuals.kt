package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Fence
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DigitalKey
import com.example.model.KeyAccent
import com.example.model.KeyCategory
import com.example.ui.theme.AmberSecurity
import com.example.ui.theme.CyanNfc
import com.example.ui.theme.EmeraldVault
import com.example.ui.theme.RoseDenied
import com.example.ui.theme.VioletKey

fun KeyAccent.primaryColor(): Color = when (this) {
    KeyAccent.EMERALD -> EmeraldVault
    KeyAccent.CYAN -> CyanNfc
    KeyAccent.AMBER -> AmberSecurity
    KeyAccent.VIOLET -> VioletKey
    KeyAccent.SLATE -> Color(0xFF94A3B8)
}

fun KeyAccent.gradientColors(): List<Color> = when (this) {
    KeyAccent.EMERALD -> listOf(Color(0xFF0A2A24), Color(0xFF101C2E), Color(0xFF0B1F1D))
    KeyAccent.CYAN -> listOf(Color(0xFF0A2438), Color(0xFF10182C), Color(0xFF082032))
    KeyAccent.AMBER -> listOf(Color(0xFF2B1D0A), Color(0xFF141826), Color(0xFF261909))
    KeyAccent.VIOLET -> listOf(Color(0xFF22163B), Color(0xFF12182B), Color(0xFF1C1433))
    KeyAccent.SLATE -> listOf(Color(0xFF1A2233), Color(0xFF101725), Color(0xFF1D2638))
}

fun KeyCategory.icon(): ImageVector = when (this) {
    KeyCategory.HOME -> Icons.Rounded.DoorFront
    KeyCategory.OFFICE -> Icons.Rounded.Apartment
    KeyCategory.GARAGE -> Icons.Rounded.Garage
    KeyCategory.GATE -> Icons.Rounded.Fence
    KeyCategory.VAULT -> Icons.Rounded.Shield
}

@Composable
fun KeyVaultShieldGraphic(
    isAnimating: Boolean,
    accentColor: Color = EmeraldVault,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "vault_shield_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val minDim = size.minDimension

        if (isAnimating) {
            for (i in 0..2) {
                val phase = (pulse + i * 0.33f) % 1f
                val radius = minDim * (0.28f + phase * 0.22f)
                val alpha = (1f - phase) * 0.42f
                drawCircle(
                    color = accentColor.copy(alpha = alpha),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }
        }

        // Shield body
        val w = minDim * 0.48f
        val h = minDim * 0.56f
        val left = center.x - w / 2f
        val top = center.y - h / 2f
        val shieldPath = Path().apply {
            moveTo(center.x, top)
            lineTo(left + w, top + h * 0.17f)
            lineTo(left + w, top + h * 0.52f)
            cubicTo(
                left + w, top + h * 0.78f,
                center.x + w * 0.22f, top + h * 0.94f,
                center.x, top + h,
            )
            cubicTo(
                center.x - w * 0.22f, top + h * 0.94f,
                left, top + h * 0.78f,
                left, top + h * 0.52f,
            )
            lineTo(left, top + h * 0.17f)
            close()
        }

        drawPath(
            path = shieldPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF15253F), Color(0xFF0B1322)),
                start = Offset(left, top),
                end = Offset(left + w, top + h),
            ),
        )
        drawPath(
            path = shieldPath,
            color = accentColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )

        // Keyhole circle + stem
        val holeCenter = Offset(center.x, center.y - minDim * 0.03f)
        drawCircle(
            color = Color.White,
            radius = minDim * 0.055f,
            center = holeCenter,
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(center.x - minDim * 0.025f, holeCenter.y + minDim * 0.03f),
            size = Size(minDim * 0.05f, minDim * 0.11f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
    }
}

@Composable
fun NfcRadarCanvas(
    active: Boolean,
    accentColor: Color = CyanNfc,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "nfc_radar")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radar_phase",
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension * 0.46f
        if (active) {
            for (ring in 0..2) {
                val p = (phase + ring * 0.33f) % 1f
                drawCircle(
                    color = accentColor.copy(alpha = (1f - p) * 0.55f),
                    radius = maxR * (0.28f + 0.72f * p),
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }
        } else {
            drawCircle(
                color = accentColor.copy(alpha = 0.28f),
                radius = maxR * 0.68f,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
        }
        drawCircle(
            color = accentColor.copy(alpha = 0.16f),
            radius = maxR * 0.34f,
            center = center,
        )
        drawCircle(
            color = accentColor,
            radius = maxR * 0.34f,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

@Composable
fun DigitalKeyHeroCard(
    key: DigitalKey,
    isArmed: Boolean,
    remainingSeconds: Int,
    maxSeconds: Int,
    onArmOrDisarm: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = key.accentEnum.primaryColor()
    val borderColor = if (isArmed) EmeraldVault else accent.copy(alpha = 0.45f)

    Surface(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, borderColor),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("hero_key_card"),
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(key.accentEnum.gradientColors()))
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Header row: Category badge, status, settings button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = key.categoryEnum.icon(),
                                contentDescription = key.categoryEnum.label,
                                tint = accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = key.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (key.defaultKey) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "Primary key",
                                        tint = AmberSecurity,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = key.doorLocation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFB4C2D6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenDetails,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hero_key_details_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Configure key",
                            tint = Color(0xFFD1DCEB),
                        )
                    }
                }

                // Metallic chip + NFC UID row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Gold/Titanium EMV-style contact chip graphic
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF28344B),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier.size(width = 46.dp, height = 34.dp),
                    ) {
                        Canvas(modifier = Modifier.size(46.dp, 34.dp)) {
                            val lineColor = accent.copy(alpha = 0.5f)
                            drawLine(lineColor, Offset(size.width * 0.35f, 0f), Offset(size.width * 0.35f, size.height), 1.5f)
                            drawLine(lineColor, Offset(size.width * 0.65f, 0f), Offset(size.width * 0.65f, size.height), 1.5f)
                            drawLine(lineColor, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1.5f)
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "NFC UID • ${key.techTypeEnum.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF8FA1BA),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = key.nfcUid,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MaterialTheme.typography.labelSmall.fontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                        )
                    }
                }

                // Security status chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (key.active) EmeraldVault.copy(alpha = 0.16f) else RoseDenied.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = if (key.active) "ACTIVE" else "PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (key.active) EmeraldVault else RoseDenied,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    if (key.biometricRequired) {
                        Surface(
                            shape = CircleShape,
                            color = CyanNfc.copy(alpha = 0.15f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = null,
                                    tint = CyanNfc,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "BIOMETRIC LOCK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanNfc,
                                )
                            }
                        }
                    }
                }

                // Armed countdown indicator OR ready prompt
                if (isArmed) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Nfc,
                                    contentDescription = null,
                                    tint = EmeraldVault,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Hold phone near door NFC reader",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldVault,
                                )
                            }
                            Text(
                                text = "${remainingSeconds}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldVault,
                            )
                        }
                        LinearProgressIndicator(
                            progress = {
                                if (maxSeconds > 0) (remainingSeconds.toFloat() / maxSeconds.toFloat()).coerceIn(0f, 1f) else 0f
                            },
                            color = EmeraldVault,
                            trackColor = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                        )
                    }
                }

                // Primary Action Button
                if (isArmed) {
                    OutlinedButton(
                        onClick = onArmOrDisarm,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EmeraldVault.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldVault),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("disarm_key_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Disarm HCE Session", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = onArmOrDisarm,
                        enabled = key.active,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF06131A),
                            disabledContainerColor = Color(0xFF283448),
                            disabledContentColor = Color(0xFF7B8CA6),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("arm_key_button"),
                    ) {
                        Icon(
                            imageVector = if (key.biometricRequired) Icons.Rounded.Fingerprint else Icons.Rounded.Nfc,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                !key.active -> "Key Paused"
                                key.biometricRequired -> "Authenticate & Arm NFC"
                                else -> "Arm NFC Key"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactKeyTile(
    key: DigitalKey,
    isSelected: Boolean,
    isArmed: Boolean,
    onSelect: () -> Unit,
    onToggleActive: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = key.accentEnum.primaryColor()
    val border = when {
        isArmed -> EmeraldVault
        isSelected -> accent
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isSelected || isArmed) 1.5.dp else 1.dp, border),
        tonalElevation = if (isSelected) 4.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .testTag("key_tile_${key.id}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(accent.copy(alpha = 0.14f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = key.categoryEnum.icon(),
                    contentDescription = key.categoryEnum.label,
                    tint = accent,
                    modifier = Modifier.size(23.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = key.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (key.defaultKey) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Primary key",
                            tint = AmberSecurity,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (key.biometricRequired) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Biometric protected",
                            tint = CyanNfc,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                Text(
                    text = "${key.doorLocation} • ${key.nfcUid}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = key.active,
                onCheckedChange = { onToggleActive() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF02261A),
                    checkedTrackColor = EmeraldVault,
                ),
                modifier = Modifier.testTag("key_active_switch_${key.id}"),
            )

            IconButton(
                onClick = onOpenDetails,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("key_edit_button_${key.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Edit ${key.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
