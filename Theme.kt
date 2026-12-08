package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DeepIndigo,
    onPrimary = Color.White,
    primaryContainer = DeepIndigoContainer,
    onPrimaryContainer = OnDeepIndigoContainer,
    secondary = SageTeal,
    onSecondary = Color.White,
    secondaryContainer = SageTealContainer,
    onSecondaryContainer = OnSageTealContainer,
    tertiary = TerracottaCoral,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = ScholarIvory,
    onBackground = InkSlate,
    surface = ScholarCreamCard,
    onSurface = InkSlate,
    surfaceVariant = ScholarSand,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = ScholarCreamCard,
    surfaceContainerLow = Color(0xFFF8F4EC),
    surfaceContainer = ScholarSand,
    surfaceContainerHigh = ScholarSandDark,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColorScheme = darkColorScheme(
    primary = NightIndigo,
    onPrimary = NightIndigoOn,
    primaryContainer = NightIndigoContainer,
    onPrimaryContainer = DeepIndigoContainer,
    secondary = NightTeal,
    onSecondary = NightTealOn,
    secondaryContainer = NightTealContainer,
    onSecondaryContainer = SageTealContainer,
    tertiary = NightCoral,
    onTertiary = NightCoralOn,
    tertiaryContainer = NightCoralContainer,
    onTertiaryContainer = TerracottaContainer,
    background = NightStudyBg,
    onBackground = NightInk,
    surface = NightStudySurface,
    onSurface = NightInk,
    surfaceVariant = NightStudySurfaceVariant,
    onSurfaceVariant = NightMutedInk,
    surfaceContainerLowest = Color(0xFF0B111C),
    surfaceContainerLow = NightStudySurface,
    surfaceContainer = NightStudySurfaceVariant,
    surfaceContainerHigh = Color(0xFF26354E),
    outline = NightOutline,
    outlineVariant = Color(0xFF253247),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

val StudyBuddyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StudyBuddyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudyBuddyTypography,
        shapes = StudyBuddyShapes,
        content = content
    )
}
