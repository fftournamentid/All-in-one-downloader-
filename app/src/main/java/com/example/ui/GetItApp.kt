package com.example.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Downloading
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.model.AppTab
import com.example.data.model.StorageLocation
import com.example.ui.components.FullScreenMediaPlayer
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.FinishedScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HowToDownloadBottomSheet
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GetItTheme
import com.example.ui.theme.LocalGetItColors
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GetItApp(viewModel: GetItViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val isSettingsOpen by viewModel.isSettingsOpen.collectAsStateWithLifecycle()
    val isHistoryScreenOpen by viewModel.isHistoryScreenOpen.collectAsStateWithLifecycle()
    val showHowToGuide by viewModel.showHowToGuide.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val storageInfo by viewModel.storageInfo.collectAsStateWithLifecycle()

    val browserTabs by viewModel.browserTabs.collectAsStateWithLifecycle()
    val activeBrowserTabId by viewModel.activeBrowserTabId.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val browserHistory by viewModel.browserHistory.collectAsStateWithLifecycle()

    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val finishedDownloads by viewModel.finishedDownloads.collectAsStateWithLifecycle()
    val privateDownloads by viewModel.privateDownloads.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val finishedSearchQuery by viewModel.finishedSearchQuery.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val isGridView by viewModel.isGridView.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()

    val pendingSaveRequest by viewModel.pendingSaveRequest.collectAsStateWithLifecycle()
    val completedBannerItem by viewModel.completedBannerItem.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showRateDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    // Haptic feedback when a download completes
    LaunchedEffect(completedBannerItem?.id) {
        if (completedBannerItem != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // Collect Snackbar / Toast messages with optional "View" action
    LaunchedEffect(Unit) {
        viewModel.uiMessages.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = msg.text,
                actionLabel = msg.actionLabel,
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed && msg.navigateToProgress) {
                viewModel.selectTab(AppTab.PROGRESS)
            }
        }
    }

    GetItTheme(themeMode = settings.themeMode) {
        if (!settings.onboardingCompleted) {
            OnboardingScreen(onFinished = { viewModel.completeOnboarding() })
            return@GetItTheme
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                isHistoryScreenOpen -> {
                    HistoryScreen(
                        historyItems = browserHistory,
                        onBack = { viewModel.closeHistoryScreen() },
                        onOpenUrl = viewModel::openUrlFromHistory,
                        onDeleteItem = viewModel::deleteBrowserHistoryItem,
                        onClearRange = viewModel::clearHistoryByRange,
                        onClearAllData = viewModel::clearAllData
                    )
                }

                isSettingsOpen -> {
                    SettingsScreen(
                        settings = settings,
                        storageInfo = storageInfo,
                        historyCount = browserHistory.size,
                        onBack = { viewModel.closeSettings() },
                        onOpenHistory = { viewModel.openHistoryScreen() },
                        onSetStorageLocation = viewModel::setStorageLocation,
                        onSetWifiOnly = viewModel::setWifiOnly,
                        onSetMaxSimultaneous = viewModel::setMaxSimultaneous,
                        onSetSpeedBoost = viewModel::setSpeedBoost,
                        onSetAskSaveLocation = viewModel::setAskSaveLocation,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetLanguage = viewModel::setLanguage,
                        onSetSearchEngine = viewModel::setSearchEngine,
                        onClearBrowserData = viewModel::clearAllData,
                        onSetNotifications = viewModel::setNotificationsEnabled,
                        onSetVaultPin = viewModel::setVaultPin,
                        onSetBiometric = viewModel::setBiometricEnabled,
                        onShowMessage = { viewModel.emitMessage(it) }
                    )
                }

                else -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavRail = maxWidth >= 600.dp

                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useNavRail) {
                                GetItNavigationRail(
                                    activeTab = activeTab,
                                    activeDownloadCount = activeDownloads.size,
                                    onSelectTab = viewModel::selectTab
                                )
                            }

                            Scaffold(
                                topBar = {
                                    Surface(
                                        color = MaterialTheme.colorScheme.background,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .statusBarsPadding()
                                                .height(40.dp)
                                                .padding(start = 14.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (activeTab == AppTab.BROWSER) "GetIt" else activeTab.label,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 17.sp
                                                ),
                                                color = if (activeTab == AppTab.BROWSER) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { viewModel.setShowHowToGuide(true) },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("topbar_help_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                                    contentDescription = "How to download",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.openSettings() },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("topbar_settings_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Settings,
                                                    contentDescription = "Settings",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Box {
                                                IconButton(
                                                    onClick = { showOverflowMenu = true },
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .testTag("topbar_more_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MoreVert,
                                                        contentDescription = "More options",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = showOverflowMenu,
                                                    onDismissRequest = { showOverflowMenu = false }
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text("Clear history") },
                                                        leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
                                                        onClick = {
                                                            showOverflowMenu = false
                                                            viewModel.openSettings()
                                                            viewModel.openHistoryScreen()
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Share app") },
                                                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                                        onClick = {
                                                            showOverflowMenu = false
                                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                                type = "text/plain"
                                                                putExtra(
                                                                    Intent.EXTRA_TEXT,
                                                                    "Check out GetIt — a fast, simple mobile browser and file manager with offline media player!"
                                                                )
                                                            }
                                                            context.startActivity(Intent.createChooser(sendIntent, "Share GetIt"))
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Rate app") },
                                                        leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null) },
                                                        onClick = {
                                                            showOverflowMenu = false
                                                            showRateDialog = true
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("About") },
                                                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                                        onClick = {
                                                            showOverflowMenu = false
                                                            showAboutDialog = true
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                bottomBar = {
                                    Column {
                                        // Persistent Mini Audio Player when background audio is active
                                        AnimatedVisibility(
                                            visible = playbackState.currentItem != null && !playbackState.isFullScreenOpen,
                                            enter = slideInVertically { it } + fadeIn(),
                                            exit = slideOutVertically { it } + fadeOut()
                                        ) {
                                            MiniAudioPlayerBar(
                                                state = playbackState,
                                                controller = viewModel.playbackController
                                            )
                                        }

                                        if (!useNavRail) {
                                            GetItBottomNavigationBar(
                                                activeTab = activeTab,
                                                activeDownloadCount = activeDownloads.size,
                                                onSelectTab = viewModel::selectTab
                                            )
                                        }
                                    }
                                },
                                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                                containerColor = MaterialTheme.colorScheme.background
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    when (activeTab) {
                                        AppTab.BROWSER -> BrowserScreen(
                                            tabs = browserTabs,
                                            activeTabId = activeBrowserTabId,
                                            shortcuts = shortcuts,
                                            storageInfo = storageInfo,
                                            onOpenUrl = viewModel::openUrlInActiveTab,
                                            onReturnHome = viewModel::returnActiveTabToHome,
                                            onCreateTab = viewModel::createNewBrowserTab,
                                            onSwitchTab = viewModel::switchBrowserTab,
                                            onCloseTab = viewModel::closeBrowserTab,
                                            onUpdateTabMeta = viewModel::updateBrowserTabPageState,
                                            onRecordHistory = viewModel::recordBrowserHistory,
                                            onMediaDetected = viewModel::onMediaDetectedInTab,
                                            onClearDetectedMedia = viewModel::clearDetectedMediaInTab,
                                            onDownloadDetectedFile = viewModel::requestStartDownload,
                                            onAddShortcut = viewModel::addShortcut,
                                            onRemoveShortcut = viewModel::removeShortcut,
                                            onOpenHowToGuide = { viewModel.setShowHowToGuide(true) },
                                            onBlockedSiteToast = { viewModel.emitMessage(it) }
                                        )

                                        AppTab.PROGRESS -> ProgressScreen(
                                            activeDownloads = activeDownloads,
                                            wifiOnlyEnabled = settings.wifiOnly,
                                            networkStatus = networkStatus,
                                            onPause = viewModel::pauseDownload,
                                            onResume = viewModel::resumeDownload,
                                            onCancel = viewModel::cancelDownload,
                                            onOpenSettings = { viewModel.openSettings() },
                                            onGoToBrowserTab = { viewModel.selectTab(AppTab.BROWSER) }
                                        )

                                        AppTab.FINISHED -> FinishedScreen(
                                            publicDownloads = finishedDownloads,
                                            privateDownloads = privateDownloads,
                                            selectedCategory = selectedCategory,
                                            searchQuery = finishedSearchQuery,
                                            sortOption = sortOption,
                                            isGridView = isGridView,
                                            isVaultUnlocked = isVaultUnlocked,
                                            hasVaultPin = settings.hasVaultPin,
                                            biometricEnabled = settings.biometricEnabled,
                                            onCategorySelect = viewModel::setCategoryFilter,
                                            onSearchQueryChange = viewModel::setFinishedSearchQuery,
                                            onSortOptionSelect = viewModel::setSortOption,
                                            onToggleGridView = viewModel::toggleGridView,
                                            onUnlockVault = viewModel::unlockVault,
                                            onLockVault = viewModel::lockVault,
                                            onVerifyPin = viewModel::verifyVaultPin,
                                            onSetPin = viewModel::setVaultPin,
                                            onPlayMedia = { viewModel.playbackController.openAndPlay(it) },
                                            onRename = viewModel::renameFinishedDownload,
                                            onTogglePrivate = viewModel::moveDownloadPrivacy,
                                            onDelete = viewModel::deleteFinishedDownload,
                                            onShowMessage = { viewModel.emitMessage(it) }
                                        )
                                    }

                                    // Celebratory Success Toast Overlay when a download completes
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = completedBannerItem != null,
                                        enter = slideInVertically { -it } + fadeIn(),
                                        exit = slideOutVertically { -it } + fadeOut(),
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        completedBannerItem?.let { doneItem ->
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = SuccessGreen,
                                                shadowElevation = 6.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        viewModel.dismissCompletedBanner()
                                                        viewModel.selectTab(AppTab.FINISHED)
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Download complete",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "Download complete!",
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = Color.White
                                                        )
                                                        Text(
                                                            text = doneItem.fileName,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = Color.White.copy(alpha = 0.9f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = "Open",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full-Screen Built-in Media Player Overlay
            AnimatedVisibility(
                visible = playbackState.isFullScreenOpen && playbackState.currentItem != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                FullScreenMediaPlayer(
                    state = playbackState,
                    controller = viewModel.playbackController
                )
            }
        }

        // How to download 3-step visual guide sheet
        if (showHowToGuide) {
            HowToDownloadBottomSheet(onDismiss = { viewModel.setShowHowToGuide(false) })
        }

        // "Ask where to save each time" bottom sheet
        pendingSaveRequest?.let { req ->
            ModalBottomSheet(
                onDismissRequest = { viewModel.dismissPendingSave() },
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Text("Save download to", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = req.fileName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    StorageLocation.entries.forEach { loc ->
                        val available = loc == StorageLocation.INTERNAL || storageInfo.hasSdCard
                        Surface(
                            onClick = { if (available) viewModel.confirmPendingSave(loc) },
                            enabled = available,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LocalGetItColors.current.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = if (available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(loc.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (available) loc.description else "No SD card detected",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // Rate App Dialog
        if (showRateDialog) {
            var stars by remember { mutableIntStateOf(5) }
            AlertDialog(
                onDismissRequest = { showRateDialog = false },
                title = { Text("Enjoying GetIt?", style = MaterialTheme.typography.titleLarge) },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Tap a star to let us know how we're doing!",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (i in 1..5) {
                                IconButton(onClick = { stars = i }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "$i stars",
                                        tint = if (i <= stars) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        showRateDialog = false
                        viewModel.emitMessage("Thanks for rating GetIt $stars/5!")
                    }) { Text("Submit") }
                },
                dismissButton = {
                    TextButton(onClick = { showRateDialog = false }) { Text("Later") }
                }
            )
        }

        // About Dialog
        if (showAboutDialog) {
            AlertDialog(
                onDismissRequest = { showAboutDialog = false },
                title = { Text("About GetIt", style = MaterialTheme.typography.titleLarge) },
                text = {
                    Text(
                        "GetIt v${BuildConfig.VERSION_NAME}\n\nA clean, fast mobile browser and file manager with offline media player and PIN-protected private vault.\n\nDisclaimer: Download only content you own or have permission to save."
                    )
                },
                confirmButton = {
                    Button(onClick = { showAboutDialog = false }) { Text("Close") }
                }
            )
        }
    }
}

@Composable
private fun GetItBottomNavigationBar(
    activeTab: AppTab,
    activeDownloadCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            HorizontalDivider(color = LocalGetItColors.current.cardBorder, thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val (selectedIcon, unselectedIcon) = tabIcons(tab)
                    val contentColor = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onSelectTab(tab) }
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (tab == AppTab.PROGRESS && activeDownloadCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = Color.White
                                        ) {
                                            Text("$activeDownloadCount", fontSize = 9.sp)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = contentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = if (selected) selectedIcon else unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GetItNavigationRail(
    activeTab: AppTab,
    activeDownloadCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxHeight()
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val (selectedIcon, unselectedIcon) = tabIcons(tab)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (tab == AppTab.PROGRESS && activeDownloadCount > 0) {
                        BadgedBox(badge = { Badge { Text("$activeDownloadCount") } }) {
                            Icon(
                                imageVector = if (selected) selectedIcon else unselectedIcon,
                                contentDescription = tab.label
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) selectedIcon else unselectedIcon,
                            contentDescription = tab.label
                        )
                    }
                },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}

private fun tabIcons(tab: AppTab): Pair<ImageVector, ImageVector> = when (tab) {
    AppTab.BROWSER -> Icons.Rounded.Public to Icons.Outlined.Public
    AppTab.PROGRESS -> Icons.Rounded.Downloading to Icons.Outlined.Downloading
    AppTab.FINISHED -> Icons.Rounded.CheckCircle to Icons.Outlined.CheckCircle
}
