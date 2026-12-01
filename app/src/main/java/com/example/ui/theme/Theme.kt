package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KeyVaultDarkColorScheme = darkColorScheme(
    primary = EmeraldVault,
    onPrimary = Color(0xFF02261A),
    primaryContainer = EmeraldVaultDeep,
    onPrimaryContainer = EmeraldVault,
    secondary = CyanNfc,
    onSecondary = Color(0xFF042233),
    secondaryContainer = CyanNfcDeep,
    onSecondaryContainer = CyanNfc,
    tertiary = AmberSecurity,
    onTertiary = Color(0xFF2B1700),
    tertiaryContainer = AmberSecurityDeep,
    onTertiaryContainer = AmberSecurity,
    error = RoseDenied,
    onError = Color.White,
    errorContainer = RoseDeniedDeep,
    onErrorContainer = Color(0xFFFFB4BE),
    background = ObsidianBase,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1E293B),
)

private val KeyVaultLightColorScheme = lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = CyanLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = PlatinumBase,
    onBackground = TextPrimaryLight,
    surface = PlatinumSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = PlatinumSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = PlatinumBase,
    surfaceContainer = PlatinumSurface,
    surfaceContainerHigh = PlatinumSurfaceVariant,
    outline = PlatinumOutline,
    outlineVariant = Color(0xFFE2E8F0),
)

val KeyVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KeyVaultTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KeyVaultDarkColorScheme else KeyVaultLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = KeyVaultTypography,
        shapes = KeyVaultShapes,
        content = content,
    )
}
