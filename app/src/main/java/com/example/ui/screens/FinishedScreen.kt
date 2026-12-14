package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.model.DownloadItemEntity
import com.example.data.model.MediaCategory
import com.example.data.model.SortOption
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GetItCard
import com.example.ui.components.MediaTypeBadgeIcon
import com.example.ui.components.VaultPinDialog
import com.example.ui.theme.LocalGetItColors
import com.example.util.FormatUtils
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FinishedScreen(
    publicDownloads: List<DownloadItemEntity>,
    privateDownloads: List<DownloadItemEntity>,
    selectedCategory: MediaCategory,
    searchQuery: String,
    sortOption: SortOption,
    isGridView: Boolean,
    isVaultUnlocked: Boolean,
    hasVaultPin: Boolean,
    biometricEnabled: Boolean,
    onCategorySelect: (MediaCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionSelect: (SortOption) -> Unit,
    onToggleGridView: () -> Unit,
    onUnlockVault: () -> Unit,
    onLockVault: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onSetPin: (String) -> Unit,
    onPlayMedia: (DownloadItemEntity) -> Unit,
    onRename: (DownloadItemEntity, String) -> Unit,
    onTogglePrivate: (DownloadItemEntity, Boolean) -> Unit,
    onDelete: (DownloadItemEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSortMenu by remember { mutableStateOf(false) }
    var showPinUnlockDialog by remember { mutableStateOf(false) }
    var showCreatePinDialog by remember { mutableStateOf(false) }
    var pendingPrivateMoveItem by remember { mutableStateOf<DownloadItemEntity?>(null) }

    var renameTarget by remember { mutableStateOf<DownloadItemEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DownloadItemEntity?>(null) }
    var infoTarget by remember { mutableStateOf<DownloadItemEntity?>(null) }
    var imagePreviewTarget by remember { mutableStateOf<DownloadItemEntity?>(null) }

    BackHandler(enabled = isVaultUnlocked) {
        onLockVault()
    }

    val sourceList = if (isVaultUnlocked) privateDownloads else publicDownloads
    val filteredList = remember(sourceList, selectedCategory, searchQuery, sortOption) {
        sourceList
            .filter { item ->
                (selectedCategory == MediaCategory.ALL || item.mediaCategory == selectedCategory) &&
                    (searchQuery.isBlank() || item.fileName.contains(searchQuery, ignoreCase = true))
            }
            .let { list ->
                when (sortOption) {
                    SortOption.DATE_DESC -> list.sortedByDescending { it.completedAt }
                    SortOption.NAME_ASC -> list.sortedBy { it.fileName.lowercase() }
                    SortOption.SIZE_DESC -> list.sortedByDescending { it.totalBytes }
                }
            }
    }

    fun openFileItem(item: DownloadItemEntity) {
        when (item.mediaCategory) {
            MediaCategory.VIDEOS, MediaCategory.MUSIC -> onPlayMedia(item)
            MediaCategory.IMAGES -> imagePreviewTarget = item
            else -> {
                val file = File(item.filePath)
                if (!file.exists()) {
                    onShowMessage("File not found on storage")
                    return
                }
                runCatching {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, item.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Open with"))
                }.onFailure {
                    onShowMessage("No app installed to open this file type")
                }
            }
        }
    }

    fun shareFileItem(item: DownloadItemEntity) {
        val file = File(item.filePath)
        if (!file.exists()) {
            onShowMessage("File not found on storage")
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = item.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share ${item.fileName}"))
        }.onFailure {
            onShowMessage("Unable to share file")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Vault active banner
        if (isVaultUnlocked) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Private Folder",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Protected by PIN • Hidden from main history",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    TextButton(
                        onClick = onLockVault,
                        modifier = Modifier.testTag("lock_vault_button")
                    ) {
                        Text("Lock", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Category sub-filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaCategory.entries.forEach { cat ->
                val selected = cat == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelect(cat) },
                    label = {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("filter_chip_${cat.name.lowercase()}")
                )
            }
        }

        // Search + Sort + Grid/List + Private Folder lock button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search files…", style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = LocalGetItColors.current.cardBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("finished_search_field")
            )

            // Sort dropdown
            Box {
                Surface(
                    onClick = { showSortMenu = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LocalGetItColors.current.cardBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sort_files_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort files")
                    }
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    SortOption.entries.forEach { opt ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = opt.label,
                                    fontWeight = if (opt == sortOption) FontWeight.Bold else FontWeight.Normal,
                                    color = if (opt == sortOption) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                onSortOptionSelect(opt)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }

            // Grid / List toggle
            Surface(
                onClick = onToggleGridView,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LocalGetItColors.current.cardBorder),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("toggle_grid_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = if (isGridView) "Switch to list view" else "Switch to grid view"
                    )
                }
            }

            // Private Folder lock icon button
            Surface(
                onClick = {
                    if (isVaultUnlocked) {
                        onLockVault()
                    } else if (!hasVaultPin) {
                        showCreatePinDialog = true
                    } else {
                        showPinUnlockDialog = true
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = if (isVaultUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("private_folder_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isVaultUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = "Private folder",
                        tint = if (isVaultUnlocked) Color.White else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredList.isEmpty()) {
            EmptyStateView(
                title = if (isVaultUnlocked) "Private folder is empty" else "No history",
                subtitle = if (isVaultUnlocked) "Move any downloaded file here to protect it behind your PIN."
                else if (searchQuery.isNotBlank()) "No downloaded files match \"$searchQuery\"."
                else "Finished downloads will appear here ready for offline playback.",
                modifier = Modifier.weight(1f)
            )
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredList, key = { it.id }) { item ->
                    FinishedGridItemCard(
                        item = item,
                        inVault = isVaultUnlocked,
                        onOpen = { openFileItem(item) },
                        onShare = { shareFileItem(item) },
                        onRename = { renameTarget = item },
                        onMovePrivacy = {
                            if (!item.isPrivate && !hasVaultPin) {
                                pendingPrivateMoveItem = item
                                showCreatePinDialog = true
                            } else {
                                onTogglePrivate(item, !item.isPrivate)
                            }
                        },
                        onDelete = { deleteTarget = item },
                        onInfo = { infoTarget = item }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredList, key = { it.id }) { item ->
                    FinishedListItemCard(
                        item = item,
                        inVault = isVaultUnlocked,
                        onOpen = { openFileItem(item) },
                        onShare = { shareFileItem(item) },
                        onRename = { renameTarget = item },
                        onMovePrivacy = {
                            if (!item.isPrivate && !hasVaultPin) {
                                pendingPrivateMoveItem = item
                                showCreatePinDialog = true
                            } else {
                                onTogglePrivate(item, !item.isPrivate)
                            }
                        },
                        onDelete = { deleteTarget = item },
                        onInfo = { infoTarget = item }
                    )
                }
            }
        }
    }

    // PIN Unlock Dialog
    if (showPinUnlockDialog) {
        VaultPinDialog(
            title = "Unlock Private Folder",
            subtitle = "Enter your 4-digit PIN to view private files",
            isSetupMode = false,
            biometricEnabled = biometricEnabled,
            onVerifyPin = onVerifyPin,
            onSuccess = {
                showPinUnlockDialog = false
                onUnlockVault()
            },
            onDismiss = { showPinUnlockDialog = false }
        )
    }

    // Create PIN Dialog
    if (showCreatePinDialog) {
        VaultPinDialog(
            title = "Set Private Folder PIN",
            subtitle = "Create a 4-digit PIN to lock your private files",
            isSetupMode = true,
            biometricEnabled = false,
            onVerifyPin = { true },
            onPinCreated = { newPin ->
                onSetPin(newPin)
                showCreatePinDialog = false
                val moveItem = pendingPrivateMoveItem
                if (moveItem != null) {
                    onTogglePrivate(moveItem, true)
                    pendingPrivateMoveItem = null
                } else {
                    onUnlockVault()
                }
            },
            onSuccess = {},
            onDismiss = {
                showCreatePinDialog = false
                pendingPrivateMoveItem = null
            }
        )
    }

    // Rename Dialog
    renameTarget?.let { item ->
        var newName by remember(item.id) { mutableStateOf(item.fileName) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename file") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("File name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRename(item, newName)
                        renameTarget = null
                    },
                    enabled = newName.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete file?") },
            text = { Text("Permanently delete \"${item.fileName}\" from your device?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(item)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    // File Info Dialog
    infoTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            title = { Text("File info", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoRow("Name", item.fileName)
                    InfoRow("Category", item.mediaCategory.label)
                    InfoRow("Type", item.mimeType)
                    InfoRow("Size", FormatUtils.formatBytes(item.totalBytes))
                    InfoRow("Downloaded", FormatUtils.formatDate(item.completedAt))
                    InfoRow("Saved path", item.filePath)
                    InfoRow("Source URL", item.url)
                }
            },
            confirmButton = {
                Button(onClick = { infoTarget = null }) { Text("Close") }
            }
        )
    }

    // Built-in Image Preview Dialog
    imagePreviewTarget?.let { item ->
        Dialog(
            onDismissRequest = { imagePreviewTarget = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = File(item.filePath),
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 32.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.fileName,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { shareFileItem(item) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share image", tint = Color.White)
                        }
                        IconButton(onClick = { imagePreviewTarget = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close viewer", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FinishedListItemCard(
    item: DownloadItemEntity,
    inVault: Boolean,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onMovePrivacy: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    GetItCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onOpen,
                onLongClick = { menuExpanded = true }
            )
            .testTag("finished_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.mediaCategory == MediaCategory.IMAGES && File(item.filePath).exists()) {
                AsyncImage(
                    model = File(item.filePath),
                    contentDescription = item.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                MediaTypeBadgeIcon(
                    category = item.mediaCategory,
                    fileName = item.fileName,
                    size = 52.dp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${FormatUtils.formatBytes(item.totalBytes)} • ${FormatUtils.formatDate(item.completedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("finished_menu_${item.id}")
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "File options")
                }
                FinishedItemDropdownMenu(
                    expanded = menuExpanded,
                    inVault = inVault,
                    onDismiss = { menuExpanded = false },
                    onOpen = onOpen,
                    onShare = onShare,
                    onRename = onRename,
                    onMovePrivacy = onMovePrivacy,
                    onDelete = onDelete,
                    onInfo = onInfo
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FinishedGridItemCard(
    item: DownloadItemEntity,
    inVault: Boolean,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onMovePrivacy: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    GetItCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onOpen,
                onLongClick = { menuExpanded = true }
            )
            .testTag("finished_grid_item_${item.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.35f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (item.mediaCategory == MediaCategory.IMAGES && File(item.filePath).exists()) {
                    AsyncImage(
                        model = File(item.filePath),
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    MediaTypeBadgeIcon(
                        category = item.mediaCategory,
                        fileName = item.fileName,
                        size = 56.dp
                    )
                }

                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "File options")
                    }
                    FinishedItemDropdownMenu(
                        expanded = menuExpanded,
                        inVault = inVault,
                        onDismiss = { menuExpanded = false },
                        onOpen = onOpen,
                        onShare = onShare,
                        onRename = onRename,
                        onMovePrivacy = onMovePrivacy,
                        onDelete = onDelete,
                        onInfo = onInfo
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${FormatUtils.formatBytes(item.totalBytes)} • ${FormatUtils.formatDate(item.completedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FinishedItemDropdownMenu(
    expanded: Boolean,
    inVault: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onMovePrivacy: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Play / Open") },
            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
            onClick = { onDismiss(); onOpen() }
        )
        DropdownMenuItem(
            text = { Text("Share") },
            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
            onClick = { onDismiss(); onShare() }
        )
        DropdownMenuItem(
            text = { Text("Rename") },
            leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
            onClick = { onDismiss(); onRename() }
        )
        DropdownMenuItem(
            text = { Text(if (inVault) "Move out of private folder" else "Move to private folder") },
            leadingIcon = {
                Icon(
                    if (inVault) Icons.Rounded.Folder else Icons.Rounded.Lock,
                    contentDescription = null
                )
            },
            onClick = { onDismiss(); onMovePrivacy() }
        )
        DropdownMenuItem(
            text = { Text("File info") },
            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            onClick = { onDismiss(); onInfo() }
        )
        DropdownMenuItem(
            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            onClick = { onDismiss(); onDelete() }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
