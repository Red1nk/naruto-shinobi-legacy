package com.shinobilegacy.rpg.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ShinobiDarkColors = darkColorScheme(
    primary = KonohaAmber,
    onPrimary = DarkInkText,
    primaryContainer = ScrollSlateElevated,
    onPrimaryContainer = KonohaGold,
    secondary = ChakraBlue,
    onSecondary = DarkInkText,
    tertiary = JadeStamina,
    onTertiary = DarkInkText,
    background = ShinobiInk,
    onBackground = ParchmentText,
    surface = ScrollSlate,
    onSurface = ParchmentText,
    surfaceVariant = ScrollSlateElevated,
    onSurfaceVariant = MutedAshText,
    outline = ScrollBorder,
    error = CrimsonSeal,
    onError = ParchmentText
)

@Composable
fun ShinobiLegacyTheme(
    textScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ShinobiDarkColors,
        typography = shinobiTypography(textScale),
        content = content
    )
}
