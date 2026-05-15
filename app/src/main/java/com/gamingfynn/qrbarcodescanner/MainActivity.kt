package com.gamingfynn.qrbarcodescanner

import android.os.Bundle
import androidx.compose.animation.core.tween
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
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
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        
        lifecycleScope.launch {
            // Apply persisted locale on start only if it differs from current
            val lang = settingsDataStore.appLanguageFlow.first()
            if (LocaleHelper.getLocale() != lang) {
                LocaleHelper.applyLocale(lang)
            }
            
            // Check for updates
            viewModel.checkForUpdates(BuildConfig.VERSION_NAME)
        }
        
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
                MainScreen(viewModel)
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
fun MainScreen(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) {
        val intent = (context as? android.app.Activity)?.intent
        val data = intent?.data?.toString()
        if (data != null) {
            when {
                data.contains("scan") -> navController.navigate(Screen.Scanner.route)
                data.contains("generate") -> navController.navigate(Screen.Generator.route)
            }
        }
    }
    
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
                    val hasUpdate = screen is Screen.Settings && uiState.updateInfo != null
                    
                    NavigationBarItem(
                        icon = {
                            Box {
                                Icon(screen.icon, contentDescription = null)
                                if (hasUpdate) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.BottomEnd)
                                            .offset(x = 2.dp, y = 2.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error)
                                    )
                                }
                            }
                        },
                        label = { Text(stringResource(screen.resourceId)) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            if (currentDestination?.route != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Global Update Banner
                AnimatedVisibility(
                    visible = uiState.showBanner && uiState.updateInfo != null,
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut()
                ) {
                    Card(
                        modifier = Modifier.padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Neue Version verfügbar: v${uiState.updateInfo?.versionName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(onClick = viewModel::startUpdate) {
                                Text("Update")
                            }
                            IconButton(onClick = viewModel::dismissBanner) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                NavHost(
                    navController,
                    startDestination = Screen.Scanner.route,
                    modifier = Modifier.weight(1f),
                    enterTransition = { fadeIn(animationSpec = tween(300)) },
                    exitTransition = { fadeOut(animationSpec = tween(300)) }
                ) {
                    composable(Screen.Scanner.route) { 
                        ScannerScreen(mainViewModel = viewModel) 
                    }
                    composable(Screen.History.route) { HistoryScreen() }
                    composable(Screen.Generator.route) { GeneratorScreen() }
                    composable(Screen.Settings.route) { 
                        SettingsScreen(mainViewModel = viewModel) 
                    }
                }
            }
        }
    }
}
