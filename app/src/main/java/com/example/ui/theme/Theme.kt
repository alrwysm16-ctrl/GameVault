package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.AccentOption
import com.example.data.local.AppLanguage

private val GameVaultShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GameVaultTheme(
    language: AppLanguage = AppLanguage.AR,
    accent: AccentOption = AccentOption.CYAN,
    content: @Composable () -> Unit
) {
    val palette = paletteForAccent(accent)
    val isArabic = language == AppLanguage.AR
    val strings = if (isArabic) ArabicStrings else EnglishStrings
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    val colorScheme = darkColorScheme(
        primary = palette.accentPrimary,
        onPrimary = Color(0xFF040308),
        primaryContainer = palette.surfaceElevated,
        onPrimaryContainer = palette.textPrimary,
        secondary = palette.accentSecondary,
        onSecondary = Color(0xFF07050F),
        secondaryContainer = palette.surface,
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.pink,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border,
        error = palette.pink,
        onError = Color.White
    )

    CompositionLocalProvider(
        LocalGameVaultPalette provides palette,
        LocalStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildGameVaultTypography(isArabic),
            shapes = GameVaultShapes,
            content = content
        )
    }
}
