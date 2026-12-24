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
        background = Color(0xFFF6F7FA),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEAECEF),
        primary = Color(0xFF2F5E8E),
        onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF566F8A),
        onSecondary = Color(0xFFFFFFFF),
        tertiary = Color(0xFF2E7D67),
        onSurface = Color(0xFF171A1F),
        onSurfaceVariant = Color(0xFF4A5362),
        outline = Color(0xFFC8CFD9),
        profit = Color(0xFF1E7B52),
        profitContainer = Color(0xFFD6F2E4),
        onProfitContainer = Color(0xFF0E3E29),
        loss = Color(0xFFB53B4E),
        lossContainer = Color(0xFFFADDE2),
        onLossContainer = Color(0xFF5C1521),
      ),
  ),
  DARK(
    key = "dark",
    displayName = "Oscuro",
    isLight = false,
    palette =
      ThemePalette(
        background = Color(0xFF101215),
        surface = Color(0xFF1A1D22),
        surfaceVariant = Color(0xFF252A31),
        primary = Color(0xFFA8C7FA),
        onPrimary = Color(0xFF0B254A),
        secondary = Color(0xFFBAC7DC),
        onSecondary = Color(0xFF233144),
        tertiary = Color(0xFF8ED6BC),
        onSurface = Color(0xFFEDF0F5),
        onSurfaceVariant = Color(0xFFB4BCC8),
        outline = Color(0xFF3E4550),
        profit = Color(0xFF7BE0A8),
        profitContainer = Color(0xFF173D2B),
        onProfitContainer = Color(0xFFC9F8DD),
        loss = Color(0xFFF48FA0),
        lossContainer = Color(0xFF4B1E28),
        onLossContainer = Color(0xFFFFD8DE),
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
