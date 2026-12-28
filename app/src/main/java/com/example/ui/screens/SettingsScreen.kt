package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.AppThemeId
import com.example.domain.model.UserSettings
import com.example.ui.TradingViewModel
import com.example.update.AppUpdateState
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosSquircleIconButton
import com.example.ui.components.ambientGlassBackdrop
import com.example.ui.components.bentoBorderGradient
import com.example.ui.components.isCurrentThemeLight
import com.example.ui.components.liquidGlassCard
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoNumericStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
  val haptics = LocalHapticFeedback.current
  val updateState by viewModel.updateController.state.collectAsStateWithLifecycle()
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      notificationsEnabled = granted
    }

  val isLight = isCurrentThemeLight()
  val tradingColors = LocalTradingColors.current
  val fieldColors =
    OutlinedTextFieldDefaults.colors(
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      unfocusedBorderColor = tradingColors.subtleBorder.copy(alpha = 0.35f),
      focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isLight) 0.42f else 0.55f),
      unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isLight) 0.30f else 0.42f),
      focusedTextColor = MaterialTheme.colorScheme.onSurface,
      unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
      focusedLabelColor = MaterialTheme.colorScheme.primary,
      unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
      cursorColor = MaterialTheme.colorScheme.primary,
    )
  val switchColors =
    SwitchDefaults.colors(
      checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
      checkedTrackColor = MaterialTheme.colorScheme.primary,
      uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
      uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
      uncheckedBorderColor = tradingColors.subtleBorder.copy(alpha = 0.45f),
    )

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      CenterAlignedTopAppBar(
        title = {
          Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
        },
        navigationIcon = {
          IosSquircleIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.back_desc),
            onClick = onNavigateBack,
            modifier = Modifier.padding(start = 8.dp).testTag("settings_back_button"),
          )
        },
        colors =
          TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color.Transparent,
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        // Section 1: API Credentials (iOS Inset Grouped)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          IosSectionHeader(
            icon = Icons.Rounded.Key,
            title = stringResource(R.string.api_credentials_section),
          )
          IosGroupedCard(accent = MaterialTheme.colorScheme.primary, isLight = isLight) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
                shape = RoundedCornerShape(14.dp),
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
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                textStyle = MonoNumericStyle,
                modifier = Modifier.fillMaxWidth().testTag("api_secret_input"),
              )
            }
          }
        }

        // Section 2: Trading Defaults (iOS Inset Grouped)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          IosSectionHeader(
            icon = Icons.Rounded.Tune,
            title = stringResource(R.string.trading_defaults_section),
          )
          IosGroupedCard(accent = MaterialTheme.colorScheme.primary, isLight = isLight) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                OutlinedTextField(
                  value = lotText,
                  onValueChange = { lotText = it.replace(',', '.') },
                  label = { Text(stringResource(R.string.default_lot_label)) },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  shape = RoundedCornerShape(14.dp),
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
                  shape = RoundedCornerShape(14.dp),
                  colors = fieldColors,
                  textStyle = MonoNumericStyle,
                  modifier = Modifier.weight(1f).testTag("default_ratio_input"),
                )
              }

              IosHairlineDivider(startIndent = 16.dp)

              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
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
                    fontWeight = FontWeight.Medium,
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
                  colors = switchColors,
                  modifier = Modifier.testTag("instant_mode_switch"),
                )
              }
            }
          }
        }

        // Section 3: Notifications (iOS Inset Grouped)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          IosSectionHeader(
            icon = Icons.Rounded.NotificationsActive,
            title = stringResource(R.string.notifications_section),
          )
          IosGroupedCard(accent = tradingColors.profit, isLight = isLight) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  "Alertas automáticas al tocar SL o TP 1:1. En +0.02 L permite elegir cierre automático o solo alerta para gestionar parciales.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
              )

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
                colors = switchColors,
                modifier = Modifier.testTag("notifications_switch"),
              )
            }
          }
        }

        // Section 4: Appearance (iOS Segmented Control for Light / Dark Material You)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          IosSectionHeader(
            icon = Icons.Rounded.Palette,
            title = stringResource(R.string.theme_section),
          )
          IosGroupedCard(accent = MaterialTheme.colorScheme.secondary, isLight = isLight) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text =
                  "Colores dinámicos de Android (Material You) adaptados automáticamente a tu fondo de pantalla.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              // Authentic iOS Segmented Control
              Surface(
                shape = RoundedCornerShape(16.dp),
                color =
                  if (isLight) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                border =
                  BorderStroke(
                    width = 0.75.dp,
                    color =
                      if (isLight) tradingColors.subtleBorder.copy(alpha = 0.30f)
                      else Color.White.copy(alpha = 0.06f),
                  ),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(4.dp),
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  AppThemeId.entries.forEach { theme ->
                    val isSelected = theme == selectedTheme
                    val chipInteraction = remember { MutableInteractionSource() }
                    val targetBg =
                      when {
                        isSelected && isLight -> MaterialTheme.colorScheme.surface
                        isSelected && !isLight -> Color(0xFF343843)
                        else -> Color.Transparent
                      }
                    val bg by
                      animateColorAsState(
                        targetValue = targetBg,
                        animationSpec =
                          spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                          ),
                        label = "theme_seg_bg",
                      )
                    val fg by
                      animateColorAsState(
                        targetValue =
                          if (isSelected) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "theme_seg_fg",
                      )

                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = bg,
                      border =
                        if (isSelected) {
                          BorderStroke(
                            width = 0.75.dp,
                            color =
                              if (isLight) Color.Black.copy(alpha = 0.06f)
                              else Color.White.copy(alpha = 0.12f),
                          )
                        } else null,
                      shadowElevation = if (isSelected && isLight) 1.5.dp else 0.dp,
                      modifier =
                        Modifier.weight(1f)
                          .heightIn(min = 48.dp)
                          .springPressScale(chipInteraction, pressedScale = 0.96f)
                          .clip(RoundedCornerShape(12.dp))
                          .clickable(interactionSource = chipInteraction, indication = null) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedTheme = theme
                            viewModel.updateThemePreview(theme)
                          }
                          .testTag("theme_chip_${theme.key}"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                      ) {
                        Icon(
                          imageVector =
                            if (theme.isLight) Icons.Rounded.LightMode
                            else Icons.Rounded.DarkMode,
                          contentDescription = null,
                          tint = fg,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                          text = theme.displayName,
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                          color = if (isSelected) MaterialTheme.colorScheme.onSurface else fg,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Section 5: In-app Updates (GitHub Releases)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          IosSectionHeader(
            icon = Icons.Rounded.SystemUpdate,
            title = "Actualizaciones",
          )
          IosGroupedCard(accent = MaterialTheme.colorScheme.primary, isLight = isLight) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "Versión actual: v${BuildConfig.VERSION_NAME}",
                  style = MonoNumericStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onSurface,
                )
                val statusText =
                  when (val st = updateState) {
                    is AppUpdateState.Checking -> "Buscando en GitHub Releases…"
                    is AppUpdateState.UpToDate -> "Tienes la última versión instalada."
                    is AppUpdateState.Available -> "Disponible ${st.release.tagName} (${st.release.sizeMegabytesLabel})."
                    is AppUpdateState.Downloading -> "Descargando ${st.release.tagName}…"
                    is AppUpdateState.ReadyToInstall -> "Lista para instalar ${st.release.tagName}."
                    is AppUpdateState.Error -> st.message
                    AppUpdateState.Idle -> "Distribución directa vía GitHub Releases."
                  }
                val statusColor =
                  when (updateState) {
                    is AppUpdateState.Available, is AppUpdateState.ReadyToInstall -> tradingColors.profit
                    is AppUpdateState.Error -> tradingColors.loss
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  }
                Text(
                  text = statusText,
                  style = MaterialTheme.typography.bodySmall,
                  color = statusColor,
                )
              }

              val st = updateState
              val isChecking = st is AppUpdateState.Checking
              Button(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  when (st) {
                    is AppUpdateState.Available,
                    is AppUpdateState.Downloading,
                    is AppUpdateState.ReadyToInstall,
                    -> viewModel.updateController.openDialog()
                    else -> viewModel.updateController.checkManually()
                  }
                },
                enabled = !isChecking,
                shape = RoundedCornerShape(14.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    contentColor = MaterialTheme.colorScheme.primary,
                  ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("check_updates_button"),
              ) {
                if (isChecking) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Buscando actualizaciones…",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                } else {
                  Text(
                    text =
                      when (st) {
                        is AppUpdateState.Available -> "Ver actualización ${st.release.tagName}"
                        is AppUpdateState.ReadyToInstall -> "Instalar ${st.release.tagName}"
                        is AppUpdateState.Downloading -> "Ver progreso de descarga"
                        else -> "Buscar actualizaciones"
                      },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }

        // Solid iOS prominent Save button
        val saveInteraction = remember { MutableInteractionSource() }
        Button(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
          interactionSource = saveInteraction,
          shape = RoundedCornerShape(18.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 54.dp)
              .springPressScale(saveInteraction, pressedScale = 0.97f)
              .testTag("save_settings_button"),
        ) {
          Text(
            text = stringResource(R.string.save_settings_cta),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))
      }
    }
  }
}

@Composable
private fun IosSectionHeader(
  icon: ImageVector,
  title: String,
) {
  Row(
    modifier = Modifier.padding(horizontal = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(14.dp),
    )
    Text(
      text = title.uppercase(Locale.getDefault()),
      style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = FontWeight.Medium,
    )
  }
}

@Composable
private fun IosGroupedCard(
  accent: Color,
  isLight: Boolean,
  content: @Composable () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val shape = RoundedCornerShape(22.dp)
  Surface(
    shape = shape,
    color = Color.Transparent,
    border =
      BorderStroke(
        width = 0.75.dp,
        brush = bentoBorderGradient(tradingColors.subtleBorder, accent, accentAlpha = 0.22f, isLight = isLight),
      ),
    modifier =
      Modifier.fillMaxWidth()
        .liquidGlassCard(
          shape = shape,
          surface = MaterialTheme.colorScheme.surface,
          accent = accent,
          isLight = isLight,
          topAlpha = 0.06f,
          midAlpha = 0.02f,
        ),
  ) {
    content()
  }
}
