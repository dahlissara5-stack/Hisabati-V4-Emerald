package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold)
)

val AlexandriaDisplayFontFamily = FontFamily(
    Font(R.font.alexandria, FontWeight.Normal),
    Font(R.font.alexandria, FontWeight.Medium),
    Font(R.font.alexandria, FontWeight.SemiBold),
    Font(R.font.alexandria, FontWeight.Bold),
    Font(R.font.alexandria, FontWeight.ExtraBold)
)

val CairoArabicFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

val TajawalArabicFontFamily = FontFamily(
    Font(R.font.tajawal, FontWeight.Normal),
    Font(R.font.tajawal, FontWeight.Medium),
    Font(R.font.tajawal, FontWeight.SemiBold),
    Font(R.font.tajawal, FontWeight.Bold)
)

// Andalusian-inspired Arabic serif: uses the platform Arabic serif fallback,
// with strong weights for a traditional calligraphic display character.
val AndalusArabicFontFamily = FontFamily.Serif

// Keep legacy family names as aliases for existing composables.
val TajawalBodyFontFamily = TajawalArabicFontFamily
val CairoDisplayFontFamily = CairoArabicFontFamily

fun resolveArabicFontFamily(key: String): FontFamily = when (key) {
    "cairo" -> CairoArabicFontFamily
    "tajawal" -> TajawalArabicFontFamily
    "alexandria" -> AlexandriaDisplayFontFamily
    "andalus" -> AndalusArabicFontFamily
    else -> IbmPlexArabicFontFamily
}

fun sandooqiTypography(fontKey: String = "cairo"): Typography {
    val selectedFontFamily = resolveArabicFontFamily(fontKey)
    // Cairo is the default for the fintech redesign; selected alternatives remain consistent across typography.
    val headingFontFamily = when (fontKey) {
        "tajawal" -> CairoArabicFontFamily
        "andalus" -> AndalusArabicFontFamily
        else -> selectedFontFamily
    }
    return Typography(
    displaySmall = TextStyle(
        fontFamily = headingFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 31.sp,
        lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = headingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 34.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = headingFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 29.sp
    ),
    titleLarge = TextStyle(
        fontFamily = headingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = headingFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp
    ),
    titleSmall = TextStyle(
        fontFamily = selectedFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = selectedFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = selectedFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = selectedFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = selectedFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = selectedFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = selectedFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
    )
}
