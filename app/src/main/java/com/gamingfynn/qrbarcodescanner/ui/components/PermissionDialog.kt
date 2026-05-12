package com.gamingfynn.qrbarcodescanner.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun PermissionDialog(
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { },
        title = { Text("Kamera-Berechtigung erforderlich") },
        text = { Text("Diese App benötigt Zugriff auf die Kamera, um QR-Codes und Barcodes scannen zu können.") },
        confirmButton = {
            TextButton(onClick = onRequestPermission) {
                Text("Berechtigung anfordern")
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenSettings) {
                Text("Einstellungen öffnen")
            }
        }
    )
}
