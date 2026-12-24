package com.example.domain.model

import androidx.compose.ui.graphics.Color

enum class AppThemeId(
  val key: String,
  val displayName: String,
  val isLight: Boolean,
  val palette: ThemePalette,
) {
  LIGHT(
    key = "light",
    displayName = "Claro",
    isLight = true,
    palette =
      ThemePalette(
        // Official Apple iOS Light Mode semantic system colors (WCAG-tuned for readability)
        background = Color(0xFFF2F2F7), // systemGroupedBackground
        surface = Color(0xFFFFFFFF), // secondarySystemGroupedBackground
        surfaceVariant = Color(0xFFE5E5EA), // systemGray5 / tertiarySystemFill
        primary = Color(0xFF0066D6), // systemBlue (WCAG >= 4.5:1 on white)
        onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF5856D6), // systemIndigo
        onSecondary = Color(0xFFFFFFFF),
        tertiary = Color(0xFF1E873D), // systemGreen (accessible)
        onSurface = Color(0xFF000000), // label
        onSurfaceVariant = Color(0xFF5C5C62), // secondaryLabel
        outline = Color(0xFFC6C6C8), // separator
        profit = Color(0xFF1E873D), // systemGreen
        profitContainer = Color(0xFFE3F6E8),
        onProfitContainer = Color(0xFF0D3F1C),
        loss = Color(0xFFD92B21), // systemRed
        lossContainer = Color(0xFFFFE8E6),
        onLossContainer = Color(0xFF5C110C),
      ),
  ),
  DARK(
    key = "dark",
    displayName = "Oscuro",
    isLight = false,
    palette =
      ThemePalette(
        // Velvety iOS Dark Slate grouped system colors matching the calm reference aesthetic
        background = Color(0xFF14161A),
        surface = Color(0xFF21242B),
        surfaceVariant = Color(0xFF2C3039),
        primary = Color(0xFF4CA0FF), // systemBlue Dark (accessible with dark ink)
        onPrimary = Color(0xFF031B36),
        secondary = Color(0xFF98A0B0), // systemGray Dark
        onSecondary = Color(0xFF14161A),
        tertiary = Color(0xFF64D2FF), // systemCyan Dark
        onSurface = Color(0xFFF5F6FA), // label Dark
        onSurfaceVariant = Color(0xFFA6ACB8), // secondaryLabel Dark
        outline = Color(0xFF3E424D), // separator Dark
        profit = Color(0xFF30D158), // systemGreen Dark
        profitContainer = Color(0xFF143322),
        onProfitContainer = Color(0xFFB8F2C8),
        loss = Color(0xFFFF453A), // systemRed Dark
        lossContainer = Color(0xFF3E1B1A),
        onLossContainer = Color(0xFFFFD3D0),
      ),
  );

  companion object {
    private val LEGACY_LIGHT_KEYS =
      setOf(
        "light",
        "nord",
        "solarized_light",
        "rose_pine_dawn",
        "paper_mint",
        "sand_warm",
        "sky_pastel",
        "lavender_mist",
        "peach_bloom",
      )

    fun fromKey(key: String?): AppThemeId =
      when {
        key == null -> DARK
        key.lowercase() in LEGACY_LIGHT_KEYS -> LIGHT
        else -> DARK
      }
  }
}

data class ThemePalette(
  val background: Color,
  val surface: Color,
  val surfaceVariant: Color,
  val primary: Color,
  val onPrimary: Color,
  val secondary: Color,
  val onSecondary: Color,
  val tertiary: Color,
  val onSurface: Color,
  val onSurfaceVariant: Color,
  val outline: Color,
  val profit: Color,
  val profitContainer: Color,
  val onProfitContainer: Color,
  val loss: Color,
  val lossContainer: Color,
  val onLossContainer: Color,
)
