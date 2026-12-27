package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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

object SandooqiPalettes {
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


    val design2Navy = SandooqiPaletteSpec(
        key = "design2_navy", label = "أزرق ملكي",
        headerStart = Color(0xFF102A56), headerEnd = Color(0xFF315FA8),
        darkHeaderStart = Color(0xFF07152D), darkHeaderEnd = Color(0xFF19365F),
        lightPrimary = Color(0xFF244F91), lightContainer = Color(0xFFE4ECF8),
        darkPrimary = Color(0xFF91B8F2), darkContainer = Color(0xFF1B3458),
        lightSecondary = Color(0xFFB68A45), lightSecondaryContainer = Color(0xFFF5EBD8),
        lightOnSecondaryContainer = Color(0xFF654719), darkSecondary = Color(0xFFE5C17D),
        darkSecondaryContainer = Color(0xFF493A22), darkOnSecondaryContainer = Color(0xFFFFF0D0)
    )
    val design2Teal = SandooqiPaletteSpec(
        key = "design2_teal", label = "بترولي زمردي",
        headerStart = Color(0xFF064E50), headerEnd = Color(0xFF13877F),
        darkHeaderStart = Color(0xFF062B30), darkHeaderEnd = Color(0xFF0B514D),
        lightPrimary = Color(0xFF08766F), lightContainer = Color(0xFFDDF3EF),
        darkPrimary = Color(0xFF65D6C5), darkContainer = Color(0xFF12443F),
        lightSecondary = Color(0xFFB58A48), lightSecondaryContainer = Color(0xFFF4EBD9),
        lightOnSecondaryContainer = Color(0xFF654A20), darkSecondary = Color(0xFFE2C17E),
        darkSecondaryContainer = Color(0xFF493B25), darkOnSecondaryContainer = Color(0xFFFFF1D2)
    )
    val design2Emerald = SandooqiPaletteSpec(
        key = "design2_emerald", label = "زمردي احترافي",
        headerStart = Color(0xFF07543E), headerEnd = Color(0xFF15966A),
        darkHeaderStart = Color(0xFF062B22), darkHeaderEnd = Color(0xFF0B533B),
        lightPrimary = Color(0xFF08764F), lightContainer = Color(0xFFDDF3E7),
        darkPrimary = Color(0xFF62D6A0), darkContainer = Color(0xFF124531),
        lightSecondary = Color(0xFF376A91), lightSecondaryContainer = Color(0xFFE3EFF7),
        lightOnSecondaryContainer = Color(0xFF244760), darkSecondary = Color(0xFF91C7EA),
        darkSecondaryContainer = Color(0xFF203E53), darkOnSecondaryContainer = Color(0xFFE1F2FC)
    )
    val design2EmeraldGold = SandooqiPaletteSpec(
        key = "design2_emerald_gold", label = "زمردي وذهبي ليلي",
        headerStart = Color(0xFF073B31), headerEnd = Color(0xFF92702F),
        darkHeaderStart = Color(0xFF061F1B), darkHeaderEnd = Color(0xFF473719),
        lightPrimary = Color(0xFF12634D), lightContainer = Color(0xFFE0EFE7),
        darkPrimary = Color(0xFF65C9A2), darkContainer = Color(0xFF143D31),
        lightSecondary = Color(0xFFAA7B26), lightSecondaryContainer = Color(0xFFF6EED9),
        lightOnSecondaryContainer = Color(0xFF654A18), darkSecondary = Color(0xFFE5C16F),
        darkSecondaryContainer = Color(0xFF4B3B1B), darkOnSecondaryContainer = Color(0xFFFFF0C9)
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
    val all = listOf(emerald, navy, teal, charcoal, royalSilver, turquoiseCoral, burgundyGold, sapphireCyan, plumPink, sunsetOrange, design2Navy, design2Teal, design2Emerald, design2EmeraldGold)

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


enum class SandooqiGlyphStyle { ROUNDED, CIRCLE, CUT, DIAMOND, HEXAGON, CAPSULE, SHIELD }

data class SandooqiVisualIdentity(
    val cardRadius: Int,
    val glyphStyle: SandooqiGlyphStyle,
    val glyphRadius: Int,
    val cardElevation: Int,
    val buttonRadius: Int,
    val iconScale: Float,
    val decorativeAccent: Boolean
)

private fun identity(
    card: Int, glyph: SandooqiGlyphStyle, glyphRadius: Int,
    elevation: Int, button: Int, iconScale: Float, accent: Boolean
) = SandooqiVisualIdentity(card, glyph, glyphRadius, elevation, button, iconScale, accent)

fun resolveSandooqiVisualIdentity(themeStyle: String): SandooqiVisualIdentity = when (themeStyle) {
    "emerald" -> identity(24, SandooqiGlyphStyle.ROUNDED, 14, 7, 16, 0.56f, true)
    "navy" -> identity(18, SandooqiGlyphStyle.SHIELD, 18, 5, 12, 0.54f, false)
    "teal" -> identity(22, SandooqiGlyphStyle.HEXAGON, 12, 6, 14, 0.58f, true)
    "charcoal" -> identity(14, SandooqiGlyphStyle.CUT, 10, 3, 10, 0.52f, false)
    "royal_silver" -> identity(26, SandooqiGlyphStyle.CIRCLE, 50, 8, 24, 0.55f, true)
    "turquoise_coral" -> identity(28, SandooqiGlyphStyle.CAPSULE, 50, 6, 50, 0.58f, true)
    "burgundy_gold" -> identity(16, SandooqiGlyphStyle.DIAMOND, 8, 5, 10, 0.54f, true)
    "sapphire_cyan" -> identity(20, SandooqiGlyphStyle.HEXAGON, 10, 7, 14, 0.60f, false)
    "plum_pink" -> identity(30, SandooqiGlyphStyle.CIRCLE, 50, 8, 22, 0.58f, true)
    "sunset_orange" -> identity(18, SandooqiGlyphStyle.CUT, 12, 5, 12, 0.56f, false)
    "design2_navy" -> identity(18, SandooqiGlyphStyle.SHIELD, 18, 7, 12, 0.54f, true)
    "design2_teal" -> identity(26, SandooqiGlyphStyle.CAPSULE, 50, 6, 50, 0.60f, true)
    "design2_emerald" -> identity(22, SandooqiGlyphStyle.ROUNDED, 12, 8, 16, 0.58f, true)
    "design2_emerald_gold" -> identity(16, SandooqiGlyphStyle.DIAMOND, 8, 6, 10, 0.54f, true)
    else -> identity(24, SandooqiGlyphStyle.ROUNDED, 14, 6, 16, 0.56f, true)
}

val LocalSandooqiVisualIdentity = staticCompositionLocalOf {
    resolveSandooqiVisualIdentity("emerald")
}

fun SandooqiGlyphShape(identity: SandooqiVisualIdentity): Shape = when (identity.glyphStyle) {
    SandooqiGlyphStyle.CIRCLE -> CircleShape
    SandooqiGlyphStyle.CUT -> CutCornerShape(identity.glyphRadius.dp)
    SandooqiGlyphStyle.DIAMOND -> CutCornerShape(50)
    SandooqiGlyphStyle.HEXAGON -> CutCornerShape(24)
    SandooqiGlyphStyle.CAPSULE -> RoundedCornerShape(50)
    SandooqiGlyphStyle.SHIELD -> CutCornerShape(
        topStart = 18.dp, topEnd = 18.dp, bottomEnd = 50.dp, bottomStart = 50.dp
    )
    SandooqiGlyphStyle.ROUNDED -> RoundedCornerShape(identity.glyphRadius.dp)
}

fun resolveSandooqiShapes(appearanceStyle: String, themeStyle: String = "emerald"): Shapes {
    val identity = resolveSandooqiVisualIdentity(themeStyle)
    val card = identity.cardRadius.dp
    return when (appearanceStyle) {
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
        small = RoundedCornerShape((card.value * 0.5f).dp),
        medium = RoundedCornerShape(card),
        large = RoundedCornerShape((card.value + 4f).dp),
        extraLarge = RoundedCornerShape((card.value + 8f).dp)
    )
    }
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
    val visualIdentity = resolveSandooqiVisualIdentity(themeStyle)
    // Palette selection must never override the user's independent light/dark preference.
    val useDark = darkTheme
    val colorScheme = if (useDark) {
        val darkTertiary = if (themeStyle == "emerald") Color(0xFFFBBF24) else if (themeStyle == "violet") Color(0xFFFFB020) else spec.darkPrimary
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
            tertiaryContainer = if (themeStyle == "emerald") Color(0xFF423009) else if (themeStyle == "violet") Color(0xFF49320A) else spec.darkContainer,
            onTertiaryContainer = if (themeStyle == "emerald") Color(0xFFFEF3C7) else if (themeStyle == "violet") Color(0xFFFFE8B0) else Color(0xFFF1F5F9),
            background = DarkBg,
            onBackground = Color(0xFFF8FAFC),
            surface = DarkSurface,
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = DarkBorder,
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
            tertiary = if (themeStyle == "emerald") Color(0xFFB45309) else if (themeStyle == "violet") Color(0xFFF59E0B) else spec.lightPrimary,
            onTertiary = Color.White,
            tertiaryContainer = if (themeStyle == "emerald") Color(0xFFFEF3C7) else if (themeStyle == "violet") Color(0xFFFFF1CC) else spec.lightContainer,
            onTertiaryContainer = if (themeStyle == "emerald") Color(0xFF78350F) else if (themeStyle == "violet") Color(0xFF7A4300) else spec.headerStart,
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
        LocalSandooqiVisualIdentity provides visualIdentity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = sandooqiTypography(fontFamily),
            shapes = resolveSandooqiShapes(appearanceStyle, themeStyle),
            content = content
        )
    }
}
