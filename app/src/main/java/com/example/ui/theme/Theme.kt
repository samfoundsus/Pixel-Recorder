package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode {
  LIGHT,
  DARK,
  SYSTEM
}

enum class ContrastLevel(val label: String) {
  DEFAULT("Default"),
  MEDIUM("Medium"),
  HIGH("High")
}

val LocalThemeMode = compositionLocalOf { ThemeMode.SYSTEM }
val LocalIsDarkTheme = compositionLocalOf { false }
val LocalContrastLevel = compositionLocalOf { ContrastLevel.DEFAULT }
val LocalAnimationsEnabled = compositionLocalOf { true }

internal fun contrastRatio(foreground: Color, background: Color): Double {
  val l1 = foreground.luminance().toDouble()
  val l2 = background.luminance().toDouble()
  val bright = maxOf(l1, l2)
  val dark = minOf(l1, l2)
  return (bright + 0.05) / (dark + 0.05)
}

/**
 * Shifts [color] toward [target] in small increments until [contrastRatio] against [against]
 * reaches at least [minRatio], or until fully at [target].
 */
internal fun ensureContrast(
  color: Color,
  against: Color,
  minRatio: Double,
  target: Color = if (against.luminance() > 0.45f) Color(0xFF000000) else Color(0xFFFFFFFF)
): Color {
  if (contrastRatio(color, against) >= minRatio) return color
  var fraction = 0.05f
  while (fraction <= 1.0f) {
    val candidate = lerp(color, target, fraction)
    if (contrastRatio(candidate, against) >= minRatio) return candidate
    fraction += 0.05f
  }
  return target
}

/**
 * Applies deterministic Medium or High contrast adjustments on top of any Material 3 [ColorScheme]
 * (including Android 12/13 dynamic wallpaper schemes) without relying on system contrast APIs.
 */
fun applyContrast(base: ColorScheme, contrast: ContrastLevel, isDark: Boolean): ColorScheme {
  if (contrast == ContrastLevel.DEFAULT) return base

  val textMin = if (contrast == ContrastLevel.HIGH) 7.0 else 5.2
  val supportingMin = if (contrast == ContrastLevel.HIGH) 6.0 else 4.7
  val outlineMin = if (contrast == ContrastLevel.HIGH) 4.5 else 3.2
  val containerShift = if (contrast == ContrastLevel.HIGH) 0.14f else 0.07f

  val ink = if (isDark) Color(0xFFFFFFFF) else Color(0xFF0A0A0A)
  val deepGround = if (isDark) Color(0xFF050505) else Color(0xFFFFFFFF)

  val background = if (isDark) {
    lerp(base.background, Color(0xFF070707), if (contrast == ContrastLevel.HIGH) 0.6f else 0.3f)
  } else {
    lerp(base.background, Color(0xFFFAF9F9), if (contrast == ContrastLevel.HIGH) 0.6f else 0.3f)
  }
  val surface = background
  val surfaceContainerLowest = if (isDark) {
    lerp(base.surfaceContainerLowest, Color(0xFF000000), if (contrast == ContrastLevel.HIGH) 0.8f else 0.4f)
  } else {
    Color(0xFFFFFFFF)
  }
  val surfaceContainerLow = if (isDark) {
    lerp(base.surfaceContainerLow, ink, containerShift * 0.45f)
  } else {
    lerp(base.surfaceContainerLow, Color(0xFFFFFFFF), containerShift * 0.6f)
  }
  val surfaceContainer = if (isDark) {
    lerp(base.surfaceContainer, ink, containerShift * 0.75f)
  } else {
    lerp(base.surfaceContainer, Color(0xFF000000), containerShift * 0.32f)
  }
  val surfaceContainerHigh = if (isDark) {
    lerp(base.surfaceContainerHigh, ink, containerShift * 0.45f)
  } else {
    lerp(base.surfaceContainerHigh, Color(0xFF000000), containerShift * 0.52f)
  }
  val surfaceContainerHighest = if (isDark) {
    lerp(base.surfaceContainerHighest, ink, containerShift * 0.7f)
  } else {
    lerp(base.surfaceContainerHighest, Color(0xFF000000), containerShift * 0.75f)
  }

  val onBackground = ensureContrast(lerp(base.onBackground, ink, if (contrast == ContrastLevel.HIGH) 0.8f else 0.5f), background, textMin, ink)
  val onSurface = ensureContrast(lerp(base.onSurface, ink, if (contrast == ContrastLevel.HIGH) 0.8f else 0.5f), surfaceContainerHigh, textMin, ink)
  val onSurfaceVariant = ensureContrast(lerp(base.onSurfaceVariant, ink, if (contrast == ContrastLevel.HIGH) 0.8f else 0.5f), surfaceContainerHigh, supportingMin, ink)

  val outline = ensureContrast(lerp(base.outline, ink, if (contrast == ContrastLevel.HIGH) 0.45f else 0.22f), surfaceContainerLow, outlineMin, ink)
  val outlineVariant = ensureContrast(lerp(base.outlineVariant, ink, if (contrast == ContrastLevel.HIGH) 0.45f else 0.22f), surfaceContainerLow, if (contrast == ContrastLevel.HIGH) 3.0 else 2.2, ink)

  val primaryTarget = if (isDark) Color(0xFFFFD6D1) else Color(0xFF5A110C)
  val primary = ensureContrast(
    lerp(base.primary, primaryTarget, if (contrast == ContrastLevel.HIGH) 0.35f else 0.15f),
    surfaceContainerLow,
    if (contrast == ContrastLevel.HIGH) 5.5 else 4.5,
    primaryTarget
  )
  val onPrimary = ensureContrast(base.onPrimary, primary, textMin, if (primary.luminance() > 0.4f) Color(0xFF000000) else Color(0xFFFFFFFF))

  val primaryContainer = lerp(base.primaryContainer, deepGround, if (isDark) 0.18f else 0.08f)
  val onPrimaryContainer = ensureContrast(base.onPrimaryContainer, primaryContainer, textMin, ink)

  val secondaryContainer = if (isDark) {
    lerp(base.secondaryContainer, ink, if (contrast == ContrastLevel.HIGH) 0.15f else 0.06f)
  } else {
    lerp(base.secondaryContainer, Color(0xFF000000), if (contrast == ContrastLevel.HIGH) 0.09f else 0.04f)
  }
  val onSecondaryContainer = ensureContrast(base.onSecondaryContainer, secondaryContainer, textMin, ink)

  val tertiaryContainer = if (isDark) {
    lerp(base.tertiaryContainer, ink, if (contrast == ContrastLevel.HIGH) 0.12f else 0.05f)
  } else {
    lerp(base.tertiaryContainer, Color(0xFF000000), if (contrast == ContrastLevel.HIGH) 0.08f else 0.03f)
  }
  val onTertiaryContainer = ensureContrast(base.onTertiaryContainer, tertiaryContainer, textMin, ink)

  val error = ensureContrast(base.error, surfaceContainerLow, 4.5, if (isDark) Color(0xFFFFECEA) else Color(0xFF600004))
  val onError = ensureContrast(base.onError, error, textMin, if (error.luminance() > 0.4f) Color(0xFF000000) else Color(0xFFFFFFFF))

  return base.copy(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceContainerHighest,
    onSurfaceVariant = onSurfaceVariant,
    surfaceContainerLowest = surfaceContainerLowest,
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceContainerHighest,
    outline = outline,
    outlineVariant = outlineVariant,
    error = error,
    onError = onError
  )
}

