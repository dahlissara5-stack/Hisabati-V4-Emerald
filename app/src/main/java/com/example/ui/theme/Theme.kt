package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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

/**
 * Active visual identity shared by reusable components. Palette colors and component
 * geometry are deliberately separate so each selectable theme can own a distinct layout feel.
 */
val LocalSandooqiThemeKey = staticCompositionLocalOf { "emerald" }

data class SandooqiDesignProfile(
    val cardShape: RoundedCornerShape,
    val navShape: RoundedCornerShape,
    val navItemShape: RoundedCornerShape,
    val navIconShape: RoundedCornerShape,
    val navHeight: androidx.compose.ui.unit.Dp,
    val cardElevation: androidx.compose.ui.unit.Dp,
    val navElevation: androidx.compose.ui.unit.Dp,
    val borderWidth: androidx.compose.ui.unit.Dp
)

object SandooqiDesignProfiles {
    private val royalGold = SandooqiDesignProfile(
        RoundedCornerShape(26.dp), RoundedCornerShape(30.dp),
        RoundedCornerShape(19.dp), RoundedCornerShape(11.dp),
        76.dp, 11.dp, 16.dp, 0.8.dp
    )
    private val sapphire = SandooqiDesignProfile(
        RoundedCornerShape(topStart = 28.dp, topEnd = 10.dp, bottomEnd = 28.dp, bottomStart = 10.dp),
        RoundedCornerShape(topStart = 26.dp, topEnd = 10.dp, bottomEnd = 26.dp, bottomStart = 10.dp),
        RoundedCornerShape(14.dp), RoundedCornerShape(8.dp),
        72.dp, 8.dp, 12.dp, 1.dp
    )
    private val silver = SandooqiDesignProfile(
        RoundedCornerShape(14.dp), RoundedCornerShape(12.dp),
        RoundedCornerShape(10.dp), RoundedCornerShape(6.dp),
        68.dp, 4.dp, 8.dp, 1.dp
    )
    private val plum = SandooqiDesignProfile(
        RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomEnd = 12.dp, bottomStart = 30.dp),
        RoundedCornerShape(28.dp), RoundedCornerShape(22.dp), RoundedCornerShape(15.dp),
        80.dp, 13.dp, 18.dp, 0.7.dp
    )
    private val charcoal = SandooqiDesignProfile(
        RoundedCornerShape(9.dp), RoundedCornerShape(10.dp),
        RoundedCornerShape(8.dp), RoundedCornerShape(5.dp),
        64.dp, 2.dp, 5.dp, 1.dp
    )
    private val teal = SandooqiDesignProfile(
        RoundedCornerShape(20.dp), RoundedCornerShape(22.dp),
        RoundedCornerShape(16.dp), RoundedCornerShape(10.dp),
        72.dp, 7.dp, 11.dp, 1.dp
    )
    private val turquoiseCoral = SandooqiDesignProfile(
        RoundedCornerShape(topStart = 28.dp, topEnd = 8.dp, bottomEnd = 28.dp, bottomStart = 8.dp),
        RoundedCornerShape(topStart = 25.dp, topEnd = 8.dp, bottomEnd = 25.dp, bottomStart = 8.dp),
        RoundedCornerShape(topStart = 17.dp, topEnd = 7.dp, bottomEnd = 17.dp, bottomStart = 7.dp),
        RoundedCornerShape(9.dp),
        74.dp, 9.dp, 13.dp, 1.dp
    )

    fun resolve(key: String): SandooqiDesignProfile = when (key) {
        "royal_gold", "emerald" -> royalGold
        "sapphire_cyan" -> sapphire
        "royal_silver" -> silver
        "plum_pink" -> plum
        "charcoal" -> charcoal
        "teal" -> teal
        "turquoise_coral" -> turquoiseCoral
        // Keep legacy palettes on the neutral geometry so their historical visual identity
        // is not silently reshaped by a newly introduced theme profile.
        "navy", "violet", "burgundy_gold", "legacy_gold_charcoal" -> royalGold
        else -> royalGold
    }
}

