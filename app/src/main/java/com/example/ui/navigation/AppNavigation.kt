package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.StatusHeader
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RecordingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.Simulation3DScreen
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TechCyan
import com.example.viewmodel.RobotViewModel

enum class NavigationScreen(
    val titleAr: String,
    val titleEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("الرئيسية", "Dashboard", Icons.Filled.Home, Icons.Outlined.Home),
    CONTROL("التحكم", "Control", Icons.Filled.Tune, Icons.Outlined.Tune),
    SIMULATION("المحاكاة 3D", "3D Sim", Icons.Filled.ViewInAr, Icons.Outlined.ViewInAr),
    RECORDING("تسجيل الحركات", "Recording", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    SETTINGS("الإعدادات", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun MainAppContainer(
    viewModel: RobotViewModel = viewModel()
) {
    var currentScreen by remember { mutableStateOf(NavigationScreen.DASHBOARD) }
    val robotState by viewModel.robotState.collectAsState()

    // BackHandler: if on secondary screen, back returns to DASHBOARD
    BackHandler(enabled = currentScreen != NavigationScreen.DASHBOARD) {
        currentScreen = NavigationScreen.DASHBOARD
    }

    // Force Arabic RTL layout for authentic robotics dashboard localization
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            bottomBar = {
                NavigationBar(
                    containerColor = DarkSurface,
                    tonalElevation = 6.dp,
                    windowInsets = WindowInsets.navigationBars,
                    modifier = Modifier.border(1.dp, DarkBorder)
                ) {
                    NavigationScreen.entries.forEach { screen ->
                        val isSelected = currentScreen == screen
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { currentScreen = screen },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) screen.selectedIcon else screen.unselectedIcon,
                                    contentDescription = screen.titleAr,
                                    tint = if (isSelected) GoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            label = {
                                Text(
                                    text = screen.titleAr,
                                    fontSize = 10.sp,
                                    color = if (isSelected) GoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = GoldPrimary.copy(alpha = 0.2f),
                                selectedIconColor = GoldPrimary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedTextColor = GoldPrimary,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_tab_${screen.name.lowercase()}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(DarkBg)
            ) {
                // Persistent Top Status Header (Always shows mode, connection, E-STOP)
                StatusHeader(
                    robotState = robotState,
                    onToggleMode = { newMode -> viewModel.setOperatingMode(newMode) },
                    onEmergencyStop = { viewModel.triggerEmergencyStop() },
                    onClearEmergencyStop = { viewModel.clearEmergencyStop() }
                )

                // Active Screen Switcher
                Box(modifier = Modifier.weight(1f)) {
                    when (currentScreen) {
                        NavigationScreen.DASHBOARD -> DashboardScreen(
                            viewModel = viewModel,
                            onNavigateToControl = { currentScreen = NavigationScreen.CONTROL },
                            onNavigateToSimulation = { currentScreen = NavigationScreen.SIMULATION },
                            onNavigateToRecording = { currentScreen = NavigationScreen.RECORDING },
                            onNavigateToSettings = { currentScreen = NavigationScreen.SETTINGS }
                        )

                        NavigationScreen.CONTROL -> ControlScreen(
                            viewModel = viewModel
                        )

                        NavigationScreen.SIMULATION -> Simulation3DScreen(
                            viewModel = viewModel
                        )

                        NavigationScreen.RECORDING -> RecordingScreen(
                            viewModel = viewModel
                        )

                        NavigationScreen.SETTINGS -> SettingsScreen(
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}
