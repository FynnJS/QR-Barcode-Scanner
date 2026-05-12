package com.gamingfynn.qrbarcodescanner.ui.generator

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.gamingfynn.qrbarcodescanner.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneratorScreen(
    viewModel: GeneratorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.generator)) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScrollableTabRow(
                selectedTabIndex = uiState.selectedType.ordinal,
                edgePadding = 0.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {}
            ) {
                Tab(
                    selected = uiState.selectedType == QrTypeEnum.TEXT,
                    onClick = { viewModel.onTypeChanged(QrTypeEnum.TEXT) },
                    text = { Text(stringResource(R.string.text)) },
                    icon = { Icon(Icons.Default.TextFields, contentDescription = null) }
                )
                Tab(
                    selected = uiState.selectedType == QrTypeEnum.URL,
                    onClick = { viewModel.onTypeChanged(QrTypeEnum.URL) },
                    text = { Text(stringResource(R.string.url)) },
                    icon = { Icon(Icons.Default.Language, contentDescription = null) }
                )
                Tab(
                    selected = uiState.selectedType == QrTypeEnum.WIFI,
                    onClick = { viewModel.onTypeChanged(QrTypeEnum.WIFI) },
                    text = { Text(stringResource(R.string.wifi)) },
                    icon = { Icon(Icons.Default.Wifi, contentDescription = null) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (uiState.selectedType) {
                QrTypeEnum.TEXT -> {
                    OutlinedTextField(
                        value = uiState.inputText,
                        onValueChange = viewModel::onTextChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.enter_text)) }
                    )
                }
                QrTypeEnum.URL -> {
                    OutlinedTextField(
                        value = uiState.inputText,
                        onValueChange = viewModel::onTextChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.enter_url)) },
                        placeholder = { Text("example.com") }
                    )
                }
                QrTypeEnum.WIFI -> {
                    OutlinedTextField(
                        value = uiState.wifiSsid,
                        onValueChange = viewModel::onWifiSsidChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.wifi_ssid)) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = uiState.wifiPassword,
                        onValueChange = viewModel::onWifiPasswordChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.wifi_password)) },
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            uiState.qrBitmap?.let { bitmap ->
                Card(
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Generated QR Code",
                        modifier = Modifier
                            .size(250.dp)
                            .padding(16.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Button(onClick = { /* Save logic */ }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.save_gallery))
                    }
                    Button(onClick = { /* Share logic */ }) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.share))
                    }
                }
            } ?: Box(
                modifier = Modifier
                    .size(250.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "QR-Vorschau",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = stringResource(R.string.qr_size),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.Start)
            )
            
            Row(modifier = Modifier.fillMaxWidth()) {
                val sizes = listOf(256, 512, 1024)
                val labels = listOf(R.string.small, R.string.medium, R.string.large)
                
                labels.forEachIndexed { index, labelRes ->
                    val size = sizes[index]
                    FilterChip(
                        selected = uiState.size == size,
                        onClick = { viewModel.onSizeChanged(size) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }
        }
    }
}
