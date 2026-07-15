package com.gamingfynn.qrbarcodescanner.ui.generator

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.util.QrImageExporter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GeneratorScreen(
    viewModel: GeneratorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var wifiEncryptionExpanded by remember { mutableStateOf(false) }
    val sizeOptions = listOf(
        512 to R.string.small,
        768 to R.string.medium,
        1024 to R.string.large
    )

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { scaffoldPadding ->
    Surface(
        modifier = Modifier.fillMaxSize().padding(scaffoldPadding),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.generator),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            )
            Text(
                text = stringResource(R.string.generator_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.type_select),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val types = QrTypeEnum.entries
                        val icons = listOf(
                            Icons.Default.TextFields,
                            Icons.Default.Language,
                            Icons.Default.Wifi,
                            Icons.Default.ContactPage,
                            Icons.Default.Email,
                            Icons.Default.Phone
                        )
                        val labels = listOf(
                            R.string.text,
                            R.string.url,
                            R.string.wifi,
                            R.string.contact,
                            R.string.email,
                            R.string.phone
                        )

                        types.forEachIndexed { index, type ->
                            FilterChip(
                                selected = uiState.selectedType == type,
                                onClick = { viewModel.onTypeChanged(type) },
                                label = {
                                    Text(
                                        text = stringResource(labels[index]),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icons[index],
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                shape = MaterialTheme.shapes.large
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    when (uiState.selectedType) {
                        QrTypeEnum.TEXT -> {
                            OutlinedTextField(
                                value = uiState.inputText,
                                onValueChange = viewModel::onTextChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.enter_text)) },
                                supportingText = { Text(stringResource(R.string.field_help_text)) },
                                shape = MaterialTheme.shapes.medium
                            )
                        }
                        QrTypeEnum.URL -> {
                            OutlinedTextField(
                                value = uiState.inputText,
                                onValueChange = viewModel::onTextChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.enter_url)) },
                                placeholder = { Text("example.com") },
                                supportingText = { Text(stringResource(R.string.field_help_url)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                shape = MaterialTheme.shapes.medium
                            )
                        }
                        QrTypeEnum.WIFI -> {
                            OutlinedTextField(
                                value = uiState.wifiSsid,
                                onValueChange = viewModel::onWifiSsidChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.wifi_ssid)) },
                                supportingText = { Text(stringResource(R.string.field_help_wifi)) },
                                shape = MaterialTheme.shapes.medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = uiState.wifiPassword,
                                onValueChange = viewModel::onWifiPasswordChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.wifi_password)) },
                                supportingText = { Text(stringResource(R.string.wifi_password)) },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                shape = MaterialTheme.shapes.medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box {
                                OutlinedTextField(
                                    value = uiState.wifiEncryption,
                                    onValueChange = {},
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { wifiEncryptionExpanded = true },
                                    label = { Text(stringResource(R.string.wifi_encryption)) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = if (wifiEncryptionExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                            contentDescription = null
                                        )
                                    },
                                    readOnly = true,
                                    shape = MaterialTheme.shapes.medium
                                )
                                DropdownMenu(
                                    expanded = wifiEncryptionExpanded,
                                    onDismissRequest = { wifiEncryptionExpanded = false },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf(
                                        stringResource(R.string.wifi_encryption_wpa),
                                        stringResource(R.string.wifi_encryption_wpa2),
                                        stringResource(R.string.wifi_encryption_wep),
                                        stringResource(R.string.wifi_encryption_none)
                                    ).forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                wifiEncryptionExpanded = false
                                                viewModel.onWifiEncryptionChanged(option)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        QrTypeEnum.CONTACT -> {
                            OutlinedTextField(
                                value = uiState.contactFirstName,
                                onValueChange = viewModel::onContactFirstNameChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.first_name)) },
                                shape = MaterialTheme.shapes.medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = uiState.contactLastName,
                                onValueChange = viewModel::onContactLastNameChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.last_name)) },
                                shape = MaterialTheme.shapes.medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = uiState.contactPhone,
                                onValueChange = viewModel::onContactPhoneChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.phone)) },
                                shape = MaterialTheme.shapes.medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = uiState.contactEmail,
                                onValueChange = viewModel::onContactEmailChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.email)) },
                                shape = MaterialTheme.shapes.medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = uiState.contactOrg,
                                onValueChange = viewModel::onContactOrgChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.organization)) },
                                shape = MaterialTheme.shapes.medium
                            )
                        }
                        QrTypeEnum.EMAIL -> {
                            OutlinedTextField(
                                value = uiState.emailRecipient,
                                onValueChange = viewModel::onEmailRecipientChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.recipient)) },
                                supportingText = { Text(stringResource(R.string.field_help_email_recipient)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                shape = MaterialTheme.shapes.medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = uiState.emailSubject,
                                onValueChange = viewModel::onEmailSubjectChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.subject)) },
                                shape = MaterialTheme.shapes.medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = uiState.emailBody,
                                onValueChange = viewModel::onEmailBodyChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.body)) },
                                supportingText = { Text(stringResource(R.string.field_help_email_body)) },
                                shape = MaterialTheme.shapes.medium,
                                minLines = 3
                            )
                        }
                        QrTypeEnum.PHONE -> {
                            OutlinedTextField(
                                value = uiState.phoneNumber,
                                onValueChange = viewModel::onPhoneNumberChanged,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.phone)) },
                                placeholder = { Text("+49 123 456 7890") },
                                supportingText = { Text(stringResource(R.string.field_help_phone)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = MaterialTheme.shapes.medium
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Stylings Section
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.qr_styling),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.BlurOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.dot_style))
                        }
                        Switch(
                            checked = uiState.isDots,
                            onCheckedChange = { viewModel.toggleDots() }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.qr_color) + ":", style = MaterialTheme.typography.bodyMedium)
                        ColorRow(
                            selectedColor = Color(uiState.foregroundColor),
                            onColorSelected = { viewModel.onColorChanged(it.toArgb(), uiState.backgroundColor) }
                        )
                    }
                    
                    Spacer(Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.bg_color) + ":", style = MaterialTheme.typography.bodyMedium)
                        ColorRow(
                            selectedColor = Color(uiState.backgroundColor),
                            onColorSelected = { viewModel.onColorChanged(uiState.foregroundColor, it.toArgb()) }
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(stringResource(R.string.error_correction), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val levels = listOf(
                            ErrorCorrectionLevel.L,
                            ErrorCorrectionLevel.M,
                            ErrorCorrectionLevel.Q,
                            ErrorCorrectionLevel.H
                        )
                        levels.forEachIndexed { index, level ->
                            SegmentedButton(
                                selected = uiState.errorCorrectionLevel == level,
                                onClick = { viewModel.onErrorCorrectionChanged(level) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = levels.size)
                            ) {
                                Text(level.name)
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(stringResource(R.string.qr_size), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        sizeOptions.forEachIndexed { index, item ->
                            SegmentedButton(
                                selected = uiState.size == item.first,
                                onClick = { viewModel.onSizeChanged(item.first) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = sizeOptions.size)
                            ) {
                                Text(stringResource(item.second))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    if (isLowContrast(Color(uiState.foregroundColor), Color(uiState.backgroundColor))) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.qr_contrast_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            uiState.qrBitmap?.let { bitmap ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Card(
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.generated_qr_code),
                            modifier = Modifier
                                .size(320.dp)
                                .padding(24.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val saved = QrImageExporter.saveToGallery(context, bitmap)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (saved) context.getString(R.string.qr_saved) else context.getString(R.string.backup_error)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.save_gallery))
                        }
                        OutlinedButton(
                            onClick = { QrImageExporter.share(context, bitmap) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.share))
                        }
                    }
                }
            } ?: Box(
                modifier = Modifier
                    .size(280.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.extraLarge
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.QrCode,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.ready_to_generate),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
    }
}

@Composable
private fun isLowContrast(foreground: Color, background: Color): Boolean {
    val fLum = foreground.luminance()
    val bLum = background.luminance()
    val ratio = (maxOf(fLum, bLum) + 0.05f) / (minOf(fLum, bLum) + 0.05f)
    return ratio < 4.5f
}

@Composable
fun ColorRow(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit
) {
    val colors = listOf(
        Color.Black, Color.White, Color(0xFFD32F2F), Color(0xFF1976D2), 
        Color(0xFF388E3C), Color(0xFFFBC02D), Color(0xFF7B1FA2)
    )
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        colors.forEach { color ->
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selectedColor == color) 2.dp else 1.dp,
                        color = if (selectedColor == color) MaterialTheme.colorScheme.primary else Color.LightGray,
                        shape = CircleShape
                    )
                    .clickable { onColorSelected(color) }
            )
        }
    }
}
