package com.example.creditflow.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Explicit Material 3 ColorScheme with ZERO pure-white or off-white surfaces.
 * Every surface, container, dialog, sheet, and on-dark color uses the approved warm beige,
 * navy, charcoal, green, red, and orange tokens.
 */
val CreditFlowColorScheme: ColorScheme = lightColorScheme(
    primary = CreditFlowColors.DeepNavy,
    onPrimary = CreditFlowColors.BeigeOnDark,
    primaryContainer = CreditFlowColors.DarkNavy,
    onPrimaryContainer = CreditFlowColors.BeigeOnDark,

    secondary = CreditFlowColors.SuccessGreen,
    onSecondary = CreditFlowColors.BeigeOnDark,
    secondaryContainer = CreditFlowColors.LightGreen,
    onSecondaryContainer = CreditFlowColors.DeepCharcoal,

    tertiary = CreditFlowColors.WarningOrange,
    onTertiary = CreditFlowColors.BeigeOnDark,
    tertiaryContainer = CreditFlowColors.LightOrange,
    onTertiaryContainer = CreditFlowColors.DeepCharcoal,

    background = CreditFlowColors.MainBackground,
    onBackground = CreditFlowColors.Charcoal,

    surface = CreditFlowColors.PrimarySurface,
    onSurface = CreditFlowColors.Charcoal,
    surfaceVariant = CreditFlowColors.SecondarySurface,
    onSurfaceVariant = CreditFlowColors.MutedText,

    surfaceContainerLowest = CreditFlowColors.PrimarySurface,
    surfaceContainerLow = CreditFlowColors.MainBackground,
    surfaceContainer = CreditFlowColors.PrimarySurface,
    surfaceContainerHigh = CreditFlowColors.ElevatedBeige,
    surfaceContainerHighest = CreditFlowColors.SecondarySurface,
    surfaceTint = CreditFlowColors.DeepNavy,

    outline = CreditFlowColors.BorderSand,
    outlineVariant = CreditFlowColors.SecondarySurface,

    error = CreditFlowColors.OverdueRed,
    onError = CreditFlowColors.BeigeOnDark,
    errorContainer = CreditFlowColors.LightRed,
    onErrorContainer = CreditFlowColors.DeepCharcoal,

    inverseSurface = CreditFlowColors.DarkNavy,
    inverseOnSurface = CreditFlowColors.BeigeOnDark,
    inversePrimary = CreditFlowColors.SoftBeigeOnDark,
    scrim = CreditFlowColors.DeepCharcoal
)

@Composable
fun CreditFlowTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CreditFlowColorScheme,
        typography = CreditFlowTypography,
        shapes = CreditFlowShapes,
        content = content
    )
}
