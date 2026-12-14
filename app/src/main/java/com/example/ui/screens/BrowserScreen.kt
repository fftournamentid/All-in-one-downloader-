package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.DownloadListener
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.local.GetItRepository
import com.example.data.model.BrowserTabState
import com.example.data.model.DetectedMediaFile
import com.example.data.model.ShortcutEntity
import com.example.data.model.StorageInfo
import com.example.ui.components.CategoryPillTag
import com.example.ui.components.GetItCard
import com.example.ui.components.MediaTypeBadgeIcon
import com.example.ui.components.StorageIndicatorStrip
import com.example.ui.theme.BrandRed
import com.example.ui.theme.LocalGetItColors
import com.example.util.FormatUtils
import com.example.util.UrlPolicyValidator
import java.net.URI

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BrowserScreen(
    tabs: List<BrowserTabState>,
    activeTabId: String,
    shortcuts: List<ShortcutEntity>,
    storageInfo: StorageInfo,
    onOpenUrl: (String) -> Unit,
    onReturnHome: () -> Unit,
    onCreateTab: () -> Unit,
    onSwitchTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onUpdateTabMeta: (tabId: String, url: String?, title: String?, isLoading: Boolean?, progress: Int?, canGoBack: Boolean?, canGoForward: Boolean?) -> Unit,
    onRecordHistory: (String, String) -> Unit,
    onMediaDetected: (String, DetectedMediaFile) -> Unit,
    onClearDetectedMedia: (String) -> Unit,
    onDownloadDetectedFile: (DetectedMediaFile) -> Unit,
    onAddShortcut: (String, String, Long) -> Unit,
    onRemoveShortcut: (Long) -> Unit,
    onOpenHowToGuide: () -> Unit,
    onBlockedSiteToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var urlInput by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }
    var showAddShortcutDialog by remember { mutableStateOf(false) }
    var shortcutToRemove by remember { mutableStateOf<ShortcutEntity?>(null) }
    var showTabSwitcher by remember { mutableStateOf(false) }
    var showDetectedSheet by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    // Keep one WebView instance per open browser tab so switching tabs preserves pages smoothly
    val webViews = remember { mutableStateMapOf<String, WebView>() }
    val tabHasYouTubeResults = remember { mutableStateMapOf<String, Boolean>() }

    DisposableEffect(Unit) {
        onDispose {
            val allViews = webViews.values.toList()
            webViews.clear()
            allViews.forEach { wv -> destroyWebViewSafely(wv) }
        }
    }

    // Clean up closed tabs' WebViews
    LaunchedEffect(tabs.map { it.id }) {
        val aliveIds = tabs.map { it.id }.toSet()
        val deadIds = webViews.keys.filter { it !in aliveIds }
        deadIds.forEach { id ->
            webViews.remove(id)?.let { wv -> destroyWebViewSafely(wv) }
            tabHasYouTubeResults.remove(id)
        }
    }

    BackHandler(enabled = activeTab.isInBrowser) {
        val currentWebView = webViews[activeTab.id]
        if (currentWebView != null && currentWebView.canGoBack()) {
            currentWebView.goBack()
        } else {
            onReturnHome()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (!activeTab.isInBrowser) {
            // Browser Home: Search bar + Storage strip + Shortcuts Grid + How to Download card
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Search or type URL bar with Go button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = {
                            Text(
                                text = "Search or type URL…",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (urlInput.isNotEmpty()) {
                                IconButton(onClick = { urlInput = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear URL")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = LocalGetItColors.current.cardBorder
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                focusManager.clearFocus()
                                onOpenUrl(urlInput)
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("browser_url_input")
                    )

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onOpenUrl(urlInput)
                        },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("browser_go_button")
                    ) {
                        Text(text = "Go", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Storage indicator + Tab count shortcut
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StorageIndicatorStrip(
                        storageInfo = storageInfo,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { showTabSwitcher = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LocalGetItColors.current.cardBorder),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("browser_tabs_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tab,
                                contentDescription = "Open tabs",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "${tabs.size}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Access",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Long-press to remove",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Shortcuts grid (4 columns) + Add Shortcut tile + How to Download card
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 100.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(shortcuts, key = { it.id }) { shortcut ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = { onOpenUrl(shortcut.url) },
                                    onLongClick = { shortcutToRemove = shortcut }
                                )
                                .padding(vertical = 6.dp, horizontal = 2.dp)
                                .testTag("shortcut_${shortcut.title.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color(shortcut.colorHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                val logoRes = shortcutLogoDrawable(shortcut)
                                if (logoRes != null) {
                                    Image(
                                        painter = painterResource(id = logoRes),
                                        contentDescription = shortcut.title,
                                        modifier = Modifier.size(26.dp)
                                    )
                                } else {
                                    Text(
                                        text = shortcut.badgeText,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = shortcut.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Add Shortcut button
                    item(key = "add_shortcut") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showAddShortcutDialog = true }
                                .padding(vertical = 6.dp, horizontal = 2.dp)
                                .testTag("add_shortcut_button")
                        ) {
                            Surface(
                                modifier = Modifier.size(54.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add shortcut",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }

                    // Full-width "How to download" card below shortcuts
                    item(
                        key = "how_to_download_card",
                        span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }
                    ) {
                        Spacer(modifier = Modifier.height(4.dp))
                        GetItCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clickable { onOpenHowToGuide() }
                                .testTag("browser_how_to_download_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                        contentDescription = "How to download",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "How to download",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "See our quick 3-step visual guide",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // In-App Browser View
            Column(modifier = Modifier.fillMaxSize()) {
                // Browser navigation & address toolbar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    val wv = webViews[activeTab.id]
                                    if (wv?.canGoBack() == true) wv.goBack() else onReturnHome()
                                },
                                modifier = Modifier.testTag("browser_back_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                            IconButton(
                                onClick = { webViews[activeTab.id]?.goForward() },
                                enabled = activeTab.canGoForward,
                                modifier = Modifier.testTag("browser_forward_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Forward"
                                )
                            }
                            IconButton(
                                onClick = {
                                    val wv = webViews[activeTab.id]
                                    if (activeTab.isLoading) wv?.stopLoading() else wv?.reload()
                                },
                                modifier = Modifier.testTag("browser_refresh_button")
                            ) {
                                Icon(
                                    if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                    contentDescription = if (activeTab.isLoading) "Stop" else "Refresh"
                                )
                            }

                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        focusManager.clearFocus()
                                        onOpenUrl(urlInput)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            )

                            IconButton(
                                onClick = { onReturnHome() },
                                modifier = Modifier.testTag("browser_home_button")
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = "Browser home")
                            }

                            Surface(
                                onClick = { showTabSwitcher = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(30.dp)
                                    .testTag("browser_tab_count_badge")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${tabs.size}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (activeTab.isLoading && activeTab.loadProgress in 1..99) {
                            LinearProgressIndicator(
                                progress = { activeTab.loadProgress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = Color.Transparent
                            )
                        }
                    }
                }

                // Real Android WebView with direct media sniffer
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    BrowserWebViewContainer(
                        tab = activeTab,
                        webViews = webViews,
                        onUpdateMeta = onUpdateTabMeta,
                        onRecordHistory = onRecordHistory,
                        onMediaDetected = onMediaDetected,
                        onClearDetected = onClearDetectedMedia,
                        onYouTubeContentDetected = { tabId, hasYouTube ->
                            tabHasYouTubeResults[tabId] = hasYouTube
                        },
                        onBlockedSite = { msg ->
                            onBlockedSiteToast(msg)
                            onReturnHome()
                        }
                    )

                    // Completely hide floating download button on YouTube URLs or YouTube search results
                    val isYouTubeContext = UrlPolicyValidator.isYouTubeUrlOrSearch(activeTab.url, activeTab.title) ||
                        (tabHasYouTubeResults[activeTab.id] == true)
                    val safeDetectedFiles = remember(activeTab.detectedFiles, isYouTubeContext) {
                        if (isYouTubeContext) emptyList()
                        else activeTab.detectedFiles.filterNot { UrlPolicyValidator.isYouTubeUrlOrSearch(it.url) }
                    }
                    LaunchedEffect(isYouTubeContext) {
                        if (isYouTubeContext) {
                            showDetectedSheet = false
                        }
                    }

                    if (!isYouTubeContext) {
                        val detectedCount = safeDetectedFiles.size
                        val fabColor by animateColorAsState(
                            targetValue = if (detectedCount > 0) BrandRed else MaterialTheme.colorScheme.surfaceVariant,
                            label = "fab_color"
                        )
                        val fabContentColor by animateColorAsState(
                            targetValue = if (detectedCount > 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "fab_icon_color"
                        )

                        FloatingActionButton(
                            onClick = { showDetectedSheet = true },
                            containerColor = fabColor,
                            contentColor = fabContentColor,
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(20.dp)
                                .testTag("browser_download_fab")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (detectedCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.onBackground,
                                            contentColor = MaterialTheme.colorScheme.background
                                        ) {
                                            Text(text = "$detectedCount")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Detected downloadable files"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Detected Media Bottom Sheet (never shown on YouTube pages or YouTube search results)
    val isYouTubeSheetBlocked = UrlPolicyValidator.isYouTubeUrlOrSearch(activeTab.url, activeTab.title) ||
        (tabHasYouTubeResults[activeTab.id] == true)
    val sheetDetectedFiles = remember(activeTab.detectedFiles, isYouTubeSheetBlocked) {
        if (isYouTubeSheetBlocked) emptyList()
        else activeTab.detectedFiles.filterNot { UrlPolicyValidator.isYouTubeUrlOrSearch(it.url) }
    }
    if (showDetectedSheet && !isYouTubeSheetBlocked) {
        ModalBottomSheet(
            onDismissRequest = { showDetectedSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Downloadable Files",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (sheetDetectedFiles.isEmpty()) "No direct files detected on this page yet"
                            else "${sheetDetectedFiles.size} direct file(s) found",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showDetectedSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (sheetDetectedFiles.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Play a video, tap an audio clip, or visit a page with direct links (mp4, mp3, pdf, jpg, png, zip) to detect downloadable files here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        items(sheetDetectedFiles, key = { it.url }) { file ->
                            GetItCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MediaTypeBadgeIcon(category = file.category, fileName = file.fileName, size = 44.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = file.fileName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CategoryPillTag(label = file.category.label)
                                            if (file.sizeBytes > 0L) {
                                                Text(
                                                    text = FormatUtils.formatBytes(file.sizeBytes),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            onDownloadDetectedFile(file)
                                            showDetectedSheet = false
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text("Download", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Tab Switcher Bottom Sheet
    if (showTabSwitcher) {
        ModalBottomSheet(
            onDismissRequest = { showTabSwitcher = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Open Tabs (${tabs.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Button(
                        onClick = {
                            onCreateTab()
                            showTabSwitcher = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("new_tab_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Tab")
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        val isCurrent = tab.id == activeTabId
                        Surface(
                            onClick = {
                                onSwitchTab(tab.id)
                                showTabSwitcher = false
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else LocalGetItColors.current.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tab.title.ifBlank { "New Tab" },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tab.url.ifBlank { "Quick access home" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onCloseTab(tab.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close tab")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Shortcut Dialog
    if (showAddShortcutDialog) {
        AddShortcutDialog(
            onDismiss = { showAddShortcutDialog = false },
            onAdd = { title, url, colorHex ->
                onAddShortcut(title, url, colorHex)
                showAddShortcutDialog = false
            }
        )
    }

    // Remove Shortcut Confirmation Dialog
    shortcutToRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { shortcutToRemove = null },
            title = { Text("Remove shortcut?") },
            text = { Text("Remove \"${target.title}\" from your Quick Access grid?") },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveShortcut(target.id)
                        shortcutToRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { shortcutToRemove = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun destroyWebViewSafely(wv: WebView) {
    runCatching {
        (wv.parent as? ViewGroup)?.removeView(wv)
        wv.stopLoading()
        wv.setDownloadListener(null)
        wv.webChromeClient = null
        wv.webViewClient = WebViewClient()
        wv.removeJavascriptInterface("GetItMediaBridge")
        wv.onPause()
        wv.clearHistory()
        wv.removeAllViews()
        wv.destroy()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun BrowserWebViewContainer(
    tab: BrowserTabState,
    webViews: MutableMap<String, WebView>,
    onUpdateMeta: (tabId: String, url: String?, title: String?, isLoading: Boolean?, progress: Int?, canGoBack: Boolean?, canGoForward: Boolean?) -> Unit,
    onRecordHistory: (String, String) -> Unit,
    onMediaDetected: (String, DetectedMediaFile) -> Unit,
    onClearDetected: (String) -> Unit,
    onYouTubeContentDetected: (String, Boolean) -> Unit,
    onBlockedSite: (String) -> Unit
) {
    val context = LocalContext.current
    var recoveryAttempt by remember(tab.id) { mutableIntStateOf(0) }
    var rendererCrashCount by remember(tab.id) { mutableIntStateOf(0) }
    var useSoftwareLayer by remember(tab.id) { mutableStateOf(false) }

    // If renderer crashed repeatedly on a heavy page, show a friendly recovery screen instead of looping
    if (rendererCrashCount >= 2) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Page ran out of memory",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "The web renderer restarted to keep GetIt running smoothly.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    rendererCrashCount = 0
                    useSoftwareLayer = true
                    recoveryAttempt++
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reload page")
            }
        }
        return
    }

    val webView = remember(tab.id, recoveryAttempt) {
        webViews.getOrPut(tab.id) {
            WebView(context).apply {
                if (useSoftwareLayer) {
                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                }

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    useWideViewPort = true
                    loadWithOverviewMode = true
                }

                val jsBridge = object {
                    @JavascriptInterface
                    fun onLinkDiscovered(foundUrl: String) {
                        val trimmed = foundUrl.trim()
                        if (UrlPolicyValidator.isValidHttpUrl(trimmed) &&
                            UrlPolicyValidator.isDirectFileUrl(trimmed) &&
                            !UrlPolicyValidator.isYouTubeUrlOrSearch(trimmed) &&
                            !UrlPolicyValidator.isBlockedExecutable(trimmed)
                        ) {
                            val name = GetItRepository.sanitizeFileName(trimmed)
                            val mime = UrlPolicyValidator.inferMimeType(name)
                            val cat = UrlPolicyValidator.inferCategory(mime, name)
                            post {
                                if (!UrlPolicyValidator.isYouTubeUrlOrSearch(url.orEmpty(), title.orEmpty())) {
                                    onMediaDetected(
                                        tab.id,
                                        DetectedMediaFile(
                                            url = trimmed,
                                            fileName = name,
                                            mimeType = mime,
                                            category = cat
                                        )
                                    )
                                }
                            }
                        }
                    }
                    @JavascriptInterface
                    fun onYouTubeResultsDetected() {
                        post {
                            onYouTubeContentDetected(tab.id, true)
                            onClearDetected(tab.id)
                        }
                    }
                }
                addJavascriptInterface(jsBridge, "GetItMediaBridge")

                setDownloadListener(DownloadListener { dlUrl, _, contentDisposition, mimeType, contentLength ->
                    if (UrlPolicyValidator.isYouTubeUrlOrSearch(dlUrl) ||
                        UrlPolicyValidator.isYouTubeUrlOrSearch(url.orEmpty(), title.orEmpty())
                    ) {
                        return@DownloadListener
                    }
                    if (UrlPolicyValidator.isBlockedExecutable(dlUrl, mimeType ?: "")) return@DownloadListener
                    val guessedName = android.webkit.URLUtil.guessFileName(dlUrl, contentDisposition, mimeType)
                    val safeName = GetItRepository.sanitizeFileName(guessedName)
                    val finalMime = UrlPolicyValidator.inferMimeType(safeName, mimeType)
                    val cat = UrlPolicyValidator.inferCategory(finalMime, safeName)
                    post {
                        onMediaDetected(
                            tab.id,
                            DetectedMediaFile(
                                url = dlUrl,
                                fileName = safeName,
                                mimeType = finalMime,
                                category = cat,
                                sizeBytes = contentLength
                            )
                        )
                    }
                })

                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        onUpdateMeta(
                            tab.id,
                            view?.url,
                            view?.title,
                            newProgress < 100,
                            newProgress,
                            view?.canGoBack(),
                            view?.canGoForward()
                        )
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        onUpdateMeta(tab.id, view?.url, title, null, null, view?.canGoBack(), view?.canGoForward())
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?
                    ): Boolean {
                        // Handle Chromium renderer crashes cleanly so Android never terminates the app
                        val crashedView = webViews.remove(tab.id) ?: view
                        if (crashedView != null) {
                            destroyWebViewSafely(crashedView)
                        }
                        useSoftwareLayer = true
                        rendererCrashCount++
                        recoveryAttempt++
                        onUpdateMeta(tab.id, tab.url, tab.title, false, 0, false, false)
                        return true
                    }

                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val nextUrl = request?.url?.toString() ?: return false
                        if (UrlPolicyValidator.isBlockedSite(nextUrl)) {
                            onBlockedSite("This site is not supported.")
                            return true
                        }
                        return false
                    }

                    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                        val reqUrl = request?.url?.toString()
                        if (reqUrl != null && UrlPolicyValidator.isDirectFileUrl(reqUrl) &&
                            !UrlPolicyValidator.isYouTubeUrlOrSearch(reqUrl) &&
                            !UrlPolicyValidator.isBlockedExecutable(reqUrl)
                        ) {
                            val name = GetItRepository.sanitizeFileName(reqUrl)
                            val mime = UrlPolicyValidator.inferMimeType(name)
                            val cat = UrlPolicyValidator.inferCategory(mime, name)
                            if (cat == com.example.data.model.MediaCategory.VIDEOS ||
                                cat == com.example.data.model.MediaCategory.MUSIC ||
                                name.endsWith(".pdf", true) ||
                                name.endsWith(".zip", true)
                            ) {
                                view?.post {
                                    if (!UrlPolicyValidator.isYouTubeUrlOrSearch(view.url.orEmpty(), view.title.orEmpty())) {
                                        onMediaDetected(
                                            tab.id,
                                            DetectedMediaFile(
                                                url = reqUrl,
                                                fileName = name,
                                                mimeType = mime,
                                                category = cat
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        if (url != null && UrlPolicyValidator.isBlockedSite(url)) {
                            view?.stopLoading()
                            onYouTubeContentDetected(tab.id, true)
                            onClearDetected(tab.id)
                            onBlockedSite("This site is not supported.")
                            return
                        }
                        onYouTubeContentDetected(tab.id, UrlPolicyValidator.isYouTubeUrlOrSearch(url.orEmpty()))
                        onClearDetected(tab.id)
                        onUpdateMeta(tab.id, url, view?.title, true, 15, view?.canGoBack(), view?.canGoForward())
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        rendererCrashCount = 0
                        onUpdateMeta(tab.id, url, view?.title, false, 100, view?.canGoBack(), view?.canGoForward())
                        if (url != null && url.startsWith("http")) {
                            onRecordHistory(view?.title ?: url, url)
                            if (!UrlPolicyValidator.isYouTubeUrlOrSearch(url, view?.title.orEmpty())) {
                                view?.evaluateJavascript(
                                    """
                                    (function(){
                                      try {
                                        var host = (location.hostname || '').toLowerCase();
                                        var path = (location.pathname || '').toLowerCase();
                                        var isSearchPage = /(google\.|bing\.com|duckduckgo\.com|yahoo\.com|search\.brave\.com|yandex\.)/i.test(host) && (path.indexOf('search') !== -1 || location.search.indexOf('q=') !== -1 || location.search.indexOf('p=') !== -1);
                                        var hasYtIframe = !!document.querySelector('iframe[src*="youtube.com"], iframe[src*="youtube-nocookie.com"], iframe[src*="youtu.be"]');
                                        var hasYtSearchResult = isSearchPage && !!document.querySelector('a[href*="youtube.com"], a[href*="youtu.be"], img[src*="ytimg.com"]');
                                        if (hasYtIframe || hasYtSearchResult) {
                                          window.GetItMediaBridge.onYouTubeResultsDetected();
                                          return;
                                        }
                                        var els = document.querySelectorAll('video[src], audio[src], source[src], a[href]');
                                        var seen = {};
                                        for (var i = 0; i < els.length && Object.keys(seen).length < 15; i++) {
                                          var u = els[i].src || els[i].href;
                                          if (u && !seen[u] && !/(youtube\.com|youtu\.be|googlevideo|ytimg)/i.test(u) && /\.(mp4|webm|mp3|m4a|wav|pdf|zip|jpg|jpeg|png|webp)(\?|#|$)/i.test(u)) {
                                            seen[u] = true;
                                            window.GetItMediaBridge.onLinkDiscovered(u);
                                          }
                                        }
                                      } catch(e) {}
                                    })();
                                    """.trimIndent(),
                                    null
                                )
                            } else {
                                onYouTubeContentDetected(tab.id, true)
                                onClearDetected(tab.id)
                            }
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(tab.id, tab.url, recoveryAttempt) {
        if (tab.url.isNotBlank() && webView.url != tab.url) {
            webView.loadUrl(tab.url)
        }
    }

    DisposableEffect(tab.id, recoveryAttempt) {
        webView.onResume()
        onDispose {
            webView.onPause()
            (webView.parent as? ViewGroup)?.removeView(webView)
        }
    }

    key(tab.id, recoveryAttempt) {
        AndroidView(
            factory = {
                (webView.parent as? ViewGroup)?.removeView(webView)
                webView
            },
            update = { },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun AddShortcutDialog(
    onDismiss: () -> Unit,
    onAdd: (title: String, url: String, colorHex: Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    val palette = listOf(0xFFE23744L, 0xFF2563EBL, 0xFF24963FL, 0xFF9333EAL, 0xFFE88B00L, 0xFF0D9488L)
    var selectedColor by remember { mutableStateOf(palette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Quick Shortcut", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Site name") },
                    placeholder = { Text("e.g. Archive") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Website URL") },
                    placeholder = { Text("https://archive.org") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Badge colour", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        val isSelected = selectedColor == hex
                        Surface(
                            onClick = { selectedColor = hex },
                            shape = CircleShape,
                            color = Color(hex),
                            border = if (isSelected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
                            modifier = Modifier.size(34.dp)
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, url, selectedColor) },
                enabled = title.isNotBlank() && url.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun shortcutLogoDrawable(shortcut: ShortcutEntity): Int? {
    val host = runCatching { URI(shortcut.url).host?.lowercase() }.getOrNull().orEmpty()
    val title = shortcut.title.trim().lowercase()
    return when {
        host.contains("facebook.com") || title == "facebook" -> R.drawable.ic_logo_facebook
        host.contains("instagram.com") || title == "instagram" -> R.drawable.ic_logo_instagram
        host.contains("vimeo.com") || title == "vimeo" -> R.drawable.ic_logo_vimeo
        host.contains("dailymotion.com") || title == "dailymotion" -> R.drawable.ic_logo_dailymotion
        host.contains("tiktok.com") || title == "tiktok" -> R.drawable.ic_logo_tiktok
        host == "x.com" || host.endsWith(".x.com") || host.contains("twitter.com") || title == "twitter" || title == "x" -> R.drawable.ic_logo_x
        host.contains("whatsapp.com") || title == "whatsapp" -> R.drawable.ic_logo_whatsapp
        else -> null
    }
}

