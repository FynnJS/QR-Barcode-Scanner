package com.gamingfynn.qrbarcodescanner.ui.scanner

import android.Manifest
import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.gamingfynn.qrbarcodescanner.MainViewModel
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.domain.model.QrType
import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent
import com.gamingfynn.qrbarcodescanner.ui.components.PermissionDialog
import com.gamingfynn.qrbarcodescanner.ui.components.ResultBottomSheet
import com.gamingfynn.qrbarcodescanner.ui.components.ScanAction
import com.gamingfynn.qrbarcodescanner.ui.components.ScanFrame
import com.gamingfynn.qrbarcodescanner.util.QrPayloadBuilder
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import java.util.Locale

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel = hiltViewModel(),
    mainViewModel: MainViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val actionUnavailableLabel = stringResource(R.string.action_unavailable)
    var hasRequestedPermission by rememberSaveable { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<CameraError?>(null) }
    var cameraRetryKey by remember { mutableIntStateOf(0) }
    var pendingWifiConnect by remember { mutableStateOf<ScanContent.Wifi?>(null) }

    val wifiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { results ->
            val wifi = pendingWifiConnect
            pendingWifiConnect = null
            if (wifi != null) {
                if (results.values.any { it }) {
                    launchWifiAddNetworkDialog(context, wifi)
                } else {
                    copyWifiToClipboard(context, wifi)
                    Toast.makeText(context, context.getString(R.string.wifi_permission_denied), Toast.LENGTH_LONG).show()
                }
            }
        }
    )

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let { viewModel.scanFromGallery(it) }
        }
    )

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.isFrontCamera) {
        cameraError = null
    }

    val cameraErrorMessage = when (cameraError) {
        CameraError.PROVIDER_UNAVAILABLE -> stringResource(R.string.camera_error_provider)
        CameraError.CAMERA_UNAVAILABLE -> stringResource(R.string.camera_error_unavailable)
        CameraError.BIND_FAILED -> stringResource(R.string.camera_error_bind)
        null -> null
    }

    if (cameraPermissionState.status.isGranted) {
        Box(modifier = Modifier.fillMaxSize()) {
            key(uiState.isFrontCamera, cameraRetryKey) {
                CameraPreview(
                    modifier = Modifier.fillMaxSize(),
                    isTorchEnabled = uiState.isTorchEnabled,
                    isFrontCamera = uiState.isFrontCamera,
                    zoomRatio = uiState.zoomRatio,
                    onBarcodeScanned = viewModel::onBarcodeScanned,
                    onZoomChanged = viewModel::onZoomChanged,
                    onCameraError = { cameraError = it }
                )
            }

            ScanFrame()

            cameraErrorMessage?.let { message ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                cameraError = null
                                cameraRetryKey += 1
                            }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.camera_error_retry))
                        }
                    }
                }
            }

            // Top Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Batch Mode Toggle
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.isBatchMode,
                        onClick = viewModel::toggleBatchMode,
                        label = { Text(stringResource(R.string.batch_mode)) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (uiState.isBatchMode) Icons.Default.Layers else Icons.Default.LayersClear,
                                contentDescription = null,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xB30A1722),
                            labelColor = Color.White,
                            iconColor = Color.White,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = null
                    )
                    if (uiState.isPrivateMode) {
                        AssistChip(
                            onClick = {},
                            label = { Text(stringResource(R.string.private_mode_short)) },
                            leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = Color(0xB30A1722),
                                labelColor = Color.White,
                                leadingIconContentColor = Color.White
                            ),
                            border = null
                        )
                    }
                }

                Row {
                    // Gallery Button
                    IconButton(
                        onClick = {
                            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0xB30A1722),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = stringResource(R.string.gallery), tint = Color.White)
                    }

                    Spacer(Modifier.width(8.dp))

                    // Camera Switch Button
                    IconButton(
                        onClick = viewModel::toggleCamera,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0xB30A1722),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.FlipCameraAndroid, contentDescription = stringResource(R.string.switch_camera), tint = Color.White)
                    }

                    Spacer(Modifier.width(8.dp))

                    // Torch Toggle
                    IconButton(
                        onClick = viewModel::toggleTorch,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0xB30A1722),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (uiState.isTorchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                            contentDescription = stringResource(R.string.toggle_torch),
                            tint = Color.White
                        )
                    }
                }
            }

            // Batch Scan Count Indicator
            AnimatedVisibility(
                visible = uiState.isBatchMode && uiState.batchScanCount > 0,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = 100.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.batch_scans_scanned, uiState.batchScanCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = 80.dp)
            )
        }
    } else {
        val permanentlyDenied = hasRequestedPermission &&
            !cameraPermissionState.status.shouldShowRationale
        PermissionDialog(
            permanentlyDenied = permanentlyDenied,
            onRequestPermission = {
                hasRequestedPermission = true
                cameraPermissionState.launchPermissionRequest()
            },
            onOpenSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                runCatching { context.startActivity(intent) }
                    .onFailure { Toast.makeText(context, actionUnavailableLabel, Toast.LENGTH_SHORT).show() }
            }
        )
    }

    uiState.lastScanResult?.let { result ->
        ResultBottomSheet(
            result = result,
            onDismiss = viewModel::onDismissBottomSheet,
            onAction = { action ->
                handleScanAction(
                    context = context,
                    action = action,
                    unavailableLabel = actionUnavailableLabel,
                    onRequestWifiPermissions = { wifi ->
                        pendingWifiConnect = wifi
                        wifiPermissionLauncher.launch(requiredWifiPermissions())
                    }
                )
                viewModel.onDismissBottomSheet()
            }
        )
    }
}

