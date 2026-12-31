package com.example.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font as GoogleFontEntry
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.example.R

val GoogleFontProvider: GoogleFont.Provider = GoogleFont.Provider(
  providerAuthority = "com.google.android.gms.fonts",
  providerPackage = "com.google.android.gms",
  certificates = R.array.com_google_android_gms_fonts_certs
)

private val PrimaryGoogleFont = GoogleFont("Google Sans Flex")
private val FallbackGoogleFont = GoogleFont("Roboto Flex")
private val SansSerifDeviceFont = DeviceFontFamilyName("sans-serif")

/**
 * Single FontFamily chain:
 * Google Sans Flex (400, 500, 600) -> Roboto Flex (400, 500, 600) -> platform SansSerif.
 * Falls back cleanly offline or when Play services lacks the font.
 */
val RecorderFontFamily: FontFamily = FontFamily(
  GoogleFontEntry(googleFont = PrimaryGoogleFont, fontProvider = GoogleFontProvider, weight = FontWeight.Normal),
  GoogleFontEntry(googleFont = PrimaryGoogleFont, fontProvider = GoogleFontProvider, weight = FontWeight.Medium),
  GoogleFontEntry(googleFont = PrimaryGoogleFont, fontProvider = GoogleFontProvider, weight = FontWeight.SemiBold),
  GoogleFontEntry(googleFont = FallbackGoogleFont, fontProvider = GoogleFontProvider, weight = FontWeight.Normal),
  GoogleFontEntry(googleFont = FallbackGoogleFont, fontProvider = GoogleFontProvider, weight = FontWeight.Medium),
  GoogleFontEntry(googleFont = FallbackGoogleFont, fontProvider = GoogleFontProvider, weight = FontWeight.SemiBold),
  Font(familyName = SansSerifDeviceFont, weight = FontWeight.Normal),
  Font(familyName = SansSerifDeviceFont, weight = FontWeight.Medium),
  Font(familyName = SansSerifDeviceFont, weight = FontWeight.SemiBold)
)

/**
 * Compact Expressive typography scale:
 * - Large top bar title: 30sp weight 500
 * - Section headers: 13sp weight 500
 * - Titles: 16sp weight 500
 * - Body & supporting: 14sp weight 400
 * - Buttons, chips & tabs: 13sp weight 500
 * - Captions: 12sp weight 400 (minimum anywhere)
 * - No weight > 600, no wide letter spacing.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val Typography = Typography(
  displayLarge = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 48.sp,
    lineHeight = 56.sp,
    letterSpacing = 0.sp
  ),
  displayLargeEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 48.sp,
    lineHeight = 56.sp,
    letterSpacing = 0.sp
  ),
  displayMedium = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 40.sp,
    lineHeight = 48.sp,
    letterSpacing = 0.sp
  ),
  displayMediumEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 40.sp,
    lineHeight = 48.sp,
    letterSpacing = 0.sp
  ),
  displaySmall = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 34.sp,
    lineHeight = 42.sp,
    letterSpacing = 0.sp
  ),
  displaySmallEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 34.sp,
    lineHeight = 42.sp,
    letterSpacing = 0.sp
  ),
  headlineLarge = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 32.sp,
    lineHeight = 38.sp,
    letterSpacing = 0.sp
  ),
  headlineLargeEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 32.sp,
    lineHeight = 38.sp,
    letterSpacing = 0.sp
  ),
  headlineMedium = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 24.sp,
    lineHeight = 32.sp,
    letterSpacing = 0.sp
  ),
  headlineMediumEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 24.sp,
    lineHeight = 32.sp,
    letterSpacing = 0.sp
  ),
  headlineSmall = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 20.sp,
    lineHeight = 28.sp,
    letterSpacing = 0.sp
  ),
  headlineSmallEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 20.sp,
    lineHeight = 28.sp,
    letterSpacing = 0.sp
  ),
  titleLarge = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.sp
  ),
  titleLargeEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.sp
  ),
  titleMedium = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.sp
  ),
  titleMediumEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.sp
  ),
  titleSmall = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  titleSmallEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  bodyLarge = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  bodyLargeEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  bodyMedium = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  bodyMediumEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  bodySmall = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.sp
  ),
  labelLarge = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  labelLargeEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  labelMedium = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.sp
  ),
  labelMediumEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.sp
  ),
  labelSmall = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.sp
  ),
  labelSmallEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.sp
  )
)
