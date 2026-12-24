package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.model.AppThemeId
import com.example.domain.model.UserSettings
import com.example.ui.TradingViewModel
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.ui.components.ambientGlassBackdrop
import com.example.ui.components.bentoBorderGradient
import com.example.ui.components.bentoPillGradient
import com.example.ui.components.isCurrentThemeLight
import com.example.ui.components.liquidGlassCard
import com.example.ui.components.liquidGlassSheen
import com.example.ui.components.specularSweep
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoNumericStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: UserSettings,
  viewModel: TradingViewModel,
  onNavigateBack: () -> Unit,
) {
  BackHandler(onBack = onNavigateBack)

  var apiKeyId by remember(settings.apiKeyId) { mutableStateOf(settings.apiKeyId) }
  var apiSecret by remember(settings.apiSecret) { mutableStateOf(settings.apiSecret) }
  var showSecret by remember { mutableStateOf(false) }
  var lotText by
    remember(settings.defaultLotSize) {
      mutableStateOf(String.format(Locale.US, "%.2f", settings.defaultLotSize))
    }
  var ratioText by
    remember(settings.defaultRatio) {
      mutableStateOf(
        String.format(Locale.US, "%.2f", settings.defaultRatio).trimEnd('0').trimEnd('.')
      )
    }
  var selectedTheme by remember(settings.selectedTheme) { mutableStateOf(settings.selectedTheme) }
  var notificationsEnabled by
    remember(settings.notificationsEnabled) { mutableStateOf(settings.notificationsEnabled) }
  var instantOrderMode by
    remember(settings.instantOrderMode) { mutableStateOf(settings.instantOrderMode) }

  val context = LocalContext.current
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      notificationsEnabled = granted
    }

  val isLight = isCurrentThemeLight()
  val backInteraction = remember { MutableInteractionSource() }
  val tradingColors = LocalTradingColors.current
  val fieldColors =
    OutlinedTextFieldDefaults.colors(
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      unfocusedBorderColor = tradingColors.subtleBorder.copy(alpha = 0.55f),
      focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
      unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f),
      focusedTextColor = MaterialTheme.colorScheme.onSurface,
      unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
      focusedLabelColor = MaterialTheme.colorScheme.primary,
      unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
      cursorColor = MaterialTheme.colorScheme.primary,
    )

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      CenterAlignedTopAppBar(
        title = {
          Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.titleLarge,
          )
        },
        navigationIcon = {
          Surface(
            shape = CircleShape,
            color = androidx.compose.ui.graphics.Color.Transparent,
            border =
              BorderStroke(
                1.dp,
                bentoBorderGradient(tradingColors.subtleBorder, MaterialTheme.colorScheme.primary, accentAlpha = 0.30f, isLight = isLight),
              ),
            modifier =
              Modifier.padding(start = 12.dp)
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .springPressScale(backInteraction, pressedScale = 0.92f)
                .clip(CircleShape)
                .background(
                  bentoPillGradient(
                    container = MaterialTheme.colorScheme.surface,
                    accent = MaterialTheme.colorScheme.primary,
                    startAlpha = 0.14f,
                    endAlpha = 0.03f,
                    glassOpacity = if (isLight) 0.92f else 0.78f,
                  ),
                )
                .liquidGlassSheen(isLight)
                .clickable(interactionSource = backInteraction, indication = null, onClick = onNavigateBack)
                .testTag("settings_back_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back_desc),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        },
        colors =
          TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
          ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .ambientGlassBackdrop(
            primaryOrb = MaterialTheme.colorScheme.primary,
            secondaryOrb = tradingColors.profit,
            isLight = isLight,
          )
          .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 600.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // API Credentials Card
        Surface(
          shape = RoundedCornerShape(30.dp),
          color = Color.Transparent,
          border =
            BorderStroke(
              1.2.dp,
              bentoBorderGradient(tradingColors.subtleBorder, MaterialTheme.colorScheme.primary, accentAlpha = 0.60f, isLight = isLight),
            ),
          modifier =
            Modifier.fillMaxWidth()
              .liquidGlassCard(
                shape = RoundedCornerShape(30.dp),
                surface = MaterialTheme.colorScheme.surface,
                accent = MaterialTheme.colorScheme.primary,
                isLight = isLight,
                topAlpha = 0.20f,
                midAlpha = 0.06f,
              ),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = stringResource(R.string.api_credentials_section),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            Text(
              text = "SimpleFX → Settings → API Keys",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
              value = apiKeyId,
              onValueChange = { apiKeyId = it },
              label = { Text(stringResource(R.string.api_key_id_label)) },
              singleLine = true,
              shape = RoundedCornerShape(22.dp),
              colors = fieldColors,
              textStyle = MonoNumericStyle,
              modifier = Modifier.fillMaxWidth().testTag("api_key_id_input"),
            )

            OutlinedTextField(
              value = apiSecret,
              onValueChange = { apiSecret = it },
              label = { Text(stringResource(R.string.api_secret_label)) },
              singleLine = true,
              visualTransformation =
                if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(
                  onClick = { showSecret = !showSecret },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector =
                      if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = "Mostrar u ocultar secreto",
                  )
                }
              },
              shape = RoundedCornerShape(22.dp),
              colors = fieldColors,
              textStyle = MonoNumericStyle,
              modifier = Modifier.fillMaxWidth().testTag("api_secret_input"),
            )
          }
        }

        // Trading Defaults Card
        Surface(
          shape = RoundedCornerShape(30.dp),
          color = Color.Transparent,
          border =
            BorderStroke(
              1.2.dp,
              bentoBorderGradient(tradingColors.subtleBorder, MaterialTheme.colorScheme.primary, accentAlpha = 0.60f, isLight = isLight),
            ),
          modifier =
            Modifier.fillMaxWidth()
              .liquidGlassCard(
                shape = RoundedCornerShape(30.dp),
                surface = MaterialTheme.colorScheme.surface,
                accent = MaterialTheme.colorScheme.primary,
                isLight = isLight,
                topAlpha = 0.20f,
                midAlpha = 0.06f,
              ),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = stringResource(R.string.trading_defaults_section),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              OutlinedTextField(
                value = lotText,
                onValueChange = { lotText = it.replace(',', '.') },
                label = { Text(stringResource(R.string.default_lot_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(22.dp),
                colors = fieldColors,
                textStyle = MonoNumericStyle,
                modifier = Modifier.weight(1f).testTag("default_lot_input"),
              )

              OutlinedTextField(
                value = ratioText,
                onValueChange = { ratioText = it.replace(',', '.') },
                label = { Text(stringResource(R.string.default_ratio_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(22.dp),
                colors = fieldColors,
                textStyle = MonoNumericStyle,
                modifier = Modifier.weight(1f).testTag("default_ratio_input"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = stringResource(R.string.instant_mode_label),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.instant_mode_desc),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Switch(
                checked = instantOrderMode,
                onCheckedChange = { instantOrderMode = it },
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = tradingColors.subtleBorder.copy(alpha = 0.6f),
                  ),
                modifier = Modifier.testTag("instant_mode_switch"),
              )
            }
          }
        }

        // Reliable SL & TP Notifications Card
        Surface(
          shape = RoundedCornerShape(30.dp),
          color = Color.Transparent,
          border =
            BorderStroke(
              1.2.dp,
              bentoBorderGradient(tradingColors.subtleBorder, tradingColors.profit, accentAlpha = 0.58f, isLight = isLight),
            ),
          modifier =
            Modifier.fillMaxWidth()
              .liquidGlassCard(
                shape = RoundedCornerShape(30.dp),
                surface = MaterialTheme.colorScheme.surface,
                accent = tradingColors.profit,
                isLight = isLight,
                topAlpha = 0.20f,
                midAlpha = 0.06f,
              ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier = Modifier.weight(1f).padding(end = 12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = stringResource(R.string.notifications_section),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Text(
                text =
                  "Alertas automáticas al tocar SL o TP 1:1. En +0.02 L permite elegir cierre automático o solo alerta para gestionar parciales.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Switch(
              checked = notificationsEnabled,
              onCheckedChange = { checked ->
                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  val granted =
                    ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                  if (!granted) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    notificationsEnabled = true
                  }
                } else {
                  notificationsEnabled = checked
                }
              },
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                  checkedTrackColor = MaterialTheme.colorScheme.primary,
                  uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                  uncheckedBorderColor = tradingColors.subtleBorder.copy(alpha = 0.6f),
                ),
              modifier = Modifier.testTag("notifications_switch"),
            )
          }
        }

        // Theme Selector Card (All 18 Themes)
        Surface(
          shape = RoundedCornerShape(30.dp),
          color = Color.Transparent,
          border =
            BorderStroke(
              1.2.dp,
              bentoBorderGradient(tradingColors.subtleBorder, MaterialTheme.colorScheme.secondary, accentAlpha = 0.60f, isLight = isLight),
            ),
          modifier =
            Modifier.fillMaxWidth()
              .liquidGlassCard(
                shape = RoundedCornerShape(30.dp),
                surface = MaterialTheme.colorScheme.surface,
                accent = MaterialTheme.colorScheme.secondary,
                isLight = isLight,
                topAlpha = 0.20f,
                midAlpha = 0.06f,
              ),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = stringResource(R.string.theme_section),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            Text(
              text =
                "Colores dinámicos de Android (Material You) adaptados automáticamente a tu fondo de pantalla.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val hapticsTheme = androidx.compose.ui.platform.LocalHapticFeedback.current
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              AppThemeId.entries.forEach { theme ->
                val isSelected = theme == selectedTheme
                val chipInteraction = remember { MutableInteractionSource() }
                Surface(
                  shape = CircleShape,
                  color =
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else androidx.compose.ui.graphics.Color.Transparent,
                  border =
                    BorderStroke(
                      width = 1.dp,
                      brush =
                        bentoBorderGradient(
                          baseBorder = tradingColors.subtleBorder,
                          accent = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                          accentAlpha = if (isSelected) 0.65f else 0.30f,
                          isLight = isLight,
                        ),
                    ),
                  modifier =
                    Modifier.weight(1f)
                      .heightIn(min = 52.dp)
                      .springPressScale(chipInteraction, pressedScale = 0.95f)
                      .clip(CircleShape)
                      .then(
                        if (!isSelected) {
                          Modifier.background(
                            bentoPillGradient(
                              container = MaterialTheme.colorScheme.surfaceVariant,
                              accent = MaterialTheme.colorScheme.primary,
                              startAlpha = 0.14f,
                              endAlpha = 0.03f,
                              glassOpacity = if (isLight) 0.88f else 0.72f,
                            ),
                          )
                        } else Modifier
                      )
                      .liquidGlassSheen(isLight && !isSelected)
                      .clickable(interactionSource = chipInteraction, indication = null) {
                        hapticsTheme.performHapticFeedback(
                          androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove,
                        )
                        selectedTheme = theme
                        viewModel.updateThemePreview(theme)
                      }
                      .testTag("theme_chip_${theme.key}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    Icon(
                      imageVector =
                        if (theme.isLight) Icons.Rounded.LightMode
                        else Icons.Rounded.DarkMode,
                      contentDescription = null,
                      tint =
                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(8.dp))
                    Text(
                      text = theme.displayName,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      color =
                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }
          }
        }

        val saveGradient =
          Brush.linearGradient(
            colors =
              listOf(
                lerp(MaterialTheme.colorScheme.primary, Color.White, 0.14f),
                MaterialTheme.colorScheme.primary,
                lerp(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, 0.38f),
              ),
          )
        Button(
          onClick = {
            val parsedLot =
              lotText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: UserSettings.DEFAULT_LOT_SIZE
            val parsedRatio =
              ratioText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: UserSettings.DEFAULT_RATIO
            viewModel.saveSettings(
              apiKeyId = apiKeyId,
              apiSecret = apiSecret,
              defaultLotSize = parsedLot,
              defaultRatio = parsedRatio,
              selectedTheme = selectedTheme,
              notificationsEnabled = notificationsEnabled,
              instantOrderMode = instantOrderMode,
            )
            onNavigateBack()
          },
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color.Transparent,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 58.dp)
              .shadow(
                elevation = if (isLight) 10.dp else 18.dp,
                shape = CircleShape,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.52f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.52f),
              )
              .drawBehind {
                drawRoundRect(
                  brush = saveGradient,
                  cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                )
              }
              .clip(CircleShape)
              .specularSweep(enabled = true, isLight = isLight, durationMillis = 3800)
              .liquidGlassSheen(isLight = isLight)
              .testTag("save_settings_button"),
        ) {
          Text(
            text = stringResource(R.string.save_settings_cta),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
          )
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}
