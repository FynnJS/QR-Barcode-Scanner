package com.gamingfynn.qrbarcodescanner.ui.generator

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.util.QrImageExportResult
import com.gamingfynn.qrbarcodescanner.util.QrImageExporter
import com.gamingfynn.qrbarcodescanner.util.TextHelper
import kotlinx.coroutines.launch

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.toSize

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
    var barcodeFormatExpanded by remember { mutableStateOf(false) }
    var pendingSaveBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val saveQrToGallery: (Bitmap) -> Unit = { bitmap ->
        coroutineScope.launch {
            val result = QrImageExporter.saveToGallery(context, bitmap)
            val message = when (result) {
                QrImageExportResult.Success -> context.getString(R.string.qr_saved)
                is QrImageExportResult.Error -> context.getString(result.messageRes)
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }
    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            val bitmap = pendingSaveBitmap
            pendingSaveBitmap = null
            if (bitmap != null) {
                if (granted) {
                    saveQrToGallery(bitmap)
                } else {
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(context.getString(R.string.qr_save_permission_required))
                    }
                }
            }
        }
    )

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
                
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    SegmentedButton(
                        selected = uiState.selectedCategory == GeneratorCategory.QR,
                        onClick = { viewModel.onCategoryChanged(GeneratorCategory.QR) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),

                    ) {
                        Text(stringResource(R.string.qr_code))
                    }
                    SegmentedButton(
                        selected = uiState.selectedCategory == GeneratorCategory.BARCODE,
                        onClick = { viewModel.onCategoryChanged(GeneratorCategory.BARCODE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),

                    ) {
                        Text(stringResource(R.string.barcode))
                    }
                }

                Text(
                    text = if (uiState.selectedCategory == GeneratorCategory.QR)
                        stringResource(R.string.generator_description)
                    else
                        stringResource(R.string.barcode_description),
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
                        if (uiState.selectedCategory == GeneratorCategory.QR) {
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
                                val types = listOf(
                                    QrTypeEnum.TEXT, QrTypeEnum.URL, QrTypeEnum.WIFI,
                                    QrTypeEnum.CONTACT, QrTypeEnum.EMAIL, QrTypeEnum.PHONE
                                )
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
                        } else {
                            Text(
                                text = stringResource(R.string.barcode_format),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            
                            ExposedDropdownMenuBox(
                                expanded = barcodeFormatExpanded,
                                onExpandedChange = { barcodeFormatExpanded = !barcodeFormatExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = uiState.barcodeFormat.name,
                                    onValueChange = {},
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(),
                                    label = { Text(stringResource(R.string.barcode_format)) },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = barcodeFormatExpanded)
                                    },
                                    readOnly = true,
                                    shape = MaterialTheme.shapes.medium
                                )
                                
                                ExposedDropdownMenu(
                                    expanded = barcodeFormatExpanded,
                                    onDismissRequest = { barcodeFormatExpanded = false }
                                ) {
                                    val formats = listOf(
                                        com.google.zxing.BarcodeFormat.CODE_128,
                                        com.google.zxing.BarcodeFormat.CODE_39,
                                        com.google.zxing.BarcodeFormat.EAN_13,
                                        com.google.zxing.BarcodeFormat.EAN_8,
                                        com.google.zxing.BarcodeFormat.UPC_A,
                                        com.google.zxing.BarcodeFormat.ITF,
                                        com.google.zxing.BarcodeFormat.CODABAR
                                    )
                                    formats.forEach { format ->
                                        DropdownMenuItem(
                                            text = { Text(format.name) },
                                            onClick = {
                                                barcodeFormatExpanded = false
                                                viewModel.onBarcodeFormatChanged(format)
                                            },
                                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                                        )
                                    }
                                }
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
                                    placeholder = { Text(stringResource(R.string.placeholder_text)) },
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
                                    placeholder = { Text(stringResource(R.string.placeholder_url)) },
                                    isError = uiState.errors["url"] != null,
                                    supportingText = {
                                        Text(
                                            text = uiState.errors["url"]?.let { stringResource(it) }
                                                ?: stringResource(R.string.field_help_url)
                                        )
                                    },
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
                                    placeholder = { Text(stringResource(R.string.placeholder_wifi_ssid)) },
                                    supportingText = { Text(stringResource(R.string.field_help_wifi)) },
                                    shape = MaterialTheme.shapes.medium
                                )
                                if (uiState.wifiEncryption != WIFI_ENCRYPTION_OPEN) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = uiState.wifiPassword,
                                        onValueChange = viewModel::onWifiPasswordChanged,
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text(stringResource(R.string.wifi_password)) },
                                        placeholder = { Text(stringResource(R.string.placeholder_wifi_password)) },
                                        supportingText = { Text(stringResource(R.string.wifi_password)) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        shape = MaterialTheme.shapes.medium
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                ExposedDropdownMenuBox(
                                    expanded = wifiEncryptionExpanded,
                                    onExpandedChange = { wifiEncryptionExpanded = !wifiEncryptionExpanded },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = stringResource(wifiEncryptionLabelRes(uiState.wifiEncryption)),
                                        onValueChange = {},
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(),
                                        label = { Text(stringResource(R.string.wifi_encryption)) },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = wifiEncryptionExpanded)
                                        },
                                        readOnly = true,
                                        shape = MaterialTheme.shapes.medium
                                    )

                                    ExposedDropdownMenu(
                                        expanded = wifiEncryptionExpanded,
                                        onDismissRequest = { wifiEncryptionExpanded = false }
                                    ) {
                                        WIFI_ENCRYPTION_OPTIONS.forEach { (encryption, labelRes) ->
                                            DropdownMenuItem(
                                                text = { Text(stringResource(labelRes)) },
                                                onClick = {
                                                    wifiEncryptionExpanded = false
                                                    viewModel.onWifiEncryptionChanged(encryption)
                                                },
                                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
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
                                    placeholder = { Text(stringResource(R.string.placeholder_first_name)) },
                                    supportingText = { Text(stringResource(R.string.field_help_contact_name)) },
                                    shape = MaterialTheme.shapes.medium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = uiState.contactLastName,
                                    onValueChange = viewModel::onContactLastNameChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(stringResource(R.string.last_name)) },
                                    placeholder = { Text(stringResource(R.string.placeholder_last_name)) },
                                    shape = MaterialTheme.shapes.medium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = uiState.contactPhone,
                                    onValueChange = viewModel::onContactPhoneChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(stringResource(R.string.phone)) },
                                    placeholder = { Text(stringResource(R.string.placeholder_phone)) },
                                    isError = uiState.errors["contactPhone"] != null,
                                    supportingText = {
                                        Text(
                                            text = uiState.errors["contactPhone"]?.let { stringResource(it) }
                                                ?: stringResource(R.string.field_help_phone)
                                        )
                                    },
                                    shape = MaterialTheme.shapes.medium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = uiState.contactEmail,
                                    onValueChange = viewModel::onContactEmailChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(stringResource(R.string.email)) },
                                    placeholder = { Text(stringResource(R.string.placeholder_contact_email)) },
                                    isError = uiState.errors["contactEmail"] != null,
                                    supportingText = {
                                        Text(
                                            text = uiState.errors["contactEmail"]?.let { stringResource(it) }
                                                ?: stringResource(R.string.field_help_email_recipient)
                                        )
                                    },
                                    shape = MaterialTheme.shapes.medium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = uiState.contactOrg,
                                    onValueChange = viewModel::onContactOrgChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(stringResource(R.string.organization)) },
                                    placeholder = { Text(stringResource(R.string.placeholder_organization)) },
                                    shape = MaterialTheme.shapes.medium
                                )
                            }
                            QrTypeEnum.EMAIL -> {
                                OutlinedTextField(
                                    value = uiState.emailRecipient,
                                    onValueChange = viewModel::onEmailRecipientChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(stringResource(R.string.recipient)) },
                                    placeholder = { Text(stringResource(R.string.placeholder_email)) },
                                    isError = uiState.errors["email"] != null,
                                    supportingText = {
                                        Text(
                                            text = uiState.errors["email"]?.let { stringResource(it) }
                                                ?: stringResource(R.string.field_help_email_recipient)
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    shape = MaterialTheme.shapes.medium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = uiState.emailSubject,
                                    onValueChange = viewModel::onEmailSubjectChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(stringResource(R.string.subject)) },
                                    placeholder = { Text(stringResource(R.string.placeholder_email_subject)) },
                                    shape = MaterialTheme.shapes.medium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = uiState.emailBody,
                                    onValueChange = viewModel::onEmailBodyChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(stringResource(R.string.body)) },
                                    placeholder = { Text(stringResource(R.string.placeholder_email_body)) },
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
                                    placeholder = { Text(stringResource(R.string.placeholder_phone_number)) },
                                    isError = uiState.errors["phone"] != null,
                                    supportingText = {
                                        Text(
                                            text = uiState.errors["phone"]?.let { stringResource(it) }
                                                ?: stringResource(R.string.field_help_phone)
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    shape = MaterialTheme.shapes.medium
                                )
                            }
                            QrTypeEnum.BARCODE -> {
                                OutlinedTextField(
                                    value = uiState.inputText,
                                    onValueChange = viewModel::onTextChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(stringResource(R.string.enter_barcode)) },
                                    placeholder = { Text(stringResource(R.string.placeholder_barcode)) },
                                    isError = uiState.errors["barcode"] != null,
                                    supportingText = {
                                        Text(
                                            text = uiState.errors["barcode"]?.let { stringResource(it) }
                                                ?: TextHelper.getBarcodeHint(context, uiState.barcodeFormat)
                                        )
                                    },
                                    shape = MaterialTheme.shapes.medium
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                uiState.qrBitmap?.let { bitmap ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Card(
                            modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = MaterialTheme.shapes.extraLarge
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.generated_qr_code),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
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
                                    val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                                        ) != PackageManager.PERMISSION_GRANTED
                                    if (needsPermission) {
                                        pendingSaveBitmap = bitmap
                                        storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                    } else {
                                        saveQrToGallery(bitmap)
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
                                onClick = {
                                    coroutineScope.launch {
                                        val result = QrImageExporter.share(context, bitmap)
                                        if (result is QrImageExportResult.Error) {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(context.getString(result.messageRes))
                                        }
                                    }
                                },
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
                        .widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1f)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.extraLarge
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val generationError = uiState.generationError
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = if (generationError != null) {
                                Icons.Default.ErrorOutline
                            } else if (uiState.selectedCategory == GeneratorCategory.QR) {
                                Icons.Default.QrCode
                            } else {
                                Icons.Default.ViewColumn
                            },
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = if (generationError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = generationError?.let { stringResource(it) }
                                ?: stringResource(R.string.ready_to_generate),
                            color = if (generationError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = 16.dp)
            )
        }
    }
}

private val WIFI_ENCRYPTION_OPTIONS = listOf(
    WIFI_ENCRYPTION_WPA to R.string.wifi_encryption_wpa_wpa2,
    WIFI_ENCRYPTION_WEP to R.string.wifi_encryption_wep,
    WIFI_ENCRYPTION_OPEN to R.string.wifi_encryption_none
)

private fun wifiEncryptionLabelRes(encryption: String): Int =
    WIFI_ENCRYPTION_OPTIONS.firstOrNull { (code, _) -> code == encryption }?.second
        ?: R.string.wifi_encryption_wpa_wpa2
