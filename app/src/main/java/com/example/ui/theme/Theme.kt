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
    val emerald = SandooqiPaletteSpec(
        key = "emerald",
        label = "أخضر زمردي",
        headerStart = Color(0xFF0B2E26),
        headerEnd = Color(0xFF176B4D),
        darkHeaderStart = Color(0xFF064B38),
        darkHeaderEnd = Color(0xFF087A55),
        lightPrimary = Color(0xFF16805D),
        lightContainer = Color(0xFFD1FAE5),
        darkPrimary = Color(0xFF10B981),
        darkContainer = Color(0xFF123F35),
        lightSecondary = Color(0xFFB7791F),
        lightSecondaryContainer = Color(0xFFFEF3C7),
        lightOnSecondaryContainer = Color(0xFF854D0E),
        darkSecondary = Color(0xFFFFD166),
        darkSecondaryContainer = Color(0xFF594315),
        darkOnSecondaryContainer = Color(0xFFFDE68A)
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
        label = "بنفسجي ملكي",
        headerStart = Color(0xFF211831),
        headerEnd = Color(0xFF6336A8),
        darkHeaderStart = Color(0xFF171020),
        darkHeaderEnd = Color(0xFF35204F),
        lightPrimary = Color(0xFF6336A8),
        lightContainer = Color(0xFFE5D7FA),
        darkPrimary = Color(0xFFA77BE5),
        darkContainer = Color(0xFF493267),
        lightSecondary = Color(0xFF0D9488),
        lightSecondaryContainer = Color(0xFFCCFBF1),
        lightOnSecondaryContainer = Color(0xFF0F766E),
        darkSecondary = Color(0xFF5EEAD4),
        darkSecondaryContainer = Color(0xFF134E4A),
        darkOnSecondaryContainer = Color(0xFF99F6E4)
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

    val all = listOf(emerald, navy, teal, violet, charcoal)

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

val SandooqiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun SandooqiTheme(
    darkTheme: Boolean = false,
    themeStyle: String = "violet",
    content: @Composable () -> Unit
) {
    val spec = SandooqiPalettes.resolve(themeStyle)
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = spec.darkPrimary,
            onPrimary = Color.White,
            primaryContainer = spec.darkContainer,
            onPrimaryContainer = Color(0xFFF1F5F9),
            secondary = spec.darkSecondary,
            onSecondary = Color(0xFF042F2E),
            secondaryContainer = spec.darkSecondaryContainer,
            onSecondaryContainer = spec.darkOnSecondaryContainer,
            tertiary = if (themeStyle == "violet") DarkElectricBlue else spec.darkPrimary,
            onTertiary = Color.White,
            tertiaryContainer = if (themeStyle == "violet") DarkElectricBlueContainer else spec.darkContainer,
            onTertiaryContainer = if (themeStyle == "violet") Color(0xFFDBEAFE) else Color(0xFFF1E8FC),
            background = DarkBg,
            onBackground = DarkTextPrimary,
            surface = DarkSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkTextMuted,
            outline = DarkBorder,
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
            tertiary = if (themeStyle == "violet") ElectricBlue else spec.lightPrimary,
            onTertiary = Color.White,
            tertiaryContainer = if (themeStyle == "violet") ElectricBlueContainer else spec.lightContainer,
            onTertiaryContainer = if (themeStyle == "violet") Color(0xFF123B8A) else spec.headerStart,
            background = AppLightBg,
            onBackground = SlateInk,
            surface = PureWhiteCard,
            onSurface = SlateInk,
            surfaceVariant = SoftSlateSurface,
            onSurfaceVariant = MutedSlate,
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
            typography = SandooqiTypography,
            shapes = SandooqiShapes,
            content = content
        )
    }
}
