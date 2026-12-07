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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.example.ui.screens.PositionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TradeScreen
import com.example.ui.theme.LocalTradingColors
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

      SimpleFxTheme(themeId = uiState.settings.selectedTheme) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background,
        ) {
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
  val tradingColors = LocalTradingColors.current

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

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = {
      SnackbarHost(hostState = snackbarHostState) { data ->
        androidx.compose.material3.Snackbar(
          snackbarData = data,
          shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = MaterialTheme.colorScheme.onSurface,
          actionColor = MaterialTheme.colorScheme.primary,
        )
      }
    },
    bottomBar = {
      Column {
        HorizontalDivider(
          thickness = 1.dp,
          color = tradingColors.subtleBorder.copy(alpha = 0.35f),
        )
        NavigationBar(
          containerColor = MaterialTheme.colorScheme.surface,
          contentColor = MaterialTheme.colorScheme.onSurface,
          tonalElevation = 0.dp,
        ) {
          NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            icon = {
              Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = stringResource(R.string.tab_trade),
              )
            },
            label = {
              Text(
                text = stringResource(R.string.tab_trade),
                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
              )
            },
            colors =
              NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            modifier = Modifier.testTag("nav_tab_trade"),
          )

          NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            icon = {
              val openCount = uiState.openPositions.size
              BadgedBox(
                badge = {
                  if (openCount > 0) {
                    Badge(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                      Text(openCount.toString())
                    }
                  }
                }
              ) {
                Icon(
                  imageVector = Icons.Rounded.CandlestickChart,
                  contentDescription = stringResource(R.string.tab_positions),
                )
              }
            },
            label = {
              Text(
                text = stringResource(R.string.tab_positions),
                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
              )
            },
            colors =
              NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            modifier = Modifier.testTag("nav_tab_positions"),
          )
        }
      }
    },
  ) { innerPadding ->
    if (selectedTab == 0) {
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
}
