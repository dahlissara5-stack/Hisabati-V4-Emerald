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
        label = "أزرق ملكي",
        headerStart = NavyHeaderStart,
        headerEnd = NavyHeaderEnd,
        darkHeaderStart = Color(0xFF0A1228),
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
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(18.dp),
        extraLarge = RoundedCornerShape(22.dp)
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
            primary = FintechBlue,
            onPrimary = Color.White,
            primaryContainer = spec.darkContainer,
            onPrimaryContainer = Color(0xFFF1F5F9),
            secondary = FintechBlue,
            onSecondary = Color(0xFF042F2E),
            secondaryContainer = spec.darkSecondaryContainer,
            onSecondaryContainer = spec.darkOnSecondaryContainer,
            tertiary = if (themeStyle == "violet" || themeStyle == "emerald") Color(0xFFFFB020) else spec.darkPrimary,
            onTertiary = Color.White,
            tertiaryContainer = if (themeStyle == "violet" || themeStyle == "emerald") Color(0xFF49320A) else spec.darkContainer,
            onTertiaryContainer = if (themeStyle == "violet" || themeStyle == "emerald") Color(0xFFFFE8B0) else Color(0xFFF1F5F9),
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
            tertiary = if (themeStyle == "violet" || themeStyle == "emerald") Color(0xFFF59E0B) else spec.lightPrimary,
            onTertiary = Color.White,
            tertiaryContainer = if (themeStyle == "violet" || themeStyle == "emerald") Color(0xFFFFF1CC) else spec.lightContainer,
            onTertiaryContainer = if (themeStyle == "violet" || themeStyle == "emerald") Color(0xFF7A4300) else spec.headerStart,
            background = when (themeStyle) {
                "mono-white" -> Color.White
                "mono-black" -> Color.Black
                else -> Color(0xFFF5F2FB)
            },
            onBackground = if (themeStyle == "mono-black") Color.White else Color(0xFF0F172A),
            surface = when (themeStyle) {
                "mono-white" -> Color.White
                "mono-black" -> Color(0xFF0B0B0B)
                else -> PureWhiteCard
            },
            onSurface = if (themeStyle == "mono-black") Color.White else Color(0xFF0F172A),
            surfaceVariant = when (themeStyle) {
                "mono-white" -> Color(0xFFF2F2F2)
                "mono-black" -> Color(0xFF1A1A1A)
                else -> SoftSlateSurface
            },
            onSurfaceVariant = when (themeStyle) {
                "mono-white" -> Color(0xFF475569)
                "mono-black" -> Color(0xFFE5E7EB)
                else -> Color(0xFF64748B)
            },
            outline = when (themeStyle) {
                "mono-white" -> Color(0xFF777777)
                "mono-black" -> Color(0xFF666666)
                else -> SlateBorder
            },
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
