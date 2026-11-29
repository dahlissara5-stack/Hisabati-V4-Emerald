package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

data class SandooqiPaletteSpec(
    val key: String,
    val label: String,
    val headerStart: Color,
    val headerEnd: Color,
    val darkHeaderStart: Color,
    val darkHeaderEnd: Color,
    val lightPrimary: Color,
    val lightContainer: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val lightSecondary: Color,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    val darkSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color
)

object SandooqiPalettes {
    // Legacy emerald preference is intentionally mapped to the new Royal Violet identity.
    val violet = SandooqiPaletteSpec(
        key = "emerald",
        label = "زمردي تركوازي",
        headerStart = Color(0xFF063B32),
        headerEnd = Color(0xFF0B8061),
        darkHeaderStart = Color(0xFF062820),
        darkHeaderEnd = Color(0xFF075C4B),
        lightPrimary = Color(0xFF087A5B),
        lightContainer = Color(0xFFD9F3E8),
        darkPrimary = Color(0xFF35D6A2),
        darkContainer = Color(0xFF145B48),
        lightSecondary = Color(0xFF06A6B8),
        lightSecondaryContainer = Color(0xFFD9F5F6),
        lightOnSecondaryContainer = Color(0xFF075E68),
        darkSecondary = Color(0xFF38D6DF),
        darkSecondaryContainer = Color(0xFF124E52),
        darkOnSecondaryContainer = Color(0xFFCBF8F7)
    )
    val navy = SandooqiPaletteSpec(
        key = "navy",
        label = "أزرق ملكي",
        headerStart = NavyHeaderStart,
        headerEnd = NavyHeaderEnd,
        darkHeaderStart = Color(0xFF091126),
        darkHeaderEnd = Color(0xFF1E3A8A),
        lightPrimary = NavyPrimary,
        lightContainer = NavyContainer,
        darkPrimary = NavyBright,
        darkContainer = Color(0xFF1E3A8A),
        lightSecondary = TealPrimary,
        lightSecondaryContainer = Color(0xFFCCFBF1),
        lightOnSecondaryContainer = Color(0xFF0F766E),
        darkSecondary = Color(0xFF2DD4BF),
        darkSecondaryContainer = Color(0xFF134E4A),
        darkOnSecondaryContainer = Color(0xFF99F6E4)
    )
    val teal = SandooqiPaletteSpec(
        key = "teal",
        label = "بترولي زمردي",
        headerStart = TealHeaderStart,
        headerEnd = TealHeaderEnd,
        darkHeaderStart = Color(0xFF061E26),
        darkHeaderEnd = Color(0xFF0F766E),
        lightPrimary = TealPrimary,
        lightContainer = TealContainer,
        darkPrimary = TealBright,
        darkContainer = Color(0xFF115E59),
        lightSecondary = NavyPrimary,
        lightSecondaryContainer = NavyContainer,
        lightOnSecondaryContainer = NavyHeaderEnd,
        darkSecondary = Color(0xFF38BDF8),
        darkSecondaryContainer = Color(0xFF0C4A6E),
        darkOnSecondaryContainer = Color(0xFFBAE6FD)
    )
    // Professional Emerald palette (keeps the existing "violet" preference key for upgrades).
    // Royal Violet identity for Hisabati V4 Emerald.
    val violet = SandooqiPaletteSpec(
        key = "violet",
        label = "زمردي تركوازي",
        headerStart = Color(0xFF063B32),
        headerEnd = Color(0xFF0B8061),
        darkHeaderStart = Color(0xFF062820),
        darkHeaderEnd = Color(0xFF075C4B),
        lightPrimary = Color(0xFF087A5B),
        lightContainer = Color(0xFFD9F3E8),
        darkPrimary = Color(0xFF35D6A2),
        darkContainer = Color(0xFF145B48),
        lightSecondary = Color(0xFF06A6B8),
        lightSecondaryContainer = Color(0xFFD9F5F6),
        lightOnSecondaryContainer = Color(0xFF075E68),
        darkSecondary = Color(0xFF38D6DF),
        darkSecondaryContainer = Color(0xFF124E52),
        darkOnSecondaryContainer = Color(0xFFCBF8F7)
    )
    val charcoal = SandooqiPaletteSpec(
        key = "charcoal",
        label = "جرافيت وسماوي",
        headerStart = CharcoalHeaderStart,
        headerEnd = CharcoalHeaderEnd,
        darkHeaderStart = Color(0xFF0D1321),
        darkHeaderEnd = Color(0xFF1E293B),
        lightPrimary = CharcoalPrimary,
        lightContainer = CharcoalContainer,
        darkPrimary = CharcoalBright,
        darkContainer = Color(0xFF1E3A5F),
        lightSecondary = TealPrimary,
        lightSecondaryContainer = TealContainer,
        lightOnSecondaryContainer = Color(0xFF115E59),
        darkSecondary = Color(0xFF38BDF8),
        darkSecondaryContainer = Color(0xFF172554),
        darkOnSecondaryContainer = Color(0xFFDBEAFE)
    )

