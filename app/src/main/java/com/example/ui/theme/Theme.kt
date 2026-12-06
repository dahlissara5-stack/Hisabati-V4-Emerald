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
    // Emerald is the default identity; legacy violet settings are migrated to emerald.
    val emerald = SandooqiPaletteSpec(
        key = "emerald",
        label = "زمردي وأزرق كهربائي",
        headerStart = Color(0xFF006B50),
        headerEnd = Color(0xFF064FC4),
        darkHeaderStart = Color(0xFF061C19),
        darkHeaderEnd = Color(0xFF102A50),
        lightPrimary = Color(0xFF08785A),
        lightContainer = Color(0xFFDDF8EC),
        darkPrimary = Color(0xFF49E7B5),
        darkContainer = Color(0xFF123D35),
        lightSecondary = HotBlue,
        lightSecondaryContainer = HotBlueSoft,
        lightOnSecondaryContainer = Color(0xFF0645A5),
        darkSecondary = Color(0xFF63A8FF),
        darkSecondaryContainer = Color(0xFF17345E),
        darkOnSecondaryContainer = Color(0xFFE5F0FF)
    )
    val navy = SandooqiPaletteSpec(
        key = "navy",
        label = "ياقوتي ونحاسي",
        headerStart = Color(0xFF7F1D3A),
        headerEnd = Color(0xFFC56A3D),
        darkHeaderStart = Color(0xFF2A1020),
        darkHeaderEnd = Color(0xFF713B2B),
        lightPrimary = Color(0xFF8B2348),
        lightContainer = Color(0xFFF8E7E9),
        darkPrimary = Color(0xFFFF9B70),
        darkContainer = Color(0xFF54283A),
        lightSecondary = Color(0xFFB86A3B),
        lightSecondaryContainer = Color(0xFFFCEBDD),
        lightOnSecondaryContainer = Color(0xFF7C3D20),
        darkSecondary = Color(0xFFFFC08A),
        darkSecondaryContainer = Color(0xFF633D2A),
        darkOnSecondaryContainer = Color(0xFFFFE3C7)
    )
    val teal = SandooqiPaletteSpec(
        key = "teal",
        label = "ذهبي وفحمي",
        headerStart = Color(0xFF8A5A00),
        headerEnd = Color(0xFFE0A526),
        darkHeaderStart = Color(0xFF211A0C),
        darkHeaderEnd = Color(0xFF72501A),
        lightPrimary = Color(0xFF8A5A00),
        lightContainer = Color(0xFFFFF2CC),
        darkPrimary = Color(0xFFFFC857),
        darkContainer = Color(0xFF493512),
        lightSecondary = Color(0xFF334155),
        lightSecondaryContainer = Color(0xFFE2E8F0),
        lightOnSecondaryContainer = Color(0xFF1E293B),
        darkSecondary = Color(0xFFCBD5E1),
        darkSecondaryContainer = Color(0xFF334155),
        darkOnSecondaryContainer = Color(0xFFF1F5F9)
    )
    // Retain the legacy violet palette definition for compatibility with older saved settings.
    // New and migrated installations use emerald; violet is not selectable.
    val violet = SandooqiPaletteSpec(
        key = "violet",
        label = "أرجواني وأزرق كهربائي",
        headerStart = Color(0xFF32106B),
        headerEnd = Color(0xFF6D28D9),
        darkHeaderStart = Color(0xFF1B1038),
        darkHeaderEnd = Color(0xFF432080),
        lightPrimary = Color(0xFF8B5CF6),
        lightContainer = Color(0xFFEDE9FE),
        darkPrimary = Color(0xFF8B5CF6),
        darkContainer = Color(0xFF3B2A63),
        lightSecondary = ElectricBlue,
        lightSecondaryContainer = ElectricBlueContainer,
        lightOnSecondaryContainer = Color(0xFF0645A5),
        darkSecondary = DarkElectricBlue,
        darkSecondaryContainer = DarkElectricBlueContainer,
        darkOnSecondaryContainer = Color(0xFFE5F0FF)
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

    // Legacy violet is retained internally only; it is excluded from selectable palettes.
    val all = listOf(emerald, navy, teal, charcoal)

    fun resolve(key: String): SandooqiPaletteSpec =
        all.firstOrNull { it.key == key } ?: emerald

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
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(24.dp)
    )
    "compact" -> Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(20.dp)
    )
    else -> Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )
}

@Composable
fun SandooqiTheme(
    darkTheme: Boolean = false,
    themeStyle: String = "emerald",
    fontFamily: String = "cairo",
    appearanceStyle: String = "modern",
    content: @Composable () -> Unit
) {
    val spec = SandooqiPalettes.resolve(themeStyle)
    // Palette selection must never override the user's independent light/dark preference.
    val useDark = darkTheme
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
            tertiary = if (themeStyle == "emerald") Color(0xFFB56BFF) else if (themeStyle == "violet") Color(0xFFFFB020) else spec.darkPrimary,
            onTertiary = Color.White,
            tertiaryContainer = if (themeStyle == "emerald") Color(0xFF3A235B) else if (themeStyle == "violet") Color(0xFF49320A) else spec.darkContainer,
            onTertiaryContainer = if (themeStyle == "emerald") Color(0xFFF1E5FF) else if (themeStyle == "violet") Color(0xFFFFE8B0) else Color(0xFFF1F5F9),
            background = DarkBg,
            onBackground = Color(0xFFF8FAFC),
            surface = DarkSurface,
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = DarkBorder,
            error = FintechRed,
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
            tertiary = if (themeStyle == "emerald") Color(0xFF7C3AED) else if (themeStyle == "violet") Color(0xFFF59E0B) else spec.lightPrimary,
            onTertiary = Color.White,
            tertiaryContainer = if (themeStyle == "emerald") Color(0xFFEDE9FE) else if (themeStyle == "violet") Color(0xFFFFF1CC) else spec.lightContainer,
            onTertiaryContainer = if (themeStyle == "emerald") Color(0xFF4C1D95) else if (themeStyle == "violet") Color(0xFF7A4300) else spec.headerStart,
            background = AppLightBg,
            onBackground = Color(0xFF0F172A),
            surface = PureWhiteCard,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = SoftSlateSurface,
            onSurfaceVariant = Color(0xFF475569),
            outline = SlateBorder,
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
