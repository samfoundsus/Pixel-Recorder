package com.example.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Locally bundled Google Sans Flex typeface (with Roboto Flex fallback family defined separately).
 * Only FontWeight.Normal is mapped to the single static 400 TTF so Android/Skia can apply
 * clean optical weight synthesis for SemiBold and Bold headings, buttons, and emphasis.
 */
val RecorderFontFamily: FontFamily = FontFamily(
  Font(resId = R.font.google_sans_flex, weight = FontWeight.Normal)
)

val RecorderFallbackFontFamily: FontFamily = FontFamily(
  Font(resId = R.font.roboto_flex, weight = FontWeight.Normal)
)

/**
 * Expressive Material 3 typography scale:
 * - Bold, tight-tracked display & headline sizes for punchy hero titles (36sp)
 * - Crisp SemiBold titles, section headers, and pill/toggle labels
 * - Airy Regular body & supporting copy for strong visual contrast
 * - Minimum 12sp everywhere for readability
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val Typography = Typography(
  displayLarge = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 54.sp,
    lineHeight = 60.sp,
    letterSpacing = (-0.5).sp
  ),
  displayLargeEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 54.sp,
    lineHeight = 60.sp,
    letterSpacing = (-0.75).sp
  ),
  displayMedium = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 44.sp,
    lineHeight = 50.sp,
    letterSpacing = (-0.4).sp
  ),
  displayMediumEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 44.sp,
    lineHeight = 50.sp,
    letterSpacing = (-0.5).sp
  ),
  displaySmall = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 36.sp,
    lineHeight = 42.sp,
    letterSpacing = (-0.3).sp
  ),
  displaySmallEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 36.sp,
    lineHeight = 42.sp,
    letterSpacing = (-0.4).sp
  ),
  headlineLarge = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 36.sp,
    lineHeight = 42.sp,
    letterSpacing = (-0.5).sp
  ),
  headlineLargeEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 36.sp,
    lineHeight = 42.sp,
    letterSpacing = (-0.6).sp
  ),
  headlineMedium = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 26.sp,
    lineHeight = 32.sp,
    letterSpacing = (-0.25).sp
  ),
  headlineMediumEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 26.sp,
    lineHeight = 32.sp,
    letterSpacing = (-0.3).sp
  ),
  headlineSmall = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.2).sp
  ),
  headlineSmallEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.25).sp
  ),
  titleLarge = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 26.sp,
    letterSpacing = (-0.2).sp
  ),
  titleLargeEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    lineHeight = 26.sp,
    letterSpacing = (-0.25).sp
  ),
  titleMedium = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    letterSpacing = (-0.1).sp
  ),
  titleMediumEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 17.sp,
    lineHeight = 23.sp,
    letterSpacing = (-0.15).sp
  ),
  titleSmall = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.1.sp
  ),
  titleSmallEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.05.sp
  ),
  bodyLarge = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.sp
  ),
  bodyLargeEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 22.sp,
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
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  bodySmall = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 17.sp,
    letterSpacing = 0.sp
  ),
  labelLarge = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  labelLargeEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  labelMedium = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.1.sp
  ),
  labelMediumEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.1.sp
  ),
  labelSmall = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.1.sp
  ),
  labelSmallEmphasized = TextStyle(
    fontFamily = RecorderFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.1.sp
  )
)
