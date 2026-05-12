package com.gamingfynn.qrbarcodescanner.ui.scanner

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.gamingfynn.qrbarcodescanner.ui.components.PermissionDialog
import com.gamingfynn.qrbarcodescanner.ui.components.ResultBottomSheet
import com.gamingfynn.qrbarcodescanner.ui.components.ScanFrame
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val context = LocalContext.current

    if (cameraPermissionState.status.isGranted) {
        Box(modifier = Modifier.fillMaxSize()) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                isTorchEnabled = uiState.isTorchEnabled,
                zoomRatio = uiState.zoomRatio,
                onBarcodeScanned = viewModel::onBarcodeScanned
            )
            
            ScanFrame()

            IconButton(
                onClick = viewModel::toggleTorch,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .padding(top = 32.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                )
            ) {
                Icon(
                    imageVector = if (uiState.isTorchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                    contentDescription = "Toggle Torch",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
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
            onAction = { content -> /* Handle intelligent actions */ }
        )
    }
}
