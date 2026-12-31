package com.gamingfynn.qrbarcodescanner.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gamingfynn.qrbarcodescanner.R

@Composable
fun PermissionDialog(
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    permanentlyDenied: Boolean = false
) {
    AlertDialog(
        onDismissRequest = { },
        title = { Text(stringResource(R.string.camera_permission_title)) },
        text = {
            Text(
                stringResource(
                    if (permanentlyDenied) {
                        R.string.camera_permission_permanently_denied
                    } else {
                        R.string.camera_permission_message
                    }
                )
            )
        },
        confirmButton = {
            if (permanentlyDenied) {
                TextButton(onClick = onOpenSettings) {
                    Text(stringResource(R.string.open_settings))
                }
            } else {
                TextButton(onClick = onRequestPermission) {
                    Text(stringResource(R.string.request_permission))
                }
            }
        },
        dismissButton = {
            if (!permanentlyDenied) {
                TextButton(onClick = onOpenSettings) {
                    Text(stringResource(R.string.open_settings))
                }
            }
        }
    )
}
