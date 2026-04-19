package com.rexb.barcodelookup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rexb.barcodelookup.ui.screens.ManualSearchScreen
import com.rexb.barcodelookup.ui.screens.ResultsScreen
import com.rexb.barcodelookup.ui.screens.ScannerScreen
import com.rexb.barcodelookup.ui.screens.SettingsScreen
import com.rexb.barcodelookup.ui.theme.BarcodeLookupTheme
import com.rexb.barcodelookup.viewmodel.ScannerViewModel
import com.rexb.barcodelookup.viewmodel.SearchViewModel
import com.rexb.barcodelookup.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BarcodeLookupTheme {
                MediaLookupApp()
            }
        }
    }
}

@Composable
fun MediaLookupApp() {
    val navController = rememberNavController()

    // Shared ViewModels (scoped to activity for state persistence across navigation)
    val scannerViewModel: ScannerViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()
    val searchViewModel: SearchViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = "scanner"
    ) {
        composable("scanner") {
            ScannerScreen(
                viewModel = scannerViewModel,
                onNavigateToResults = {
                    navController.navigate("results") {
                        launchSingleTop = true
                    }
                },
                onNavigateToSearch = {
                    navController.navigate("search")
                },
                onNavigateToSettings = {
                    navController.navigate("settings")
                }
            )
        }

        composable("results") {
            ResultsScreen(
                viewModel = scannerViewModel,
                onScanAgain = {
                    navController.popBackStack("scanner", inclusive = false)
                },
                onNavigateBack = {
                    scannerViewModel.resetScanner()
                    navController.popBackStack("scanner", inclusive = false)
                }
            )
        }

        composable("search") {
            ManualSearchScreen(
                viewModel = searchViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("settings") {
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = {
                    scannerViewModel.refreshDataState()
                    navController.popBackStack()
                },
                onSyncComplete = {
                    scannerViewModel.refreshDataState()
                }
            )
        }
    }
}