object SandooqiPalettes {
    // Emerald is the default identity; legacy violet settings are migrated to emerald.
    val emerald = SandooqiPaletteSpec(
        key = "emerald",
        label = "زمردي ملكي وذهبي",
        headerStart = Color(0xFF8A682B),
        headerEnd = Color(0xFFE4C477),
        darkHeaderStart = Color(0xFF090909),
        darkHeaderEnd = Color(0xFF342817),
        lightPrimary = Color(0xFF9A742E),
        lightContainer = Color(0xFFFFF3D3),
        darkPrimary = Color(0xFFF2CC78),
        darkContainer = Color(0xFF3A2D19),
        lightSecondary = Color(0xFFB58B43),
        lightSecondaryContainer = Color(0xFFFFF0CB),
        lightOnSecondaryContainer = Color(0xFF634A20),
        darkSecondary = Color(0xFFE5C477),
        darkSecondaryContainer = Color(0xFF40331E),
        darkOnSecondaryContainer = Color(0xFFFFF1C9)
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
    // New teal identity. The previous gold/charcoal palette is retained below as legacy.
    val teal = SandooqiPaletteSpec(
        key = "teal",
        label = "أخضر بحري ونعناعي",
        headerStart = Color(0xFF075E54),
        headerEnd = Color(0xFF14B8A6),
        darkHeaderStart = Color(0xFF062D2A),
        darkHeaderEnd = Color(0xFF0B5B52),
        lightPrimary = Color(0xFF0F766E),
        lightContainer = Color(0xFFCCFBF1),
        darkPrimary = Color(0xFF5EEAD4),
        darkContainer = Color(0xFF134E4A),
        lightSecondary = Color(0xFF0D9488),
        lightSecondaryContainer = Color(0xFFD1FAE5),
        lightOnSecondaryContainer = Color(0xFF115E59),
        darkSecondary = Color(0xFF99F6E4),
        darkSecondaryContainer = Color(0xFF115E59),
        darkOnSecondaryContainer = Color(0xFFCCFBF1)
    )
    val legacyGoldCharcoal = SandooqiPaletteSpec(
        key = "legacy_gold_charcoal",
        label = "ذهبي وفحمي (قديم)",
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
    // Additional palettes; only the seven identities in all are selectable by default.
    val royalSilver = SandooqiPaletteSpec(
        key = "royal_silver",
        label = "أزرق ملكي وفضي",
        headerStart = Color(0xFF173B83),
        headerEnd = Color(0xFF64748B),
        darkHeaderStart = Color(0xFF0B1735),
        darkHeaderEnd = Color(0xFF26364F),
        lightPrimary = Color(0xFF2453A6),
        lightContainer = Color(0xFFE5EDFA),
        darkPrimary = Color(0xFF8FB7FF),
        darkContainer = Color(0xFF1D355E),
        lightSecondary = Color(0xFF64748B),
        lightSecondaryContainer = Color(0xFFE8EDF3),
        lightOnSecondaryContainer = Color(0xFF334155),
        darkSecondary = Color(0xFFCBD5E1),
        darkSecondaryContainer = Color(0xFF34445A),
        darkOnSecondaryContainer = Color(0xFFF1F5F9)
    )
    val turquoiseCoral = SandooqiPaletteSpec(
        key = "turquoise_coral",
        label = "تركواز ومرجاني",
        headerStart = Color(0xFF007F86),
        headerEnd = Color(0xFFE56F61),
        darkHeaderStart = Color(0xFF082E35),
        darkHeaderEnd = Color(0xFF60302F),
        lightPrimary = Color(0xFF008C91),
        lightContainer = Color(0xFFD9F4F1),
        darkPrimary = Color(0xFF62DED2),
        darkContainer = Color(0xFF124743),
        lightSecondary = Color(0xFFE47768),
        lightSecondaryContainer = Color(0xFFFFE8E2),
        lightOnSecondaryContainer = Color(0xFF9A382F),
        darkSecondary = Color(0xFFFFA08F),
        darkSecondaryContainer = Color(0xFF63352F),
        darkOnSecondaryContainer = Color(0xFFFFE7E1)
    )
    val burgundyGold = SandooqiPaletteSpec(
        key = "burgundy_gold",
        label = "عنابي وذهبي",
        headerStart = Color(0xFF70243D),
        headerEnd = Color(0xFFB8862F),
        darkHeaderStart = Color(0xFF2D1220),
        darkHeaderEnd = Color(0xFF594018),
        lightPrimary = Color(0xFF842B49),
        lightContainer = Color(0xFFF5E4E9),
        darkPrimary = Color(0xFFFFA0B8),
        darkContainer = Color(0xFF51263A),
        lightSecondary = Color(0xFFB27A20),
        lightSecondaryContainer = Color(0xFFFFF1CF),
        lightOnSecondaryContainer = Color(0xFF79500D),
        darkSecondary = Color(0xFFFFD27A),
        darkSecondaryContainer = Color(0xFF5A431B),
        darkOnSecondaryContainer = Color(0xFFFFF0C7)
    )

    // New vivid palettes available from Settings; existing saved palette keys remain compatible.
    val sapphireCyan = SandooqiPaletteSpec(
        key = "sapphire_cyan",
        label = "ياقوتي وسماوي",
        headerStart = Color(0xFF123B7A),
        headerEnd = Color(0xFF06B6D4),
        darkHeaderStart = Color(0xFF071B38),
        darkHeaderEnd = Color(0xFF064E5A),
        lightPrimary = Color(0xFF155EAA),
        lightContainer = Color(0xFFE0F2FE),
        darkPrimary = Color(0xFF7DD3FC),
        darkContainer = Color(0xFF123B59),
        lightSecondary = Color(0xFF0891B2),
        lightSecondaryContainer = Color(0xFFCFFAFE),
        lightOnSecondaryContainer = Color(0xFF164E63),
        darkSecondary = Color(0xFF67E8F9),
        darkSecondaryContainer = Color(0xFF164E63),
        darkOnSecondaryContainer = Color(0xFFE0F7FA)
    )
    val plumPink = SandooqiPaletteSpec(
        key = "plum_pink",
        label = "بنفسجي ووردي",
        headerStart = Color(0xFF581C87),
        headerEnd = Color(0xFFDB2777),
        darkHeaderStart = Color(0xFF27103D),
        darkHeaderEnd = Color(0xFF5B173D),
        lightPrimary = Color(0xFF86198F),
        lightContainer = Color(0xFFF5D0FE),
        darkPrimary = Color(0xFFE879F9),
        darkContainer = Color(0xFF4A1D55),
        lightSecondary = Color(0xFFDB2777),
        lightSecondaryContainer = Color(0xFFFCE7F3),
        lightOnSecondaryContainer = Color(0xFF9D174D),
        darkSecondary = Color(0xFFF9A8D4),
        darkSecondaryContainer = Color(0xFF5B2146),
        darkOnSecondaryContainer = Color(0xFFFFE4F1)
    )
    val sunsetOrange = SandooqiPaletteSpec(
        key = "sunset_orange",
        label = "مرجاني وبرتقالي",
        headerStart = Color(0xFF9A3412),
        headerEnd = Color(0xFFF97316),
        darkHeaderStart = Color(0xFF35160D),
        darkHeaderEnd = Color(0xFF6B2A12),
        lightPrimary = Color(0xFFC2410C),
        lightContainer = Color(0xFFFFEDD5),
        darkPrimary = Color(0xFFFFB078),
        darkContainer = Color(0xFF552713),
        lightSecondary = Color(0xFFEA580C),
        lightSecondaryContainer = Color(0xFFFFE7D1),
        lightOnSecondaryContainer = Color(0xFF9A3412),
        darkSecondary = Color(0xFFFFC08A),
        darkSecondaryContainer = Color(0xFF63351B),
        darkOnSecondaryContainer = Color(0xFFFFEAD5)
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

    // Seven complete selectable identities. The old palette definitions below remain
    // available through resolve() so installations with saved legacy keys keep their colors.
    val royalGold = emerald.copy(key = "royal_gold")
    val all = listOf(royalGold, sapphireCyan, royalSilver, plumPink, charcoal, teal, turquoiseCoral)

    fun resolve(key: String): SandooqiPaletteSpec = when (key) {
        "royal_gold" -> royalGold
        "sapphire_cyan" -> sapphireCyan
        "royal_silver" -> royalSilver
        "plum_pink" -> plumPink
        "charcoal" -> charcoal
        "teal" -> teal
        "legacy_gold_charcoal" -> legacyGoldCharcoal
        "turquoise_coral" -> turquoiseCoral
        // Compatibility with keys saved by earlier releases.
        "emerald" -> emerald
        "navy" -> navy
        "burgundy_gold" -> burgundyGold
        "sunset_orange" -> sunsetOrange
        "violet" -> violet
        else -> royalGold
    }

    /** Shows the seven current choices plus a currently selected legacy palette, if any. */
    fun forSettings(selectedKey: String): List<SandooqiPaletteSpec> {
        val legacy = when (selectedKey) {
            "emerald" -> emerald
            "navy" -> navy
            "burgundy_gold" -> burgundyGold
            "sunset_orange" -> sunsetOrange
            "violet" -> violet
            "legacy_gold_charcoal" -> legacyGoldCharcoal
            else -> null
        }
        return if (legacy == null) all else all + legacy
    }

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
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(32.dp)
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
        val darkTertiary = if (themeStyle in setOf("emerald", "royal_gold", "legacy_gold_charcoal")) Color(0xFFFBBF24) else if (themeStyle == "violet") Color(0xFFFFB020) else spec.darkPrimary
        darkColorScheme(
            primary = spec.darkPrimary,
            onPrimary = if (spec.darkPrimary.luminance() > 0.42f) Color(0xFF051E17) else Color.White,
            primaryContainer = spec.darkContainer,
            onPrimaryContainer = Color(0xFFF1F5F9),
            secondary = spec.darkSecondary,
            onSecondary = if (spec.darkSecondary.luminance() > 0.42f) Color(0xFF061A2E) else Color.White,
            secondaryContainer = spec.darkSecondaryContainer,
            onSecondaryContainer = spec.darkOnSecondaryContainer,
            tertiary = darkTertiary,
            onTertiary = if (darkTertiary.luminance() > 0.42f) Color(0xFF1D1504) else Color.White,
            tertiaryContainer = if (themeStyle in setOf("emerald", "royal_gold", "legacy_gold_charcoal")) Color(0xFF423009) else if (themeStyle == "violet") Color(0xFF49320A) else spec.darkContainer,
            onTertiaryContainer = if (themeStyle in setOf("emerald", "royal_gold", "legacy_gold_charcoal")) Color(0xFFFEF3C7) else if (themeStyle == "violet") Color(0xFFFFE8B0) else Color(0xFFF1F5F9),
            background = if (themeStyle in setOf("emerald", "royal_gold")) Color(0xFF080808) else DarkBg,
            onBackground = Color(0xFFF8FAFC),
            surface = if (themeStyle in setOf("emerald", "royal_gold")) Color(0xFF151515) else DarkSurface,
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = if (themeStyle in setOf("emerald", "royal_gold")) Color(0xFF24211B) else DarkSurfaceVariant,
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = if (themeStyle in setOf("emerald", "royal_gold")) Color(0xFF5A4B30) else DarkBorder,
            outlineVariant = Color(0xFF1D2C33),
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
            tertiary = if (themeStyle in setOf("emerald", "royal_gold", "legacy_gold_charcoal")) Color(0xFFB45309) else if (themeStyle == "violet") Color(0xFFF59E0B) else spec.lightPrimary,
            onTertiary = Color.White,
            tertiaryContainer = if (themeStyle in setOf("emerald", "royal_gold", "legacy_gold_charcoal")) Color(0xFFFEF3C7) else if (themeStyle == "violet") Color(0xFFFFF1CC) else spec.lightContainer,
            onTertiaryContainer = if (themeStyle in setOf("emerald", "royal_gold", "legacy_gold_charcoal")) Color(0xFF78350F) else if (themeStyle == "violet") Color(0xFF7A4300) else spec.headerStart,
            background = AppLightBg,
            onBackground = Color(0xFF0F172A),
            surface = PureWhiteCard,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = SoftSlateSurface,
            onSurfaceVariant = Color(0xFF475569),
            outline = SlateBorder,
            outlineVariant = Color(0xFFCEDAD3),
            error = ExpenseRed,
            onError = Color.White,
            errorContainer = RedSoft,
            onErrorContainer = ExpenseRed
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalSandooqiThemeKey provides themeStyle
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = sandooqiTypography(fontFamily),
            shapes = resolveSandooqiShapes(appearanceStyle),
            content = content
        )
    }
}