private fun requiredWifiPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
    } else {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

private fun hasWifiPermissions(context: Context): Boolean =
    requiredWifiPermissions().any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

private fun handleScanAction(
    context: Context,
    action: ScanAction,
    unavailableLabel: String,
    onRequestWifiPermissions: (ScanContent.Wifi) -> Unit
) {
    when (action) {
        is ScanAction.OpenBrowser -> {
            launchSafely(context, Intent(Intent.ACTION_VIEW, Uri.parse(action.url)), unavailableLabel)
        }
        is ScanAction.CopyText -> {
            copyToClipboard(context, action.text)
            Toast.makeText(context, context.getString(R.string.copied_to_clipboard), Toast.LENGTH_SHORT).show()
        }
        is ScanAction.SearchWeb -> {
            val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, action.query)
            }
            val searchStarted = runCatching { context.startActivity(searchIntent) }.isSuccess
            if (!searchStarted) {
                val browserIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/search?q=${Uri.encode(action.query)}")
                )
                launchSafely(context, browserIntent, unavailableLabel)
            }
        }
        is ScanAction.CopyWifi -> {
            copyWifiToClipboard(context, action.wifi)
            Toast.makeText(context, context.getString(R.string.wifi_copied), Toast.LENGTH_SHORT).show()
        }
        is ScanAction.ConnectWifi -> {
            val wifi = action.wifi
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                copyWifiToClipboard(context, wifi)
                Toast.makeText(context, context.getString(R.string.wifi_connect_unsupported), Toast.LENGTH_LONG).show()
            } else if (hasWifiPermissions(context)) {
                launchWifiAddNetworkDialog(context, wifi)
            } else {
                onRequestWifiPermissions(wifi)
            }
        }
        is ScanAction.AddContact -> {
            val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                action.contact.name.takeIf { it.isNotBlank() }?.let {
                    putExtra(ContactsContract.Intents.Insert.NAME, it)
                }
                action.contact.phone?.takeIf { it.isNotBlank() }?.let {
                    putExtra(ContactsContract.Intents.Insert.PHONE, it)
                }
                action.contact.email?.takeIf { it.isNotBlank() }?.let {
                    putExtra(ContactsContract.Intents.Insert.EMAIL, it)
                }
                action.contact.organization?.takeIf { it.isNotBlank() }?.let {
                    putExtra(ContactsContract.Intents.Insert.COMPANY, it)
                }
            }
            launchSafely(context, intent, unavailableLabel)
        }
        is ScanAction.SendEmail -> {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${action.email.address}")).apply {
                action.email.subject?.takeIf { it.isNotBlank() }?.let {
                    putExtra(Intent.EXTRA_SUBJECT, it)
                }
                action.email.body?.takeIf { it.isNotBlank() }?.let {
                    putExtra(Intent.EXTRA_TEXT, it)
                }
            }
            launchSafely(context, intent, unavailableLabel)
        }
        is ScanAction.Dial -> {
            launchSafely(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:${action.number}")), unavailableLabel)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun launchWifiAddNetworkDialog(context: Context, wifi: ScanContent.Wifi) {
    if (wifi.ssid.isBlank()) {
        copyWifiToClipboard(context, wifi)
        Toast.makeText(context, context.getString(R.string.wifi_invalid_data), Toast.LENGTH_LONG).show()
        return
    }
    val encryption = wifi.encryption.trim().lowercase(Locale.ROOT)
    if (encryption == "wep") {
        copyWifiToClipboard(context, wifi)
        Toast.makeText(context, context.getString(R.string.wifi_wep_unsupported), Toast.LENGTH_LONG).show()
        return
    }
    val suggestion = try {
        val builder = WifiNetworkSuggestion.Builder().setSsid(wifi.ssid)
        when {
            encryption.isEmpty() || encryption == "nopass" || encryption == "none" || encryption == "open" -> Unit
            encryption.contains("wpa3") || encryption == "sae" -> builder.setWpa3Passphrase(wifi.password)
            else -> builder.setWpa2Passphrase(wifi.password)
        }
        builder.build()
    } catch (e: Exception) {
        copyWifiToClipboard(context, wifi)
        Toast.makeText(context, context.getString(R.string.wifi_invalid_data), Toast.LENGTH_LONG).show()
        return
    }
    val networks = arrayListOf(suggestion)
    val intent = Intent(Settings.ACTION_WIFI_ADD_NETWORKS).apply {
        putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, networks)
    }
    val started = runCatching { context.startActivity(intent) }.isSuccess
    if (!started) {
        copyWifiToClipboard(context, wifi)
        Toast.makeText(context, context.getString(R.string.wifi_connect_unavailable), Toast.LENGTH_LONG).show()
    }
}

private fun launchSafely(context: Context, intent: Intent, unavailableLabel: String) {
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, unavailableLabel, Toast.LENGTH_SHORT).show() }
}

private fun copyToClipboard(context: Context, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Scan", value))
}

private fun copyWifiToClipboard(context: Context, wifi: ScanContent.Wifi) {
    val payload = QrPayloadBuilder.build(
        QrType.Wifi(
            ssid = wifi.ssid,
            password = wifi.password,
            encryption = wifi.encryption
        )
    )
    copyToClipboard(context, payload)
}
