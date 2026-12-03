package com.example.creditflow.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * CreditFlow strict no-white financial ledger palette.
 * Uses only approved shades of beige, blue/navy, charcoal/black, green, red, and orange.
 * Pure white (#FFFFFF) and off-white surfaces are strictly prohibited.
 */
object CreditFlowColors {
    // Beige / Warm Ledger Surfaces
    val MainBackground = Color(0xFFE8DDC8)
    val PrimarySurface = Color(0xFFF0E4CF)
    val SecondarySurface = Color(0xFFD8C8AD)
    val ElevatedBeige = Color(0xFFE3D5BC)
    val PressedSand = Color(0xFFCEBC9D)

    // Blue & Navy
    val DeepNavy = Color(0xFF244A73)
    val DarkNavy = Color(0xFF172B43)
    val SoftNavyTint = Color(0xFFC8D2DC)
    val MutedBlueBorder = Color(0xFF3A5F88)

    // Charcoal & Black
    val Charcoal = Color(0xFF242321)
    val DeepCharcoal = Color(0xFF171716)
    val MutedText = Color(0xFF6D655A)
    val BorderSand = Color(0xFFB6A58D)

    // Text on Dark Surfaces (Warm Beige — never white)
    val BeigeOnDark = Color(0xFFF0E4CF)
    val SoftBeigeOnDark = Color(0xFFD8C8AD)

    // Semantic Financial Accents
    val SuccessGreen = Color(0xFF2F7868)
    val DarkGreen = Color(0xFF1E5448)
    val LightGreen = Color(0xFFB9D0B5)

    val OverdueRed = Color(0xFFB8433E)
    val DarkRed = Color(0xFF8C2B27)
    val LightRed = Color(0xFFE7B7A9)

    val WarningOrange = Color(0xFFD97732)
    val DarkOrange = Color(0xFF9F511B)
    val LightOrange = Color(0xFFEBC69B)
}
