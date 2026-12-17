package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.local.AccentOption

val VaultBg = Color(0xFF07050F)
val VaultSurface = Color(0xFF120C28)
val VaultSurfaceElevated = Color(0xFF1A1040)
val VaultCyan = Color(0xFF00E5FF)
val VaultPurple = Color(0xFFB14DFF)
val VaultPink = Color(0xFFFF3DA5)
val VaultYellow = Color(0xFFFFC53D)
val VaultGreen = Color(0xFF2EE59D)
val VaultTextPrimary = Color(0xFFF2F0FF)
val VaultTextSecondary = Color(0xFFA79FC9)
val VaultBorder = Color(0x14FFFFFF) // rgba(255,255,255,0.08)

@Immutable
data class GameVaultPalette(
    val background: Color = VaultBg,
    val surface: Color = VaultSurface,
    val surfaceElevated: Color = VaultSurfaceElevated,
    val accentPrimary: Color = VaultCyan,
    val accentSecondary: Color = VaultPurple,
    val pink: Color = VaultPink,
    val yellow: Color = VaultYellow,
    val green: Color = VaultGreen,
    val textPrimary: Color = VaultTextPrimary,
    val textSecondary: Color = VaultTextSecondary,
    val border: Color = VaultBorder
) {
    val brandGradient: Brush
        get() = Brush.linearGradient(listOf(accentPrimary, accentSecondary))

    val cardGlowColor: Color
        get() = accentSecondary.copy(alpha = 0.25f)
}

fun paletteForAccent(accent: AccentOption): GameVaultPalette = GameVaultPalette(
    accentPrimary = Color(accent.primaryHex),
    accentSecondary = Color(accent.secondaryHex)
)

val LocalGameVaultPalette = staticCompositionLocalOf { GameVaultPalette() }
