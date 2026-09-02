package com.gamingfynn.qrbarcodescanner.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultBottomSheet(
    result: ScanResult,
    onDismiss: () -> Unit,
    onAction: (ScanContent) -> Unit
) {
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.scan_result),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            AssistChip(
                onClick = { },
                label = { Text(result.type) },
                leadingIcon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) }
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            SelectionContainer {
                Text(
                    text = result.rawValue,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            ActionButtons(
                content = result.content,
                onAction = onAction,
                onShare = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, result.rawValue)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, context.getString(R.string.share))) }
                        .onFailure { Toast.makeText(context, context.getString(R.string.action_unavailable), Toast.LENGTH_SHORT).show() }
                }
            )
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun SelectionContainer(content: @Composable () -> Unit) {
    androidx.compose.foundation.text.selection.SelectionContainer {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionButtons(
    content: ScanContent,
    onAction: (ScanContent) -> Unit,
    onShare: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (content) {
            is ScanContent.Url -> {
                Button(onClick = { onAction(content) }) {
                    Icon(Icons.Default.Language, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.open_browser))
                }
            }
            is ScanContent.Wifi -> {
                Button(onClick = { onAction(content) }) {
                    Icon(Icons.Default.Wifi, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.connect_wifi))
                }
            }
            is ScanContent.Contact -> {
                Button(onClick = { onAction(content) }) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.add_contact))
                }
            }
            is ScanContent.Email -> {
                Button(onClick = { onAction(content) }) {
                    Icon(Icons.Default.Email, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.send_email))
                }
            }
            is ScanContent.Phone -> {
                Button(onClick = { onAction(content) }) {
                    Icon(Icons.Default.Phone, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.call))
                }
            }
            is ScanContent.Text -> {
                Button(onClick = { onAction(content) }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.copy_text))
                }
                Button(onClick = { onAction(content) }) {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.search_google))
                }
            }
        }
        
        OutlinedButton(onClick = onShare) {
            Icon(Icons.Default.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.share))
        }
    }
}
