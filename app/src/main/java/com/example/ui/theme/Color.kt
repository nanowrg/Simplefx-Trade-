package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TradingSemanticColors(
  val profit: Color,
  val profitContainer: Color,
  val onProfitContainer: Color,
  val loss: Color,
  val lossContainer: Color,
  val onLossContainer: Color,
  val subtleBorder: Color,
)

val LocalTradingColors =
  staticCompositionLocalOf {
    TradingSemanticColors(
      profit = Color(0xFFB0D685),
      profitContainer = Color(0xFF233825),
      onProfitContainer = Color(0xFFD9F2BE),
      loss = Color(0xFFF495A6),
      lossContainer = Color(0xFF48242F),
      onLossContainer = Color(0xFFFFCFD8),
      subtleBorder = Color(0xFF485072),
    )
  }
