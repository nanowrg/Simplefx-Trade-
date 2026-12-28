package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.update.AppUpdateState
import com.example.update.ReleaseInfo
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoNumericStyle
import java.util.Locale

@Composable
fun FloatingUpdateBanner(
  state: AppUpdateState,
  onOpenDialog: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val releaseToShow: ReleaseInfo? =
    when (state) {
      is AppUpdateState.Available -> if (!state.bannerDismissed) state.release else null
      is AppUpdateState.ReadyToInstall -> state.release
      else -> null
    }
  val isReady = state is AppUpdateState.ReadyToInstall
  val isLight = isCurrentThemeLight()
  val tradingColors = LocalTradingColors.current
  val accent = if (isReady) tradingColors.profit else MaterialTheme.colorScheme.primary

  AnimatedVisibility(
    visible = releaseToShow != null,
    enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + slideInVertically { it / 2 },
    exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) + slideOutVertically { it / 2 },
    modifier = modifier,
  ) {
    releaseToShow?.let { release ->
      val interaction = remember { MutableInteractionSource() }
      Surface(
        shape = RoundedCornerShape(999.dp),
        color =
          if (isLight) MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
          else Color(0xFF1E222B).copy(alpha = 0.96f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.42f)),
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(
              elevation = if (isLight) 6.dp else 12.dp,
              shape = RoundedCornerShape(999.dp),
              ambientColor = Color.Black.copy(alpha = if (isLight) 0.12f else 0.42f),
              spotColor = Color.Black.copy(alpha = if (isLight) 0.14f else 0.46f),
            )
            .clip(RoundedCornerShape(999.dp))
            .springPressScale(interaction, pressedScale = 0.98f)
            .clickable(interactionSource = interaction, indication = null, onClick = onOpenDialog)
            .testTag("update_floating_banner"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(30.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isReady) Icons.Rounded.InstallMobile else Icons.Rounded.SystemUpdate,
              contentDescription = null,
              tint = accent,
              modifier = Modifier.size(16.dp),
            )
          }

          Spacer(modifier = Modifier.width(10.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                if (isReady) "Lista para instalar · ${release.tagName}"
                else "Nueva versión ${release.tagName}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                if (isReady) "Toca para iniciar la instalación"
                else "${release.sizeMegabytesLabel} · Toca para ver novedades",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("update_banner_dismiss_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Descartar aviso de actualización",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun AppUpdateDialog(
  state: AppUpdateState,
  currentVersion: String,
  onDownload: (ReleaseInfo) -> Unit,
  onCancelDownload: () -> Unit,
  onInstallOrPermission: () -> Unit,
  onOpenGitHub: (ReleaseInfo?) -> Unit,
  onDismiss: () -> Unit,
) {
  val release: ReleaseInfo? =
    when (state) {
      is AppUpdateState.Available -> state.release
      is AppUpdateState.Downloading -> state.release
      is AppUpdateState.ReadyToInstall -> state.release
      is AppUpdateState.Error -> state.release
      else -> null
    }

  val isLight = isCurrentThemeLight()
  val tradingColors = LocalTradingColors.current

  Dialog(
    onDismissRequest = {
      if (state !is AppUpdateState.Downloading) onDismiss()
    },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = if (isLight) MaterialTheme.colorScheme.surface else Color(0xFF1A1D24),
      border =
        BorderStroke(
          0.75.dp,
          if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f),
        ),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("app_update_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            val iconColor =
              when (state) {
                is AppUpdateState.ReadyToInstall -> tradingColors.profit
                is AppUpdateState.Error -> tradingColors.loss
                else -> MaterialTheme.colorScheme.primary
              }
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(iconColor.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector =
                  when (state) {
                    is AppUpdateState.ReadyToInstall -> Icons.Rounded.InstallMobile
                    is AppUpdateState.Error -> Icons.Rounded.ErrorOutline
                    is AppUpdateState.UpToDate -> Icons.Rounded.CheckCircle
                    else -> Icons.Rounded.SystemUpdate
                  },
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text =
                  when (state) {
                    is AppUpdateState.ReadyToInstall -> "Actualización lista"
                    is AppUpdateState.Downloading -> "Descargando versión"
                    is AppUpdateState.Error -> "No se pudo actualizar"
                    is AppUpdateState.UpToDate -> "App actualizada"
                    else -> "Actualización disponible"
                  },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (release != null) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Text(
                    text = "v$currentVersion",
                    style = MonoNumericStyle.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp),
                  )
                  Text(
                    text = release.tagName,
                    style = MonoNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                  )
                  if (release.apkSizeBytes > 0L) {
                    Text(
                      text = "· ${release.sizeMegabytesLabel}",
                      style = MonoNumericStyle.copy(fontSize = 11.5.sp),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }

          if (state !is AppUpdateState.Downloading) {
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("update_dialog_close_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Cerrar diálogo de actualización",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Release notes block
        if (release != null) {
          val notesText =
            release.releaseNotes.ifBlank { "Mejoras de estabilidad y rendimiento." }
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(min = 48.dp, max = 180.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                  if (isLight) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                  else Color.Black.copy(alpha = 0.24f)
                )
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
          ) {
            Text(
              text = notesText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // State-specific body
        when (state) {
          is AppUpdateState.Downloading -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              if (state.progress != null) {
                LinearProgressIndicator(
                  progress = { state.progress },
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(7.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .testTag("update_download_progress"),
                  color = MaterialTheme.colorScheme.primary,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                val dlMb = state.downloadedBytes / (1024.0 * 1024.0)
                val totMb = state.totalBytes / (1024.0 * 1024.0)
                val pct = (state.progress * 100f).toInt().coerceIn(0, 100)
                Text(
                  text = String.format(Locale.US, "%.1f / %.1f MB (%d%%)", dlMb, totMb, pct),
                  style = MonoNumericStyle.copy(fontSize = 11.5.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                LinearProgressIndicator(
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(7.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .testTag("update_download_progress"),
                  color = MaterialTheme.colorScheme.primary,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                val dlMb = state.downloadedBytes / (1024.0 * 1024.0)
                Text(
                  text = String.format(Locale.US, "Descargando… %.1f MB", dlMb),
                  style = MonoNumericStyle.copy(fontSize = 11.5.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          is AppUpdateState.ReadyToInstall -> {
            if (state.needsPermission) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(OrbAmberWarning.copy(alpha = 0.14f))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Security,
                  contentDescription = null,
                  tint = OrbAmberWarning,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text =
                    "Permite instalar apps desde esta fuente en Ajustes; al regresar se abrirá el instalador automáticamente.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }

          is AppUpdateState.Error -> {
            Text(
              text = state.message,
              style = MaterialTheme.typography.bodySmall,
              color = tradingColors.loss,
            )
          }

          else -> Unit
        }

        // Actions
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          when (state) {
            is AppUpdateState.Available -> {
              Button(
                onClick = { onDownload(state.release) },
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("update_download_button"),
              ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Descargar actualización", fontWeight = FontWeight.SemiBold)
              }
            }

            is AppUpdateState.Downloading -> {
              Button(
                onClick = onCancelDownload,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                  ),
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("update_cancel_button"),
              ) {
                Text("Cancelar descarga", fontWeight = FontWeight.Medium)
              }
            }

            is AppUpdateState.ReadyToInstall -> {
              Button(
                onClick = onInstallOrPermission,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = tradingColors.profit,
                    contentColor = Color.White,
                  ),
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("update_install_button"),
              ) {
                Icon(
                  imageVector = if (state.needsPermission) Icons.Rounded.Security else Icons.Rounded.InstallMobile,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (state.needsPermission) "Dar permiso e instalar" else "Instalar ahora",
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }

            is AppUpdateState.Error -> {
              if (state.release != null) {
                Button(
                  onClick = { onDownload(state.release) },
                  shape = RoundedCornerShape(15.dp),
                  modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("update_retry_button"),
                ) {
                  Text("Reintentar descarga", fontWeight = FontWeight.SemiBold)
                }
              }
            }

            else -> Unit
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = { onOpenGitHub(release) },
              modifier = Modifier.heightIn(min = 48.dp).testTag("update_open_github_button"),
            ) {
              Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Ver en GitHub", style = MaterialTheme.typography.labelLarge)
            }

            if (state !is AppUpdateState.Downloading) {
              TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("update_later_button"),
              ) {
                Text(
                  text = if (state is AppUpdateState.Available) "Más tarde" else "Cerrar",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}
