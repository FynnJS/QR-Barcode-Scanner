package com.gamingfynn.qrbarcodescanner.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.gamingfynn.qrbarcodescanner.R
import androidx.compose.runtime.Composable

@Composable
fun PermissionDialog(
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { },
        title = { Text(stringResource(R.string.camera_permission_title)) },
        text = { Text(stringResource(R.string.camera_permission_message)) },
        confirmButton = {
            TextButton(onClick = onRequestPermission) {
                Text(stringResource(R.string.request_permission))
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenSettings) {
                Text(stringResource(R.string.open_settings))
            }
        }
    )
}
