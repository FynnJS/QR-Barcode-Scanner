package com.gamingfynn.qrbarcodescanner.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.gamingfynn.qrbarcodescanner.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.settings)) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.dark_mode),
                style = MaterialTheme.typography.titleMedium
            )
            
            Row(modifier = Modifier.fillMaxWidth()) {
                val modes = listOf("system", "light", "dark")
                val labels = listOf(R.string.system_default, R.string.light, R.string.dark)
                
                labels.forEachIndexed { index, labelRes ->
                    val mode = modes[index]
                    FilterChip(
                        selected = uiState.darkMode == mode,
                        onClick = { viewModel.setDarkMode(mode) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            SettingsSwitch(
                label = stringResource(R.string.dynamic_color),
                checked = uiState.dynamicColor,
                onCheckedChange = viewModel::setDynamicColor
            )
            
            SettingsSwitch(
                label = stringResource(R.string.haptic_feedback),
                checked = uiState.hapticFeedback,
                onCheckedChange = viewModel::setHapticFeedback
            )
            
            SettingsSwitch(
                label = stringResource(R.string.sound_feedback),
                checked = uiState.soundFeedback,
                onCheckedChange = viewModel::setSoundFeedback
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "${stringResource(R.string.scan_cooldown)}: ${uiState.scanCooldown}ms",
                style = MaterialTheme.typography.titleMedium
            )
            Slider(
                value = uiState.scanCooldown.toFloat(),
                onValueChange = { viewModel.setScanCooldown(it.toLong()) },
                valueRange = 100f..1000f,
                steps = 9
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = stringResource(R.string.language),
                style = MaterialTheme.typography.titleMedium
            )
            
            Row(modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = uiState.appLanguage == "en",
                    onClick = { viewModel.setLanguage("en") },
                    label = { Text(stringResource(R.string.english)) },
                    modifier = Modifier.padding(end = 8.dp)
                )
                FilterChip(
                    selected = uiState.appLanguage == "de",
                    onClick = { viewModel.setLanguage("de") },
                    label = { Text(stringResource(R.string.german)) },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                text = "${stringResource(R.string.version)}: 1.0.0",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
fun SettingsSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
