package com.gamingfynn.qrbarcodescanner.ui.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.gamingfynn.qrbarcodescanner.BuildConfig
import com.gamingfynn.qrbarcodescanner.MainViewModel
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.util.LocaleHelper
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    mainViewModel: MainViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val mainUiState by mainViewModel.uiState.collectAsState()
    val languageCode = LocalConfiguration.current.locales[0].language
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var cooldownSliderValue by remember(uiState.scanCooldown) {
        mutableFloatStateOf(uiState.scanCooldown.toFloat())
    }
    var duplicateSliderValue by remember(uiState.duplicateWindow) {
        mutableFloatStateOf(uiState.duplicateWindow.toFloat())
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsEvent.ShowMessage -> {
                    val message = if (event.count != null) {
                        context.getString(event.messageRes, event.count)
                    } else {
                        context.getString(event.messageRes)
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(vertical = 16.dp)
            )
            // Update Card if available
            mainUiState.updateInfo?.let { info ->
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                stringResource(R.string.update_available_version, info.versionName),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        val releaseNotes = info.localizedReleaseNotes(languageCode)
                        if (releaseNotes.isNotBlank()) {
                            Text(releaseNotes, style = MaterialTheme.typography.bodySmall, maxLines = 6)
                            Spacer(Modifier.height(12.dp))
                        }
                        Button(
                            onClick = mainViewModel::startUpdate,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !mainUiState.isDownloading
                        ) {
                            if (mainUiState.isDownloading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.download_and_install))
                            }
                        }
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_appearance), icon = Icons.Default.Palette) {
                Spacer(Modifier.height(8.dp))
                CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val modes = listOf("system", "light", "dark")
                        val labels = listOf(R.string.system_default, R.string.light, R.string.dark)
                        val icons = listOf(Icons.Default.BrightnessAuto, Icons.Default.LightMode, Icons.Default.DarkMode)

                        modes.forEachIndexed { index, mode ->
                            val selected = uiState.darkMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setDarkMode(mode) },
                                label = { Text(stringResource(labels[index]), modifier = Modifier.fillMaxWidth()) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icons[index],
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium
                            )
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchItem(
                    label = stringResource(R.string.dynamic_color),
                    icon = Icons.Default.ColorLens,
                    checked = uiState.dynamicColor,
                    onCheckedChange = viewModel::setDynamicColor
                )
            }

            SettingsSection(title = stringResource(R.string.settings_section_privacy), icon = Icons.Default.Security) {
                SettingsSwitchItem(
                    label = stringResource(R.string.private_mode),
                    icon = Icons.Default.VisibilityOff,
                    checked = uiState.privateMode,
                    onCheckedChange = viewModel::setPrivateMode
                )
                SettingsSwitchItem(
                    label = stringResource(R.string.history_lock),
                    icon = Icons.Default.Lock,
                    checked = uiState.historyLock,
                    onCheckedChange = viewModel::setHistoryLock
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "${stringResource(R.string.auto_delete_history)}: ${autoDeleteLabel(uiState.autoDeleteDays)}",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options = listOf(0, 7, 30, 90)
                    options.forEach { days ->
                        FilterChip(
                            selected = uiState.autoDeleteDays == days,
                            onClick = { viewModel.setAutoDeleteDays(days) },
                            label = { Text(autoDeleteLabel(days)) }
                        )
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_data), icon = Icons.Default.Storage) {
                Spacer(Modifier.height(8.dp))
                CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                            contract = androidx.activity.result.contract.ActivityResultContracts.GetContent(),
                            onResult = { uri ->
                                uri?.let { viewModel.importBackup(it) }
                            }
                        )
                        
                        Button(
                            onClick = { viewModel.exportBackup() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.backup_export))
                        }
                        
                        OutlinedButton(
                            onClick = { importLauncher.launch("application/json") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.backup_import))
                        }
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_scanner), icon = Icons.Default.Tune) {
                SettingsSwitchItem(
                    label = stringResource(R.string.haptic_feedback),
                    icon = Icons.Default.Vibration,
                    checked = uiState.hapticFeedback,
                    onCheckedChange = viewModel::setHapticFeedback
                )
                
                SettingsSwitchItem(
                    label = stringResource(R.string.sound_feedback),
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    checked = uiState.soundFeedback,
                    onCheckedChange = viewModel::setSoundFeedback
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)

                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "${stringResource(R.string.scan_cooldown)}: ${cooldownSliderValue.roundToLong()}ms",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    Slider(
                        value = cooldownSliderValue,
                        onValueChange = { cooldownSliderValue = it },
                        onValueChangeFinished = {
                            viewModel.setScanCooldown(cooldownSliderValue.roundToLong())
                        },
                        valueRange = 100f..1000f,
                        steps = 8,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ControlPointDuplicate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "${stringResource(R.string.duplicate_window)}: ${duplicateSliderValue.roundToLong()}ms",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    Slider(
                        value = duplicateSliderValue,
                        onValueChange = { duplicateSliderValue = it },
                        onValueChangeFinished = {
                            viewModel.setDuplicateWindow(duplicateSliderValue.roundToLong())
                        },
                        valueRange = 0f..10000f,
                        steps = 9,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.language), icon = Icons.Default.Language) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val languages = listOf(
                        LocaleHelper.SYSTEM_LANGUAGE to R.string.language_system,
                        "en" to R.string.english,
                        "de" to R.string.german
                    )
                    languages.forEach { (code, labelRes) ->
                        FilterChip(
                            selected = uiState.appLanguage == code,
                            onClick = { viewModel.setLanguage(code) },
                            label = { Text(stringResource(labelRes)) },
                            leadingIcon = if (uiState.appLanguage == code) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            } else null
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                shape = MaterialTheme.shapes.large
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "${stringResource(R.string.version)}: ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(16.dp)
            )
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            content()
        }
    }
}

@Composable
private fun autoDeleteLabel(days: Int): String {
    return if (days <= 0) {
        stringResource(R.string.auto_delete_never)
    } else {
        pluralStringResource(R.plurals.auto_delete_days, days, days)
    }
}

@Composable
fun SettingsSwitchItem(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            thumbContent = if (checked) {
                {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                }
            } else null
        )
    }
}
