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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val LocalSandooqiThemeKey = androidx.compose.runtime.staticCompositionLocalOf { "royal_gold" }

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
    // Single Royal Obsidian identity: deep black surfaces with polished gold accents.
    // Legacy keys remain accepted by resolve() so saved settings and backups stay compatible.
    val royalGold = SandooqiPaletteSpec(
        key = "royal_gold",
        label = "أسود ملكي وذهبي",
        headerStart = Color(0xFF17130A),
        headerEnd = Color(0xFF3A2A0C),
        darkHeaderStart = Color(0xFF090909),
        darkHeaderEnd = Color(0xFF241A08),
        lightPrimary = Color(0xFF9A6B12),
        lightContainer = Color(0xFFFFF0C2),
        darkPrimary = Color(0xFFFFC94A),
        darkContainer = Color(0xFF38290D),
        lightSecondary = Color(0xFFB88724),
        lightSecondaryContainer = Color(0xFFFFF4D6),
        lightOnSecondaryContainer = Color(0xFF5E430D),
        darkSecondary = Color(0xFFFFDF86),
        darkSecondaryContainer = Color(0xFF493611),
        darkOnSecondaryContainer = Color(0xFFFFF1C7)
    )
    // Emerald is the default identity; legacy violet settings are migrated to emerald.
    val emerald = SandooqiPaletteSpec(
        key = "emerald",
        label = "زمردي ملكي وذهبي",
        headerStart = Color(0xFF034C3C),
        headerEnd = Color(0xFF087F5B),
        darkHeaderStart = Color(0xFF05241D),
        darkHeaderEnd = Color(0xFF0D4A3E),
        lightPrimary = Color(0xFF046C4E),
        lightContainer = Color(0xFFD6F3E7),
        darkPrimary = Color(0xFF34D399),
        darkContainer = Color(0xFF0F3D31),
        lightSecondary = Color(0xFF1D4ED8),
        lightSecondaryContainer = Color(0xFFE0EBFF),
        lightOnSecondaryContainer = Color(0xFF1E3A8A),
        darkSecondary = Color(0xFF60A5FA),
        darkSecondaryContainer = Color(0xFF172B4D),
        darkOnSecondaryContainer = Color(0xFFDBEAFE)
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
    // Additional selectable palettes. Existing palettes and their values remain unchanged.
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
        label = "بنفسجي وموجات سماوية",
        headerStart = Color(0xFF4C1D95),
        headerEnd = Color(0xFF0891B2),
        darkHeaderStart = Color(0xFF1E103A),
        darkHeaderEnd = Color(0xFF083344),
        lightPrimary = Color(0xFF6D28D9),
        lightContainer = Color(0xFFEDE9FE),
        darkPrimary = Color(0xFFA78BFA),
        darkContainer = Color(0xFF35205A),
        lightSecondary = Color(0xFF0891B2),
        lightSecondaryContainer = Color(0xFFCFFAFE),
        lightOnSecondaryContainer = Color(0xFF164E63),
        darkSecondary = Color(0xFF67E8F9),
        darkSecondaryContainer = Color(0xFF164E63),
        darkOnSecondaryContainer = Color(0xFFE0F7FA)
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
        label = "أزرق زجاجي وسماوي",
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
        label = "نيون بنفسجي وسماوي",
        headerStart = Color(0xFF581C87),
        headerEnd = Color(0xFF06B6D4),
        darkHeaderStart = Color(0xFF27103D),
        darkHeaderEnd = Color(0xFF164E63),
        lightPrimary = Color(0xFF7E22CE),
        lightContainer = Color(0xFFF3E8FF),
        darkPrimary = Color(0xFFC084FC),
        darkContainer = Color(0xFF3B1D5A),
        lightSecondary = Color(0xFF0891B2),
        lightSecondaryContainer = Color(0xFFCFFAFE),
        lightOnSecondaryContainer = Color(0xFF164E63),
        darkSecondary = Color(0xFF67E8F9),
        darkSecondaryContainer = Color(0xFF164E63),
        darkOnSecondaryContainer = Color(0xFFE0F7FA)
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
        label = "جرافيت وأزرق داكن",
        headerStart = Color(0xFF263445),
        headerEnd = Color(0xFF1D4ED8),
        darkHeaderStart = Color(0xFF0B1220),
        darkHeaderEnd = Color(0xFF142A4A),
        lightPrimary = Color(0xFF1D4ED8),
        lightContainer = Color(0xFFE8EFFA),
        darkPrimary = Color(0xFF60A5FA),
        darkContainer = Color(0xFF172B4D),
        lightSecondary = Color(0xFF475569),
        lightSecondaryContainer = Color(0xFFE2E8F0),
        lightOnSecondaryContainer = Color(0xFF1E293B),
        darkSecondary = Color(0xFF94A3B8),
        darkSecondaryContainer = Color(0xFF29384D),
        darkOnSecondaryContainer = Color(0xFFE2E8F0)
    )

    // Seven independent app-wide themes, matching the seven navigation concepts.
    // Old saved keys remain readable and fall back safely to Royal Gold.
    val all = listOf(royalGold, sapphireCyan, royalSilver, plumPink, charcoal, teal, turquoiseCoral)

    fun resolve(key: String): SandooqiPaletteSpec = all.firstOrNull { it.key == key }
        ?: when (key) {
            "emerald" -> royalGold
            "navy" -> plumPink
            "violet" -> plumPink
            "burgundy_gold" -> teal
            else -> royalGold
        }

    fun background(key: String, dark: Boolean): Color = when (resolve(key).key) {
        "sapphire_cyan" -> if (dark) Color(0xFF071321) else Color(0xFFF0F8FF)
        "royal_silver" -> if (dark) Color(0xFF101827) else Color(0xFFF5F7FB)
        "plum_pink" -> if (dark) Color(0xFF100817) else Color(0xFFFFF5FC)
        "charcoal" -> if (dark) Color(0xFF080F1D) else Color(0xFFF1F5FA)
        "teal" -> if (dark) Color(0xFF171307) else Color(0xFFFFFAED)
        "turquoise_coral" -> if (dark) Color(0xFF100B20) else Color(0xFFF8F5FF)
        else -> if (dark) DarkBg else AppLightBg
    }

    fun surface(key: String, dark: Boolean): Color = when (resolve(key).key) {
        "sapphire_cyan" -> if (dark) Color(0xFF10243A) else Color.White
        "royal_silver" -> if (dark) Color(0xFF1B2638) else Color.White
        "plum_pink" -> if (dark) Color(0xFF24132D) else Color.White
        "charcoal" -> if (dark) Color(0xFF17243A) else Color.White
        "teal" -> if (dark) Color(0xFF29200D) else Color(0xFFFFFDF6)
        "turquoise_coral" -> if (dark) Color(0xFF211638) else Color.White
        else -> if (dark) DarkSurface else PureWhiteCard
    }

    fun surfaceVariant(key: String, dark: Boolean): Color = when (resolve(key).key) {
        "sapphire_cyan" -> if (dark) Color(0xFF18344F) else Color(0xFFDCEFFA)
        "royal_silver" -> if (dark) Color(0xFF29364A) else Color(0xFFE7EDF5)
        "plum_pink" -> if (dark) Color(0xFF3A1D45) else Color(0xFFF8E8F7)
        "charcoal" -> if (dark) Color(0xFF263750) else Color(0xFFE2EAF3)
        "teal" -> if (dark) Color(0xFF403316) else Color(0xFFF7EBCB)
        "turquoise_coral" -> if (dark) Color(0xFF352653) else Color(0xFFEDE9FE)
        else -> if (dark) DarkSurfaceVariant else SoftSlateSurface
    }

    fun outline(key: String, dark: Boolean): Color = when (resolve(key).key) {
        "sapphire_cyan" -> if (dark) Color(0xFF27618C) else Color(0xFFB7D7EC)
        "royal_silver" -> if (dark) Color(0xFF52657F) else Color(0xFFCAD5E3)
        "plum_pink" -> if (dark) Color(0xFF754080) else Color(0xFFE7C7E6)
        "charcoal" -> if (dark) Color(0xFF3B5878) else Color(0xFFC5D2E2)
        "teal" -> if (dark) Color(0xFF80662B) else Color(0xFFE8D49A)
        "turquoise_coral" -> if (dark) Color(0xFF7657A8) else Color(0xFFD8C9F2)
        else -> if (dark) DarkBorder else SlateBorder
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
        val darkTertiary = spec.darkPrimary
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
            tertiaryContainer = spec.darkContainer,
            onTertiaryContainer = spec.darkOnSecondaryContainer,
            background = SandooqiPalettes.background(themeStyle, true),
            onBackground = Color(0xFFF8FAFC),
            surface = SandooqiPalettes.surface(themeStyle, true),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = SandooqiPalettes.surfaceVariant(themeStyle, true),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = SandooqiPalettes.outline(themeStyle, true),
            outlineVariant = SandooqiPalettes.outline(themeStyle, true).copy(alpha = 0.72f),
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
            tertiary = spec.lightPrimary,
            onTertiary = Color.White,
            tertiaryContainer = spec.lightContainer,
            onTertiaryContainer = spec.lightOnSecondaryContainer,
            background = SandooqiPalettes.background(themeStyle, false),
            onBackground = Color(0xFF0F172A),
            surface = SandooqiPalettes.surface(themeStyle, false),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = SandooqiPalettes.surfaceVariant(themeStyle, false),
            onSurfaceVariant = Color(0xFF475569),
            outline = SandooqiPalettes.outline(themeStyle, false),
            outlineVariant = SandooqiPalettes.outline(themeStyle, false).copy(alpha = 0.72f),
            error = ExpenseRed,
            onError = Color.White,
            errorContainer = RedSoft,
            onErrorContainer = ExpenseRed
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalSandooqiThemeKey provides spec.key
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = sandooqiTypography(fontFamily),
            shapes = resolveSandooqiShapes(appearanceStyle),
            content = content
        )
    }
}
