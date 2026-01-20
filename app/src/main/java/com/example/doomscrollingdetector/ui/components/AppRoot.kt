package com.example.doomscrollingdetector.ui.components

import NotificationsScreen
import NotificationsVmFactory
import SettingsScreen
import SettingsViewModel
import android.view.View
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.doomscrollingdetector.data.repository.DashboardRepository
import com.example.doomscrollingdetector.domain.AppPhaseManager
import com.example.doomscrollingdetector.pages.DashboardDetection
import com.example.doomscrollingdetector.pages.DashboardWarmup
import com.example.doomscrollingdetector.ui.screens.InsightsScreen
import com.example.doomscrollingdetector.data.repository.InsightsRepository
import com.example.doomscrollingdetector.data.viewmodel.NotificationsViewModel
import com.example.doomscrollingdetector.data.viewmodel.SettingsViewModelFactory
import com.example.doomscrollingdetector.data.viewmodel.ThresholdsViewModel
import com.example.doomscrollingdetector.data.viewmodel.ThresholdsViewModelFactory
import com.example.doomscrollingdetector.utils.DashboardUiState

private enum class Tab { DASHBOARD, INSIGHTS, NOTIFICATIONS, SETTINGS }

private fun tabFromString(value: String?): Tab = when (value) {
  "INSIGHTS" -> Tab.INSIGHTS
  "NOTIFICATIONS" -> Tab.NOTIFICATIONS
  "SETTINGS" -> Tab.SETTINGS
  else -> Tab.DASHBOARD
}

@Composable
fun AppRoot(initialTab: String? = null) {
  val ctx = LocalContext.current
  val phaseManager = remember { AppPhaseManager(ctx) }
  val phase = phaseManager.currentPhase()
  val owner = LocalViewModelStoreOwner.current
    ?: error("No ViewModelStoreOwner was provided")
  val thresholdsViewModel = remember(owner) {
    ViewModelProvider(owner, ThresholdsViewModelFactory(ctx))[ThresholdsViewModel::class.java]
  }
  val settingsViewModel = remember(owner) {
    ViewModelProvider(owner, SettingsViewModelFactory(ctx))[SettingsViewModel::class.java]
  }
  val notificationsVm: NotificationsViewModel = viewModel(
    factory = NotificationsVmFactory(ctx)
  )


  var tab by remember { mutableStateOf(tabFromString(initialTab)) }

  val insightsEnabled = (phase == AppPhaseManager.Phase.DETECTION)

  // se sei in warmup e per qualche motivo vai su Insights, riportati su Dashboard
  LaunchedEffect(phase) {
    if (!insightsEnabled && tab == Tab.INSIGHTS) tab = Tab.DASHBOARD
  }

  LaunchedEffect(initialTab) {
    val target = tabFromString(initialTab)
    if (target != Tab.DASHBOARD) tab = target
  }

  val dashboardState by produceState<DashboardUiState?>(initialValue = null, phase) {
    if (phase == AppPhaseManager.Phase.DETECTION) {
      value = DashboardRepository(ctx).buildUiState()
    }
  }

  Scaffold(
    bottomBar = {
      NavigationBar {
        NavigationBarItem(
          selected = tab == Tab.DASHBOARD,
          onClick = { tab = Tab.DASHBOARD },
          icon = { Icon(Icons.Filled.Home, null) },
          label = { Text("Dashboard") }
        )

        NavigationBarItem(
          selected = tab == Tab.INSIGHTS,
          onClick = { if (insightsEnabled) tab = Tab.INSIGHTS },
          enabled = insightsEnabled,
          icon = { Icon(Icons.Filled.BarChart, null) },
          label = { Text("Insights") }
        )

        NavigationBarItem(
          selected = tab == Tab.NOTIFICATIONS,
          onClick = { if (insightsEnabled) tab = Tab.NOTIFICATIONS },
          enabled = insightsEnabled,
          icon = { Icon(Icons.Filled.Notifications, null) },
          label = { Text("Notifications") }
        )

        NavigationBarItem(
          selected = tab == Tab.SETTINGS,
          onClick = { if (insightsEnabled) tab = Tab.SETTINGS },
          enabled = insightsEnabled,
          icon = { Icon(Icons.Filled.Settings, null) },
          label = { Text("Settings") }
        )
      }
    }
  ) { padding ->
    val modifier = Modifier.padding(padding)

    when (tab) {
      Tab.DASHBOARD -> {
        when (phase) {
          AppPhaseManager.Phase.WARMUP -> DashboardWarmup(phaseManager = phaseManager, modifier = modifier)
          AppPhaseManager.Phase.DETECTION -> dashboardState?.let { DashboardDetection(state = it, modifier = modifier, settingsViewModel = settingsViewModel) }
        }
      }

      Tab.INSIGHTS -> {
        // ATTENZIONE: qui carichi la sessione DOOM salvata
        InsightsScreen(
          repo = remember { InsightsRepository(ctx) },
          onBack = { tab = Tab.DASHBOARD }
        )
      }

      Tab.NOTIFICATIONS -> { NotificationsScreen(vm = notificationsVm) }

      Tab.SETTINGS -> { SettingsScreen(
        thresholdViewModel = thresholdsViewModel,
        settingsViewModel = settingsViewModel
      ) }
    }
  }
}
