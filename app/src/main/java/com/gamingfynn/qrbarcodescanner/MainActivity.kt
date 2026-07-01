package com.gamingfynn.qrbarcodescanner

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.gamingfynn.qrbarcodescanner.util.UpdateInfo
import com.gamingfynn.qrbarcodescanner.util.UpdateInstallResult
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            val lang = settingsDataStore.appLanguageFlow.first()
            if (LocaleHelper.getLocale() != lang) {
                LocaleHelper.applyLocale(lang)
            }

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
    data object Scanner : Screen("scanner", R.string.scanner, Icons.Default.QrCodeScanner)
    data object History : Screen("history", R.string.history, Icons.Default.History)
    data object Generator : Screen("generator", R.string.generator, Icons.Default.QrCode)
    data object Settings : Screen("settings", R.string.settings, Icons.Default.Settings)
}

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val languageCode = java.util.Locale.getDefault().language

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
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    stringResource(
                                        R.string.update_available_version,
                                        uiState.updateInfo?.versionName.orEmpty()
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(onClick = viewModel::startUpdate) {
                                Text(stringResource(R.string.update))
                            }
                            IconButton(onClick = viewModel::dismissBanner) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.dismiss),
                                    modifier = Modifier.size(18.dp)
                                )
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

    uiState.updateInfo?.let { updateInfo ->
        RequiredUpdateDialog(
            updateInfo = updateInfo,
            languageCode = languageCode,
            isDownloading = uiState.isDownloading,
            error = uiState.updateError,
            onUpdate = viewModel::startUpdate,
            onClearError = viewModel::clearUpdateError
        )
    }
}

@Composable
private fun RequiredUpdateDialog(
    updateInfo: UpdateInfo,
    languageCode: String,
    isDownloading: Boolean,
    error: UpdateInstallResult?,
    onUpdate: () -> Unit,
    onClearError: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        icon = { Icon(Icons.Default.SystemUpdateAlt, contentDescription = null) },
        title = {
            Text(stringResource(R.string.update_required_title))
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_required_message, updateInfo.versionName),
                    style = MaterialTheme.typography.bodyMedium
                )

                val releaseNotes = updateInfo.localizedReleaseNotes(languageCode)
                if (releaseNotes.isNotBlank()) {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.changelog),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = releaseNotes,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                error?.let {
                    AssistChip(
                        onClick = onClearError,
                        label = { Text(updateErrorMessage(it)) },
                        leadingIcon = {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null)
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            labelColor = MaterialTheme.colorScheme.onErrorContainer,
                            leadingIconContentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdate,
                enabled = !isDownloading
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Default.Download, contentDescription = null)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isDownloading) {
                        stringResource(R.string.downloading_update)
                    } else {
                        stringResource(R.string.download_and_install)
                    }
                )
            }
        },
        dismissButton = {}
    )
}

@Composable
private fun updateErrorMessage(error: UpdateInstallResult): String {
    return when (error) {
        UpdateInstallResult.DownloadFailed -> stringResource(R.string.update_download_failed)
        is UpdateInstallResult.Failed -> error.message ?: stringResource(R.string.update_install_failed)
        UpdateInstallResult.InstallPermissionRequired -> stringResource(R.string.update_install_permission_required)
        UpdateInstallResult.InstallerStarted -> ""
        UpdateInstallResult.NoApkBody -> stringResource(R.string.update_download_failed)
    }
}