val FallbackDarkColorScheme: ColorScheme =
  darkColorScheme(
    primary = PixelRedPrimary,
    onPrimary = PixelRedOnPrimary,
    primaryContainer = PixelRedContainer,
    onPrimaryContainer = PixelRedOnContainer,
    secondary = NeutralSecondaryDark,
    onSecondary = NeutralOnSecondaryDark,
    secondaryContainer = NeutralSecondaryContainerDark,
    onSecondaryContainer = NeutralOnSecondaryContainerDark,
    tertiary = NeutralTertiaryDark,
    onTertiary = NeutralOnTertiaryDark,
    tertiaryContainer = NeutralTertiaryContainerDark,
    onTertiaryContainer = NeutralOnTertiaryContainerDark,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = FallbackDarkBackground,
    onBackground = FallbackDarkOnBackground,
    surface = FallbackDarkSurface,
    onSurface = FallbackDarkOnSurface,
    surfaceVariant = FallbackDarkSurfaceVariant,
    onSurfaceVariant = FallbackDarkOnSurfaceVariant,
    surfaceContainerLowest = FallbackDarkSurfaceContainerLowest,
    surfaceContainerLow = FallbackDarkSurfaceContainerLow,
    surfaceContainer = FallbackDarkSurfaceContainer,
    surfaceContainerHigh = FallbackDarkSurfaceContainerHigh,
    surfaceContainerHighest = FallbackDarkSurfaceContainerHighest,
    outline = FallbackDarkOutline,
    outlineVariant = FallbackDarkOutlineVariant
  )

val FallbackLightColorScheme: ColorScheme =
  lightColorScheme(
    primary = PixelRedLightPrimary,
    onPrimary = PixelRedLightOnPrimary,
    primaryContainer = PixelRedLightContainer,
    onPrimaryContainer = PixelRedLightOnContainer,
    secondary = NeutralSecondaryLight,
    onSecondary = NeutralOnSecondaryLight,
    secondaryContainer = NeutralSecondaryContainerLight,
    onSecondaryContainer = NeutralOnSecondaryContainerLight,
    tertiary = NeutralTertiaryLight,
    onTertiary = NeutralOnTertiaryLight,
    tertiaryContainer = NeutralTertiaryContainerLight,
    onTertiaryContainer = NeutralOnTertiaryContainerLight,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = FallbackLightBackground,
    onBackground = FallbackLightOnBackground,
    surface = FallbackLightSurface,
    onSurface = FallbackLightOnSurface,
    surfaceVariant = FallbackLightSurfaceVariant,
    onSurfaceVariant = FallbackLightOnSurfaceVariant,
    surfaceContainerLowest = FallbackLightSurfaceContainerLowest,
    surfaceContainerLow = FallbackLightSurfaceContainerLow,
    surfaceContainer = FallbackLightSurfaceContainer,
    surfaceContainerHigh = FallbackLightSurfaceContainerHigh,
    surfaceContainerHighest = FallbackLightSurfaceContainerHighest,
    outline = FallbackLightOutline,
    outlineVariant = FallbackLightOutlineVariant
  )

