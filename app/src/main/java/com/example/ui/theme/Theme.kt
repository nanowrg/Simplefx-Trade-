package com.example.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.AppThemeId

private val ExpressiveShapes =
  Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun SimpleFxTheme(
  themeId: AppThemeId = AppThemeId.DARK,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val palette = themeId.palette
  val useDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

  val colorScheme =
    when {
      useDynamic && themeId.isLight -> dynamicLightColorScheme(context)
      useDynamic && !themeId.isLight -> dynamicDarkColorScheme(context)
      themeId.isLight ->
        lightColorScheme(
          primary = palette.primary,
          onPrimary = palette.onPrimary,
          primaryContainer = palette.surfaceVariant,
          onPrimaryContainer = palette.onSurface,
          secondary = palette.secondary,
          onSecondary = palette.onSecondary,
          secondaryContainer = palette.surfaceVariant,
          onSecondaryContainer = palette.onSurface,
          tertiary = palette.tertiary,
          onTertiary = palette.onProfitContainer,
          tertiaryContainer = palette.profitContainer,
          onTertiaryContainer = palette.onProfitContainer,
          background = palette.background,
          onBackground = palette.onSurface,
          surface = palette.surface,
          onSurface = palette.onSurface,
          surfaceVariant = palette.surfaceVariant,
          onSurfaceVariant = palette.onSurfaceVariant,
          surfaceContainerLowest = palette.background,
          surfaceContainerLow = palette.surface,
          surfaceContainer = palette.surface,
          surfaceContainerHigh = palette.surfaceVariant,
          surfaceContainerHighest = palette.surfaceVariant,
          error = palette.loss,
          onError = palette.onLossContainer,
          errorContainer = palette.lossContainer,
          onErrorContainer = palette.onLossContainer,
          outline = palette.outline,
          outlineVariant = palette.outline.copy(alpha = 0.5f),
        )
      else ->
        darkColorScheme(
          primary = palette.primary,
          onPrimary = palette.onPrimary,
          primaryContainer = palette.surfaceVariant,
          onPrimaryContainer = palette.onSurface,
          secondary = palette.secondary,
          onSecondary = palette.onSecondary,
          secondaryContainer = palette.surfaceVariant,
          onSecondaryContainer = palette.onSurface,
          tertiary = palette.tertiary,
          onTertiary = palette.onProfitContainer,
          tertiaryContainer = palette.profitContainer,
          onTertiaryContainer = palette.onProfitContainer,
          background = palette.background,
          onBackground = palette.onSurface,
          surface = palette.surface,
          onSurface = palette.onSurface,
          surfaceVariant = palette.surfaceVariant,
          onSurfaceVariant = palette.onSurfaceVariant,
          surfaceContainerLowest = palette.background,
          surfaceContainerLow = palette.surface,
          surfaceContainer = palette.surface,
          surfaceContainerHigh = palette.surfaceVariant,
          surfaceContainerHighest = palette.surfaceVariant,
          error = palette.loss,
          onError = palette.onLossContainer,
          errorContainer = palette.lossContainer,
          onErrorContainer = palette.onLossContainer,
          outline = palette.outline,
          outlineVariant = palette.outline.copy(alpha = 0.5f),
        )
    }

  val tradingColors =
    TradingSemanticColors(
      profit = palette.profit,
      profitContainer = palette.profitContainer,
      onProfitContainer = palette.onProfitContainer,
      loss = palette.loss,
      lossContainer = palette.lossContainer,
      onLossContainer = palette.onLossContainer,
      subtleBorder = colorScheme.outlineVariant,
    )

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        window.setBackgroundDrawable(ColorDrawable(colorScheme.background.toArgb()))
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = themeId.isLight
        controller.isAppearanceLightNavigationBars = themeId.isLight
      }
    }
  }

  CompositionLocalProvider(LocalTradingColors provides tradingColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = ExpressiveShapes,
      content = content,
    )
  }
}
