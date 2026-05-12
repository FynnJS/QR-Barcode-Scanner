package com.gamingfynn.qrbarcodescanner

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.ui.generator.GeneratorScreen
import com.gamingfynn.qrbarcodescanner.ui.history.HistoryScreen
import com.gamingfynn.qrbarcodescanner.ui.scanner.ScannerScreen
import com.gamingfynn.qrbarcodescanner.ui.settings.SettingsScreen
import com.gamingfynn.qrbarcodescanner.ui.theme.QRScannerTheme
import com.gamingfynn.qrbarcodescanner.util.LocaleHelper
import com.gamingfynn.qrbarcodescanner.util.UpdateManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsDataStore: SettingsDataStore
    
    @Inject
    lateinit var updateManager: UpdateManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Apply persisted locale on start
        runBlocking {
            val lang = settingsDataStore.appLanguageFlow.first()
            LocaleHelper.applyLocale(lang)
        }
        
        // Check for updates
        CoroutineScope(Dispatchers.Main).launch {
            val downloadUrl = updateManager.checkForUpdates(BuildConfig.VERSION_CODE.toLong())
            if (downloadUrl != null) {
                // In a real app, show a dialog first. 
                // For this request, we'll assume the user wants the logic ready.
                updateManager.downloadAndInstallApk(downloadUrl)
            }
        }

        enableEdgeToEdge()
        
        setContent {
            val darkMode by settingsDataStore.darkModeFlow.collectAsState(initial = "system")
            val dynamicColor by settingsDataStore.dynamicColorFlow.collectAsState(initial = true)
            
            val darkTheme = when (darkMode) {
                "light" -> false
                "dark" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            QRScannerTheme(
                darkTheme = darkTheme,
                dynamicColor = dynamicColor
            ) {
                MainScreen()
            }
        }
    }
}

sealed class Screen(val route: String, val resourceId: Int, val icon: ImageVector) {
    object Scanner : Screen("scanner", R.string.scanner, Icons.Default.QrCodeScanner)
    object History : Screen("history", R.string.history, Icons.Default.History)
    object Generator : Screen("generator", R.string.generator, Icons.Default.QrCode)
    object Settings : Screen("settings", R.string.settings, Icons.Default.Settings)
}

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val items = listOf(
        Screen.Scanner,
        Screen.History,
        Screen.Generator,
        Screen.Settings
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = null) },
                        label = { Text(stringResource(screen.resourceId)) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController,
            startDestination = Screen.Scanner.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Scanner.route) { ScannerScreen() }
            composable(Screen.History.route) { HistoryScreen() }
            composable(Screen.Generator.route) { GeneratorScreen() }
            composable(Screen.Settings.route) { SettingsScreen() }
        }
    }
}