val FallbackDarkMediumContrastColorScheme: ColorScheme =
  applyContrast(FallbackDarkColorScheme, ContrastLevel.MEDIUM, isDark = true)

val FallbackDarkHighContrastColorScheme: ColorScheme =
  applyContrast(FallbackDarkColorScheme, ContrastLevel.HIGH, isDark = true)

val FallbackLightMediumContrastColorScheme: ColorScheme =
  applyContrast(FallbackLightColorScheme, ContrastLevel.MEDIUM, isDark = false)

val FallbackLightHighContrastColorScheme: ColorScheme =
  applyContrast(FallbackLightColorScheme, ContrastLevel.HIGH, isDark = false)

fun resolveFallbackColorScheme(isDark: Boolean, contrast: ContrastLevel): ColorScheme =
  when {
    isDark && contrast == ContrastLevel.HIGH -> FallbackDarkHighContrastColorScheme
    isDark && contrast == ContrastLevel.MEDIUM -> FallbackDarkMediumContrastColorScheme
    isDark -> FallbackDarkColorScheme
    contrast == ContrastLevel.HIGH -> FallbackLightHighContrastColorScheme
    contrast == ContrastLevel.MEDIUM -> FallbackLightMediumContrastColorScheme
    else -> FallbackLightColorScheme
  }

val ExpressiveShapes = Shapes(
  extraSmall = RoundedCornerShape(10.dp),
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(28.dp),
  extraLarge = RoundedCornerShape(32.dp)
)

/**
 * Tuned Material 3 Expressive spring motion scheme with lively overshoot for spatial
 * transforms (corners, scale, bounds, panels) and crisp non-oscillating effects specs.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private object ExpressiveBounceMotionScheme : MotionScheme {
  override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> =
    spring(dampingRatio = 0.58f, stiffness = 360f)

  override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> =
    spring(dampingRatio = 0.50f, stiffness = 620f)

  override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> =
    spring(dampingRatio = 0.66f, stiffness = 200f)

  override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> =
    spring(dampingRatio = 1.0f, stiffness = 420f)

  override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> =
    spring(dampingRatio = 1.0f, stiffness = 900f)

  override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> =
    spring(dampingRatio = 1.0f, stiffness = 220f)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private object SnapMotionScheme : MotionScheme {
  override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()
  override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()
  override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()
  override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()
  override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()
  override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}

private fun areAnimationsEnabled(context: Context): Boolean {
  return try {
    Settings.Global.getFloat(
      context.contentResolver,
      Settings.Global.ANIMATOR_DURATION_SCALE,
      1f
    ) != 0f
  } catch (_: Exception) {
    true
  }
}

@Composable
private fun rememberAnimationsEnabled(context: Context): Boolean {
  var enabled by remember(context) { mutableStateOf(areAnimationsEnabled(context)) }
  DisposableEffect(context) {
    val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
    val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
      override fun onChange(selfChange: Boolean) {
        enabled = areAnimationsEnabled(context)
      }
    }
    try {
      context.contentResolver.registerContentObserver(uri, false, observer)
      enabled = areAnimationsEnabled(context)
    } catch (_: Exception) {
    }
    onDispose {
      try {
        context.contentResolver.unregisterContentObserver(observer)
      } catch (_: Exception) {
      }
    }
  }
  return enabled
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MyApplicationTheme(
  themeMode: ThemeMode? = null,
  contrastLevel: ContrastLevel = ContrastLevel.DEFAULT,
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+ (API 31+)
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    null -> darkTheme
  }

  val context = LocalContext.current
  val view = LocalView.current
  val animationsEnabled = rememberAnimationsEnabled(context)

  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        val insetsController = WindowCompat.getInsetsController(window, view)
        insetsController.isAppearanceLightStatusBars = !isDark
        insetsController.isAppearanceLightNavigationBars = !isDark
      }
    }
  }

  val colorScheme = remember(isDark, contrastLevel, dynamicColor, context) {
    val base = when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      else -> return@remember resolveFallbackColorScheme(isDark, contrastLevel)
    }
    applyContrast(base, contrastLevel, isDark)
  }

  val activeMotionScheme = if (animationsEnabled) {
    ExpressiveBounceMotionScheme
  } else {
    SnapMotionScheme
  }

  MaterialExpressiveTheme(
    colorScheme = colorScheme,
    motionScheme = activeMotionScheme,
    shapes = ExpressiveShapes,
    typography = Typography
  ) {
    CompositionLocalProvider(
      LocalThemeMode provides (themeMode ?: ThemeMode.SYSTEM),
      LocalIsDarkTheme provides isDark,
      LocalContrastLevel provides contrastLevel,
      LocalAnimationsEnabled provides animationsEnabled
    ) {
      content()
    }
  }
}
