package com.example.update

import android.app.Application
import android.content.Context
import com.example.BuildConfig
import com.example.data.repository.TradingRepository
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppUpdateController(
  private val application: Application,
  private val repository: TradingRepository,
  private val scope: CoroutineScope,
) {
  val currentVersion: String = BuildConfig.VERSION_NAME

  private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
  val state: StateFlow<AppUpdateState> = _state.asStateFlow()

  private val _showDialog = MutableStateFlow(false)
  val showDialog: StateFlow<Boolean> = _showDialog.asStateFlow()

  private var checkJob: Job? = null
  private var downloadJob: Job? = null
  private var waitingForInstallPermission = false

  fun checkAutomaticallyIfDue() {
    if (AppUpdater.isRunningUnderRobolectric()) return
    if (checkJob?.isActive == true || downloadJob?.isActive == true) return

    checkJob =
      scope.launch {
        val lastCheck = runCatching { repository.getLastUpdateCheckMillis() }.getOrDefault(0L)
        val now = System.currentTimeMillis()
        if (now - lastCheck < AppUpdater.CHECK_COOLDOWN_MS) return@launch

        runCatching { repository.setLastUpdateCheckMillis(now) }
        val release = runCatching { AppUpdater.checkForUpdate(currentVersion) }.getOrNull()
        if (release != null) {
          _state.value =
            AppUpdateState.Available(
              release = release,
              currentVersion = currentVersion,
              bannerDismissed = false,
            )
        }
      }
  }

  fun checkManually() {
    if (downloadJob?.isActive == true) {
      _showDialog.value = true
      return
    }
    checkJob?.cancel()
    checkJob =
      scope.launch {
        _state.value = AppUpdateState.Checking
        val now = System.currentTimeMillis()
        runCatching { repository.setLastUpdateCheckMillis(now) }

        runCatching { AppUpdater.checkForUpdate(currentVersion) }
          .onSuccess { release ->
            if (release != null) {
              _state.value =
                AppUpdateState.Available(
                  release = release,
                  currentVersion = currentVersion,
                  bannerDismissed = false,
                )
              _showDialog.value = true
            } else {
              _state.value = AppUpdateState.UpToDate(currentVersion)
            }
          }
          .onFailure { err ->
            _state.value =
              AppUpdateState.Error(
                message = err.localizedMessage ?: "No se pudo consultar GitHub Releases.",
              )
          }
      }
  }

  fun openDialog() {
    _showDialog.value = true
  }

  fun dismissDialog() {
    _showDialog.value = false
  }

  fun dismissBanner() {
    val current = _state.value
    if (current is AppUpdateState.Available) {
      _state.value = current.copy(bannerDismissed = true)
    }
  }

  fun startDownload(release: ReleaseInfo) {
    if (downloadJob?.isActive == true) return
    _showDialog.value = true
    waitingForInstallPermission = false

    downloadJob =
      scope.launch {
        _state.value =
          AppUpdateState.Downloading(
            release = release,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes,
            progress = null,
          )

        try {
          val apkFile =
            AppUpdater.downloadApk(
              context = application,
              release = release,
              currentVersion = currentVersion,
              onProgress = { downloaded, total, progress ->
                _state.value =
                  AppUpdateState.Downloading(
                    release = release,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    progress = progress,
                  )
              },
            )
          val canInstall = AppUpdater.canInstallPackages(application)
          _state.value =
            AppUpdateState.ReadyToInstall(
              release = release,
              apkFile = apkFile,
              needsPermission = !canInstall,
            )
          if (canInstall) {
            AppUpdater.launchApkInstaller(application, apkFile).onFailure { err ->
              _state.value =
                AppUpdateState.Error(
                  message = err.localizedMessage ?: "No se pudo abrir el instalador.",
                  release = release,
                )
            }
          }
        } catch (_: CancellationException) {
          AppUpdater.cleanOldUpdates(File(application.cacheDir, AppUpdater.UPDATES_SUBDIR))
          _state.value =
            AppUpdateState.Available(
              release = release,
              currentVersion = currentVersion,
              bannerDismissed = false,
            )
        } catch (e: Exception) {
          _state.value =
            AppUpdateState.Error(
              message = e.localizedMessage ?: "Error al descargar la actualización.",
              release = release,
            )
        }
      }
  }

  fun cancelDownload() {
    downloadJob?.cancel()
  }

  fun installOrRequestPermission(context: Context) {
    val current = _state.value as? AppUpdateState.ReadyToInstall ?: return
    if (AppUpdater.canInstallPackages(context)) {
      waitingForInstallPermission = false
      _state.value = current.copy(needsPermission = false)
      AppUpdater.launchApkInstaller(context, current.apkFile).onFailure { err ->
        _state.value =
          AppUpdateState.Error(
            message = err.localizedMessage ?: "No se pudo iniciar la instalación.",
            release = current.release,
          )
      }
    } else {
      waitingForInstallPermission = true
      _state.value = current.copy(needsPermission = true)
      runCatching {
        context.startActivity(AppUpdater.buildManageUnknownSourcesIntent(context))
      }.onFailure { err ->
        _state.value =
          AppUpdateState.Error(
            message = err.localizedMessage ?: "Abre Ajustes para permitir instalar apps desconocidas.",
            release = current.release,
          )
      }
    }
  }

  fun onActivityResumed(context: Context) {
    val current = _state.value as? AppUpdateState.ReadyToInstall ?: return
    val granted = AppUpdater.canInstallPackages(context)
    if (granted && (current.needsPermission || waitingForInstallPermission)) {
      waitingForInstallPermission = false
      _state.value = current.copy(needsPermission = false)
      AppUpdater.launchApkInstaller(context, current.apkFile).onFailure { err ->
        _state.value =
          AppUpdateState.Error(
            message = err.localizedMessage ?: "No se pudo iniciar la instalación.",
            release = current.release,
          )
      }
    } else if (!granted && !current.needsPermission) {
      _state.value = current.copy(needsPermission = true)
    }
  }

  fun openReleaseInGitHub(context: Context, release: ReleaseInfo?) {
    AppUpdater.openReleasePageInBrowser(
      context = context,
      rawUrl = release?.htmlUrl ?: AppUpdater.RELEASES_PAGE_URL,
    )
  }
}
