package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.AppThemeId

@Immutable
data class TarteelExtraColors(
  val goldAccent: Color,
  val activeAyahBackground: Color,
  val activeAyahBorder: Color,
  val mushafPageSurface: Color,
  val isDark: Boolean,
)

val LocalTarteelColors =
  staticCompositionLocalOf {
    TarteelExtraColors(
      goldAccent = ParchmentGold,
      activeAyahBackground = ParchmentActiveAyahBg,
      activeAyahBorder = ParchmentGold,
      mushafPageSurface = ParchmentBackground,
      isDark = false,
    )
  }

private val ParchmentColorScheme =
  lightColorScheme(
    primary = ParchmentPrimary,
    onPrimary = ParchmentOnPrimary,
    primaryContainer = ParchmentPrimaryContainer,
    onPrimaryContainer = ParchmentOnPrimaryContainer,
    secondary = ParchmentSecondary,
    onSecondary = Color.White,
    secondaryContainer = ParchmentSecondaryContainer,
    onSecondaryContainer = ParchmentOnBackground,
    background = ParchmentBackground,
    onBackground = ParchmentOnBackground,
    surface = ParchmentSurface,
    onSurface = ParchmentOnBackground,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = ParchmentOnSurfaceVariant,
    outline = ParchmentOutline,
    outlineVariant = ParchmentOutline.copy(alpha = 0.55f),
  )

private val RoyalNightColorScheme =
  darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = NightOnPrimaryContainer,
    secondary = NightSecondary,
    onSecondary = Color(0xFF041D18),
    secondaryContainer = NightSecondaryContainer,
    onSecondaryContainer = NightOnBackground,
    background = NightBackground,
    onBackground = NightOnBackground,
    surface = NightSurface,
    onSurface = NightOnBackground,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    outline = NightOutline,
    outlineVariant = NightOutline.copy(alpha = 0.6f),
  )

private val ModernSageColorScheme =
  lightColorScheme(
    primary = SagePrimary,
    onPrimary = SageOnPrimary,
    primaryContainer = SagePrimaryContainer,
    onPrimaryContainer = SageOnPrimaryContainer,
    secondary = SageSecondary,
    onSecondary = Color.White,
    secondaryContainer = SageSecondaryContainer,
    onSecondaryContainer = SageOnBackground,
    background = SageBackground,
    onBackground = SageOnBackground,
    surface = SageSurface,
    onSurface = SageOnBackground,
    surfaceVariant = SageSurfaceVariant,
    onSurfaceVariant = SageOnSurfaceVariant,
    outline = SageOutline,
    outlineVariant = SageOutline.copy(alpha = 0.55f),
  )

private val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun TarteelTheme(
  themeId: AppThemeId,
  language: AppLanguage,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when (themeId) {
      AppThemeId.PARCHMENT -> ParchmentColorScheme
      AppThemeId.ROYAL_NIGHT -> RoyalNightColorScheme
      AppThemeId.MODERN_SAGE -> ModernSageColorScheme
    }

  val extraColors =
    when (themeId) {
      AppThemeId.PARCHMENT ->
        TarteelExtraColors(
          goldAccent = ParchmentGold,
          activeAyahBackground = ParchmentActiveAyahBg,
          activeAyahBorder = ParchmentGold,
          mushafPageSurface = Color(0xFFFDF9F1),
          isDark = false,
        )
      AppThemeId.ROYAL_NIGHT ->
        TarteelExtraColors(
          goldAccent = NightGold,
          activeAyahBackground = NightActiveAyahBg,
          activeAyahBorder = NightGold,
          mushafPageSurface = Color(0xFF101822),
          isDark = true,
        )
      AppThemeId.MODERN_SAGE ->
        TarteelExtraColors(
          goldAccent = SageGold,
          activeAyahBackground = SageActiveAyahBg,
          activeAyahBorder = SagePrimary,
          mushafPageSurface = Color(0xFFFFFFFF),
          isDark = false,
        )
    }

  val layoutDir = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  val typography = createAppTypography(language)

  CompositionLocalProvider(
    LocalTarteelColors provides extraColors,
    LocalLayoutDirection provides layoutDir,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      shapes = AppShapes,
      content = content,
    )
  }
}
