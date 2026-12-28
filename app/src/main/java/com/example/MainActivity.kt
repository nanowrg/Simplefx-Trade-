package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.OrderExecutionState
import com.example.domain.model.PositionActionState
import com.example.service.TradeNotificationHelper
import com.example.ui.TradingUiState
import com.example.ui.TradingViewModel
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.BentoFloatingBottomDock
import com.example.ui.components.FloatingUpdateBanner
import com.example.ui.screens.PositionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TradeScreen
import com.example.ui.theme.SimpleFxTheme

object AppRoutes {
  const val TRADE = "trade"
  const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
  private val deepLinkTabState = mutableIntStateOf(-1)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    handleNotificationIntent(intent)
    enableEdgeToEdge()
    setContent {
      val viewModel: TradingViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val updateState by viewModel.updateController.state.collectAsStateWithLifecycle()
      val showUpdateDialog by viewModel.updateController.showDialog.collectAsStateWithLifecycle()
      val context = LocalContext.current
      val lifecycleOwner = LocalLifecycleOwner.current

      DisposableEffect(lifecycleOwner, context) {
        val observer =
          LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
              viewModel.updateController.onActivityResumed(context)
            }
          }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      SimpleFxTheme(themeId = uiState.settings.selectedTheme) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background,
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            val navController = rememberNavController()
            NavHost(
              navController = navController,
              startDestination = AppRoutes.TRADE,
            ) {
              composable(AppRoutes.TRADE) {
                MainTabbedHost(
                  uiState = uiState,
                  viewModel = viewModel,
                  requestedTab = deepLinkTabState.intValue,
                  onConsumeRequestedTab = { deepLinkTabState.intValue = -1 },
                  onNavigateToSettings = { navController.navigate(AppRoutes.SETTINGS) },
                )
              }
              composable(AppRoutes.SETTINGS) {
                SettingsScreen(
                  settings = uiState.settings,
                  viewModel = viewModel,
                  onNavigateBack = { navController.popBackStack() },
                )
              }
            }

            if (showUpdateDialog) {
              AppUpdateDialog(
                state = updateState,
                currentVersion = viewModel.updateController.currentVersion,
                onDownload = viewModel.updateController::startDownload,
                onCancelDownload = viewModel.updateController::cancelDownload,
                onInstallOrPermission = { viewModel.updateController.installOrRequestPermission(context) },
                onOpenGitHub = { release -> viewModel.updateController.openReleaseInGitHub(context, release) },
                onDismiss = viewModel.updateController::dismissDialog,
              )
            }
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleNotificationIntent(intent)
  }

  private fun handleNotificationIntent(intent: Intent?) {
    val targetTab = intent?.getIntExtra(TradeNotificationHelper.EXTRA_OPEN_TAB, -1) ?: -1
    if (targetTab in 0..1) {
      deepLinkTabState.intValue = targetTab
    }
  }
}

@Composable
private fun MainTabbedHost(
  uiState: TradingUiState,
  viewModel: TradingViewModel,
  requestedTab: Int,
  onConsumeRequestedTab: () -> Unit,
  onNavigateToSettings: () -> Unit,
) {
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var hasAskedNotifPermission by rememberSaveable { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  LaunchedEffect(requestedTab) {
    if (requestedTab in 0..1) {
      selectedTab = requestedTab
      onConsumeRequestedTab()
    }
  }

  LaunchedEffect(uiState.settings.notificationsEnabled, hasAskedNotifPermission) {
    if (
      uiState.settings.notificationsEnabled &&
        !hasAskedNotifPermission &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      hasAskedNotifPermission = true
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  BackHandler(enabled = selectedTab != 0) {
    selectedTab = 0
  }

  LaunchedEffect(selectedTab) {
    viewModel.setActiveTab(selectedTab)
  }

  LaunchedEffect(uiState.orderExecutionState) {
    when (val state = uiState.orderExecutionState) {
      is OrderExecutionState.Success -> {
        snackbarHostState.showSnackbar(state.message)
        viewModel.clearOrderExecutionState()
      }
      is OrderExecutionState.Error -> {
        snackbarHostState.showSnackbar(
          message = state.message,
          duration = SnackbarDuration.Long,
        )
        viewModel.clearOrderExecutionState()
      }
      else -> Unit
    }
  }

  LaunchedEffect(uiState.positionActionState) {
    when (val state = uiState.positionActionState) {
      is PositionActionState.Success -> {
        snackbarHostState.showSnackbar(state.message)
        viewModel.clearPositionActionState()
      }
      is PositionActionState.Error -> {
        snackbarHostState.showSnackbar(
          message = state.message,
          duration = SnackbarDuration.Long,
        )
        viewModel.clearPositionActionState()
      }
      else -> Unit
    }
  }

  val updateState by viewModel.updateController.state.collectAsStateWithLifecycle()

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = {
      SnackbarHost(hostState = snackbarHostState) { data ->
        Snackbar(
          snackbarData = data,
          shape = RoundedCornerShape(22.dp),
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = MaterialTheme.colorScheme.onSurface,
          actionColor = MaterialTheme.colorScheme.primary,
        )
      }
    },
    bottomBar = {
      BentoFloatingBottomDock(
        selectedTab = selectedTab,
        openPositionsCount = uiState.openPositions.size,
        onSelectTab = { selectedTab = it },
      )
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize()) {
      AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
          val dir = if (targetState > initialState) 1 else -1
          (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
            slideInHorizontally(
              animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            ) { fullW -> dir * (fullW / 12) }) togetherWith
            (fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
              slideOutHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
              ) { fullW -> -dir * (fullW / 14) })
        },
        label = "tab_spring_transition",
      ) { tab ->
        if (tab == 0) {
          TradeScreen(
            uiState = uiState,
            viewModel = viewModel,
            contentPadding = innerPadding,
            onNavigateToSettings = onNavigateToSettings,
          )
        } else {
          PositionsScreen(
            uiState = uiState,
            viewModel = viewModel,
            contentPadding = innerPadding,
            onNavigateToSettings = onNavigateToSettings,
          )
        }
      }

      FloatingUpdateBanner(
        state = updateState,
        onOpenDialog = viewModel.updateController::openDialog,
        onDismiss = viewModel.updateController::dismissBanner,
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(bottom = innerPadding.calculateBottomPadding() + 6.dp),
      )
    }
  }
}
