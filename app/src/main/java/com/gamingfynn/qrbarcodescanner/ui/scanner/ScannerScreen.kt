package com.gamingfynn.qrbarcodescanner.ui.scanner

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.gamingfynn.qrbarcodescanner.MainViewModel
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent
import com.gamingfynn.qrbarcodescanner.ui.components.PermissionDialog
import com.gamingfynn.qrbarcodescanner.ui.components.ResultBottomSheet
import com.gamingfynn.qrbarcodescanner.ui.components.ScanFrame
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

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
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Batch Mode Toggle
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.isBatchMode,
                        onClick = viewModel::toggleBatchMode,
                        label = { Text(stringResource(R.string.batch_mode), color = Color.White) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (uiState.isBatchMode) Icons.Default.Layers else Icons.Default.LayersClear,
                                contentDescription = null,
                                tint = if (uiState.isBatchMode) MaterialTheme.colorScheme.primary else Color.White
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xB30A1722),
                            labelColor = Color.White,
                            iconColor = Color.White,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                        ),
                        border = null
                    )
                    if (uiState.isPrivateMode) {
                        AssistChip(
                            onClick = {},
                            label = { Text(stringResource(R.string.private_mode_short), color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = Color.White) },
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
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 100.dp)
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
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp)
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
            onAction = { content -> handleScanAction(context, content, actionUnavailableLabel) }
        )
    }
}

private fun handleScanAction(context: Context, content: ScanContent, unavailableLabel: String) {
    fun launchSafely(intent: Intent) {
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, unavailableLabel, Toast.LENGTH_SHORT).show() }
    }
    when (content) {
        is ScanContent.Url -> {
            launchSafely(Intent(Intent.ACTION_VIEW, Uri.parse(content.url)))
        }
        is ScanContent.Email -> {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${content.address}")).apply {
                putExtra(Intent.EXTRA_SUBJECT, content.subject)
                putExtra(Intent.EXTRA_TEXT, content.body)
            }
            launchSafely(intent)
        }
        is ScanContent.Phone -> {
            launchSafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${content.number}")))
        }
        is ScanContent.Contact -> {
            val intent = Intent(android.provider.ContactsContract.Intents.Insert.ACTION).apply {
                type = android.provider.ContactsContract.RawContacts.CONTENT_TYPE
                putExtra(android.provider.ContactsContract.Intents.Insert.NAME, content.name)
                putExtra(android.provider.ContactsContract.Intents.Insert.PHONE, content.phone)
                putExtra(android.provider.ContactsContract.Intents.Insert.EMAIL, content.email)
            }
            launchSafely(intent)
        }
        is ScanContent.Text, is ScanContent.Wifi -> {
            val value = when (content) {
                is ScanContent.Text -> content.content
                is ScanContent.Wifi -> "WIFI:S:${content.ssid};T:${content.encryption};P:${content.password};;"
            }
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Scan", value))
        }
    }
}
