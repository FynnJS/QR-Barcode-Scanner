package com.gamingfynn.qrbarcodescanner.ui.history

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import com.gamingfynn.qrbarcodescanner.util.CsvExportResult
import com.gamingfynn.qrbarcodescanner.util.ExportManager
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

@Suppress("DEPRECATION")
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = hiltViewModel(),
    historyLockEnabled: Boolean? = null
) {
    if (historyLockEnabled == null) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {}
        return
    }
    val lockEnabled = historyLockEnabled
    val context = LocalContext.current
    val lockGate = remember { HistoryLockGate() }
    val unlocked by lockGate.unlocked.collectAsState()
    val keyguardManager = remember(context) {
        context.getSystemService(KeyguardManager::class.java)
    }
    var deviceSecure by remember { mutableStateOf(keyguardManager?.isDeviceSecure == true) }
    var authUnavailable by remember { mutableStateOf(false) }
    var hasPrompted by rememberSaveable { mutableStateOf(false) }

    val authLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            authUnavailable = false
            lockGate.unlock()
        }
    }

    val launchAuthentication: () -> Unit = {
        val manager = keyguardManager
        if (manager == null || !manager.isDeviceSecure) {
            deviceSecure = false
            authUnavailable = true
        } else {
            val intent = manager.createConfirmDeviceCredentialIntent(
                context.getString(R.string.history_locked_title),
                context.getString(R.string.history_locked_message)
            )
            if (intent == null) {
                authUnavailable = true
            } else {
                runCatching { authLauncher.launch(intent) }
                    .onFailure { authUnavailable = true }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, lockGate) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> lockGate.lock()
                Lifecycle.Event.ON_RESUME -> {
                    val secure = keyguardManager?.isDeviceSecure == true
                    deviceSecure = secure
                    if (secure) authUnavailable = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(lockEnabled) {
        if (lockEnabled) {
            lockGate.lock()
        } else {
            hasPrompted = false
        }
    }

    val isLocked = lockGate.isLocked(lockEnabled)
    LaunchedEffect(isLocked, deviceSecure) {
        if (isLocked && !hasPrompted) {
            hasPrompted = true
            launchAuthentication()
        }
    }

    if (isLocked) {
        val actionUnavailableLabel = stringResource(R.string.action_unavailable)
        LockedHistoryScreen(
            deviceSecure = deviceSecure,
            authUnavailable = authUnavailable,
            onUnlock = {
                authUnavailable = false
                launchAuthentication()
            },
            onOpenSecuritySettings = {
                runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                    .onFailure {
                        Toast.makeText(context, actionUnavailableLabel, Toast.LENGTH_SHORT).show()
                    }
            }
        )
    } else {
        HistoryContent(viewModel)
    }
}

@Composable
private fun LockedHistoryScreen(
    deviceSecure: Boolean,
    authUnavailable: Boolean,
    onUnlock: () -> Unit,
    onOpenSecuritySettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.history_locked_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(
                        when {
                            !deviceSecure -> R.string.history_lock_no_device_lock
                            authUnavailable -> R.string.history_lock_unavailable
                            else -> R.string.history_locked_message
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (deviceSecure) {
                    Button(onClick = onUnlock) {
                        Icon(Icons.Default.LockOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.history_unlock))
                    }
                } else {
                    Button(onClick = onOpenSecuritySettings) {
                        Text(stringResource(R.string.open_settings))
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HistoryContent(viewModel: HistoryViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    var showStats by remember { mutableStateOf(false) }
    var editingScan by remember { mutableStateOf<ScanResult?>(null) }
    var detailScan by remember { mutableStateOf<ScanResult?>(null) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var isDeleteAll by remember { mutableStateOf(true) }

    fun showDeleteUndoSnackbar(deletedScans: List<ScanResult>) {
        if (deletedScans.isEmpty()) return
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = context.getString(R.string.scan_deleted),
                actionLabel = context.getString(R.string.undo),
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreScans(deletedScans)
            }
        }
    }

    fun exportScans(scans: List<ScanResult>) {
        scope.launch {
            val result = ExportManager.exportToCsv(context, scans)
            val message = when (result) {
                is CsvExportResult.Success -> context.getString(R.string.export_success, result.count)
                CsvExportResult.Empty -> context.getString(R.string.export_empty)
                is CsvExportResult.Error -> context.getString(result.messageRes)
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(stringResource(if (isDeleteAll) R.string.delete_all else R.string.delete)) },
            text = { Text(stringResource(if (isDeleteAll) R.string.delete_confirm else R.string.delete_selected_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val deletedScans = if (isDeleteAll) uiState.allScans else uiState.selectedScans
                        if (isDeleteAll) {
                            viewModel.clearHistory()
                        } else {
                            viewModel.deleteSelected()
                        }
                        showDeleteUndoSnackbar(deletedScans)
                        showDeleteConfirmation = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            ) {
            if (uiState.isSelectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = viewModel::clearSelection) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel))
                        }
                        Text(
                            text = "${uiState.selectedIds.size} ${stringResource(R.string.items_selected)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row {
                        IconButton(onClick = { exportScans(uiState.selectedScans) }) {
                            Icon(Icons.Default.Share, contentDescription = stringResource(R.string.export_selected))
                        }
                        IconButton(onClick = viewModel::favoriteSelected) {
                            Icon(Icons.Default.Star, contentDescription = stringResource(R.string.favorite_selected))
                        }
                        IconButton(onClick = {
                            isDeleteAll = false
                            showDeleteConfirmation = true
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_selected), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.history),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row {
                        IconButton(onClick = { showStats = true }) {
                            Icon(Icons.Default.BarChart, contentDescription = stringResource(R.string.statistics))
                        }
                        IconButton(onClick = { exportScans(uiState.scans) }) {
                            Icon(Icons.Default.Share, contentDescription = stringResource(R.string.export_scans))
                        }
                        IconButton(onClick = {
                            isDeleteAll = true
                            showDeleteConfirmation = true
                        }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.delete_all))
                        }
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(stringResource(R.string.search_history)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    shape = CircleShape,
                    singleLine = true
                )

                // Category Filters
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedCategory == null,
                        onClick = { viewModel.onCategorySelected(null) },
                        label = { Text(stringResource(R.string.all)) }
                    )
                    
                    FilterChip(
                        selected = uiState.showOnlyFavorites,
                        onClick = viewModel::toggleFavoritesFilter,
                        label = { Text(stringResource(R.string.favorites)) },
                        leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )

                    ScanCategory.entries.forEach { category ->
                        FilterChip(
                            selected = uiState.selectedCategory == category,
                            onClick = { viewModel.onCategorySelected(category) },
                            label = { Text(category.name) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DateFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.selectedDateFilter == filter,
                            onClick = { viewModel.onDateFilterSelected(filter) },
                            label = { Text(dateFilterLabel(filter)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistorySortMode.entries.forEach { sortMode ->
                        FilterChip(
                            selected = uiState.sortMode == sortMode,
                            onClick = { viewModel.onSortModeSelected(sortMode) },
                            label = { Text(sortModeLabel(sortMode)) }
                        )
                    }
                }

                if (uiState.scans.isEmpty()) {
                    EmptyHistoryState()
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(uiState.scans, key = { it.id }) { scan ->
                            HistoryItem(
                                scan = scan,
                                isSelected = uiState.selectedIds.contains(scan.id),
                                isSelectionMode = uiState.isSelectionMode,
                                onDelete = {
                                    viewModel.deleteScan(scan)
                                    showDeleteUndoSnackbar(listOf(scan))
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(scan) },
                                onToggleSelection = { viewModel.toggleSelection(scan.id) },
                                onEditNote = { editingScan = scan },
                                onOpenDetail = { detailScan = scan }
                            )
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(16.dp)
        )
        }
    }

    if (showStats) {
        StatisticsDialog(scans = uiState.allScans, onDismiss = { showStats = false })
    }

    editingScan?.let { scan ->
        NoteDialog(
            initialNote = scan.note ?: "",
            onDismiss = { editingScan = null },
            onSave = { note ->
                viewModel.updateNote(scan.id, note.ifBlank { null })
                editingScan = null
            }
        )
    }

    detailScan?.let { scan ->
        ScanDetailDialog(
            scan = scan,
            onDismiss = { detailScan = null },
            onEditNote = {
                editingScan = scan
                detailScan = null
            }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HistoryItem(
    scan: ScanResult,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleSelection: () -> Unit,
    onEditNote: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd. MMM, HH:mm", Locale.getDefault()) }
    
    ListItem(
        headlineContent = {
            Text(
                text = scan.rawValue,
                maxLines = 1,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        supportingContent = {
            Column {
                Text(
                    text = "${scan.type} • ${dateFormat.format(Date(scan.timestamp))}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (!scan.note.isNullOrBlank()) {
                    Text(
                        text = scan.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        fontStyle = FontStyle.Italic
                    )
                }
            }
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(
                        imageVector = getCategoryIcon(scan.category),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        trailingContent = {
            Row {
                IconButton(onClick = onEditNote) {
                    Icon(
                        imageVector = if (scan.note.isNullOrBlank()) Icons.AutoMirrored.Filled.NoteAdd else Icons.Default.EditNote,
                        contentDescription = stringResource(if (scan.note.isNullOrBlank()) R.string.add_note else R.string.edit_note),
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (scan.isFavorite) Icons.Default.Star else Icons.Default.StarOutline,
                        contentDescription = stringResource(R.string.favorites),
                        tint = if (scan.isFavorite) Color(0xFFFFB300) else MaterialTheme.colorScheme.outline
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.outline)
                }
            }
        },
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .combinedClickable(
                onClick = { if (isSelectionMode) onToggleSelection() else onOpenDetail() },
                onLongClick = onToggleSelection
            )
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else Color.Transparent)
    )
}

@Composable
fun ScanDetailDialog(
    scan: ScanResult,
    onDismiss: () -> Unit,
    onEditNote: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd. MMM yyyy, HH:mm:ss", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scan_details)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(scan.rawValue, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                Text("${stringResource(R.string.type)}: ${scan.type}")
                Text("${stringResource(R.string.category)}: ${scan.category.name}")
                Text("${stringResource(R.string.date)}: ${dateFormat.format(Date(scan.timestamp))}")
                if (!scan.note.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(scan.note, color = MaterialTheme.colorScheme.primary, fontStyle = FontStyle.Italic)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onEditNote) {
                Text(stringResource(R.string.edit_note))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.ok))
            }
        }
    )
}

@Composable
fun NoteDialog(
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialNote) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_note)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.note_placeholder)) },
                maxLines = 3
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun StatisticsDialog(
    scans: List<ScanResult>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.statistics)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("${stringResource(R.string.total_scans)}: ${scans.size}", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.scans_by_category), style = MaterialTheme.typography.titleSmall)
                
                val stats = scans.groupBy { it.category }
                ScanCategory.entries.forEach { category ->
                    val count = stats[category]?.size ?: 0
                    if (count > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(category.name)
                            Text(count.toString(), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.ok))
            }
        }
    )
}

@Composable
fun EmptyHistoryState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.History,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.outlineVariant
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.no_scans),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun dateFilterLabel(filter: DateFilter): String {
    return when (filter) {
        DateFilter.ALL -> stringResource(R.string.date_filter_all)
        DateFilter.TODAY -> stringResource(R.string.date_filter_today)
        DateFilter.WEEK -> stringResource(R.string.date_filter_week)
        DateFilter.MONTH -> stringResource(R.string.date_filter_month)
    }
}

@Composable
private fun sortModeLabel(sortMode: HistorySortMode): String {
    return when (sortMode) {
        HistorySortMode.NEWEST -> stringResource(R.string.sort_newest)
        HistorySortMode.OLDEST -> stringResource(R.string.sort_oldest)
        HistorySortMode.FAVORITES -> stringResource(R.string.favorites)
        HistorySortMode.TYPE -> stringResource(R.string.type)
    }
}

fun getCategoryIcon(category: ScanCategory): ImageVector {
    return when (category) {
        ScanCategory.URL -> Icons.Default.Language
        ScanCategory.WIFI -> Icons.Default.Wifi
        ScanCategory.CONTACT -> Icons.Default.ContactPage
        ScanCategory.EMAIL -> Icons.Default.Email
        ScanCategory.PHONE -> Icons.Default.Phone
        ScanCategory.PRODUCT -> Icons.Default.Inventory
        ScanCategory.TEXT -> Icons.Default.Description
        ScanCategory.OTHER -> Icons.Default.QrCode
    }
}
