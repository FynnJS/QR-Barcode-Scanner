package com.gamingfynn.qrbarcodescanner.ui.scanner

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel = hiltViewModel(),
    mainViewModel: MainViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val mainUiState by mainViewModel.uiState.collectAsState()
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val noQrLabel = stringResource(R.string.no_qr_found)

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let { viewModel.scanFromGallery(context, it, noQrLabel) }
        }
    )

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    if (cameraPermissionState.status.isGranted) {
        Box(modifier = Modifier.fillMaxSize()) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                isTorchEnabled = uiState.isTorchEnabled,
                isFrontCamera = uiState.isFrontCamera,
                zoomRatio = uiState.zoomRatio,
                onBarcodeScanned = viewModel::onBarcodeScanned,
                onZoomChanged = viewModel::onZoomChanged
            )
            
            ScanFrame()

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
                        label = { Text("Batch Mode", color = Color.White) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (uiState.isBatchMode) Icons.Default.Layers else Icons.Default.LayersClear,
                                contentDescription = null,
                                tint = if (uiState.isBatchMode) MaterialTheme.colorScheme.primary else Color.White
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.Black.copy(alpha = 0.5f),
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                        ),
                        border = null
                    )
                    if (uiState.isPrivateMode) {
                        AssistChip(
                            onClick = {},
                            label = { Text("Privat", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = Color.White) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = Color.Black.copy(alpha = 0.5f)),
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
                            containerColor = Color.Black.copy(alpha = 0.5f)
                        )
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = Color.White)
                    }
                    
                    Spacer(Modifier.width(8.dp))

                    // Camera Switch Button
                    IconButton(
                        onClick = viewModel::toggleCamera,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.5f)
                        )
                    ) {
                        Icon(Icons.Default.FlipCameraAndroid, contentDescription = "Switch Camera", tint = Color.White)
                    }

                    Spacer(Modifier.width(8.dp))

                    // Torch Toggle
                    IconButton(
                        onClick = viewModel::toggleTorch,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.5f)
                        )
                    ) {
                        Icon(
                            imageVector = if (uiState.isTorchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                            contentDescription = "Toggle Torch",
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
                            text = "${uiState.batchScanCount} Scans gespeichert",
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
        PermissionDialog(
            onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
            onOpenSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            }
        )
    }

    uiState.lastScanResult?.let { result ->
        ResultBottomSheet(
            result = result,
            onDismiss = viewModel::onDismissBottomSheet,
            onAction = { content -> handleScanAction(context, content) }
        )
    }
}

private fun handleScanAction(context: Context, content: ScanContent) {
    when (content) {
        is ScanContent.Url -> {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(content.url)))
        }
        is ScanContent.Email -> {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${content.address}")).apply {
                putExtra(Intent.EXTRA_SUBJECT, content.subject)
                putExtra(Intent.EXTRA_TEXT, content.body)
            }
            context.startActivity(intent)
        }
        is ScanContent.Phone -> {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${content.number}")))
        }
        is ScanContent.Contact -> {
            val intent = Intent(android.provider.ContactsContract.Intents.Insert.ACTION).apply {
                type = android.provider.ContactsContract.RawContacts.CONTENT_TYPE
                putExtra(android.provider.ContactsContract.Intents.Insert.NAME, content.name)
                putExtra(android.provider.ContactsContract.Intents.Insert.PHONE, content.phone)
                putExtra(android.provider.ContactsContract.Intents.Insert.EMAIL, content.email)
            }
            context.startActivity(intent)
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