    val all = listOf(navy, teal, violet, charcoal, emerald)

    fun resolve(key: String): SandooqiPaletteSpec =
        all.firstOrNull { it.key == key } ?: violet
        .let { if (key == "emerald") emerald else it }

    fun headerBrush(key: String, darkTheme: Boolean): Brush {
        val spec = resolve(key)
        return if (darkTheme) {
            Brush.horizontalGradient(listOf(spec.darkHeaderStart, spec.darkHeaderEnd))
        } else {
            Brush.horizontalGradient(listOf(spec.headerStart, spec.headerEnd))
        }
    }

    fun heroBrush(key: String, darkTheme: Boolean): Brush {
        val spec = resolve(key)
        return if (darkTheme) {
            Brush.linearGradient(listOf(spec.darkHeaderStart, spec.darkHeaderEnd))
        } else {
            Brush.linearGradient(listOf(spec.headerStart, spec.headerEnd))
        }
    }
}

fun resolveSandooqiShapes(appearanceStyle: String): Shapes = when (appearanceStyle) {
    "soft" -> Shapes(
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(30.dp)
    )
    "compact" -> Shapes(
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(18.dp)
    )
    else -> Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(17.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(30.dp)
    )
}

@Composable
fun SandooqiTheme(
    darkTheme: Boolean = false,
    themeStyle: String = "violet",
    fontFamily: String = "ibm_plex",
    appearanceStyle: String = "modern",
    content: @Composable () -> Unit
) {
    val spec = SandooqiPalettes.resolve(themeStyle)
    val useDark = when (themeStyle) {
        "mono-black" -> true
        "mono-white" -> false
        else -> darkTheme
    }
    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = spec.darkPrimary,
            onPrimary = Color.White,
            primaryContainer = spec.darkContainer,
            onPrimaryContainer = Color(0xFFF1F5F9),
            secondary = spec.darkSecondary,
            onSecondary = Color(0xFF042F2E),
            secondaryContainer = spec.darkSecondaryContainer,
            onSecondaryContainer = spec.darkOnSecondaryContainer,
            tertiary = if (themeStyle == "violet") Color(0xFF38D6DF) else spec.darkPrimary,
            onTertiary = Color.White,
            tertiaryContainer = if (themeStyle == "violet") Color(0xFF124E52) else spec.darkContainer,
            onTertiaryContainer = if (themeStyle == "violet") Color(0xFFCBF8F7) else Color(0xFFF1E8FC),
            background = if (themeStyle == "mono-black") Color.Black else DarkBg,
            onBackground = Color.White,
            surface = if (themeStyle == "mono-black") Color(0xFF101010) else DarkSurface,
            onSurface = Color.White,
            surfaceVariant = if (themeStyle == "mono-black") Color(0xFF202020) else DarkSurfaceVariant,
            onSurfaceVariant = if (themeStyle == "mono-black") Color(0xFFE0E0E0) else DarkTextMuted,
            outline = if (themeStyle == "mono-black") Color(0xFF666666) else DarkBorder,
            error = ExpenseRed,
            onError = Color.White,
            errorContainer = Color(0xFF3F1221),
            onErrorContainer = Color(0xFFFECDD3)
        )
    } else {
        lightColorScheme(
            primary = spec.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = spec.lightContainer,
            onPrimaryContainer = spec.headerStart,
            secondary = spec.lightSecondary,
            onSecondary = Color.White,
            secondaryContainer = spec.lightSecondaryContainer,
            onSecondaryContainer = spec.lightOnSecondaryContainer,
            tertiary = if (themeStyle == "violet") Color(0xFF06A6B8) else spec.lightPrimary,
            onTertiary = Color.White,
            tertiaryContainer = if (themeStyle == "violet") Color(0xFFD9F5F6) else spec.lightContainer,
            onTertiaryContainer = if (themeStyle == "violet") Color(0xFF075E68) else spec.headerStart,
            background = if (themeStyle == "mono-white") Color.White else AppLightBg,
            onBackground = Color.Black,
            surface = if (themeStyle == "mono-white") Color.White else PureWhiteCard,
            onSurface = Color.Black,
            surfaceVariant = if (themeStyle == "mono-white") Color(0xFFF2F2F2) else SoftSlateSurface,
            onSurfaceVariant = if (themeStyle == "mono-white") Color(0xFF222222) else MutedSlate,
            outline = if (themeStyle == "mono-white") Color(0xFF777777) else SlateBorder,
            error = ExpenseRed,
            onError = Color.White,
            errorContainer = RedSoft,
            onErrorContainer = ExpenseRed
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = sandooqiTypography(fontFamily),
            shapes = resolveSandooqiShapes(appearanceStyle),
            content = content
        )
    }
}
