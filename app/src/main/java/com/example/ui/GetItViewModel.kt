package com.example.ui

import android.app.Application
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.GetItDatabase
import com.example.data.local.GetItRepository
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppTab
import com.example.data.model.BrowserHistoryEntity
import com.example.data.model.BrowserTabState
import com.example.data.model.DetectedMediaFile
import com.example.data.model.DownloadItemEntity
import com.example.data.model.HistoryClearRange
import com.example.data.model.MediaCategory
import com.example.data.model.SearchEngine
import com.example.data.model.ShortcutEntity
import com.example.data.model.SortOption
import com.example.data.model.StorageInfo
import com.example.data.model.StorageLocation
import com.example.data.model.ThemeMode
import com.example.data.model.UserSettings
import com.example.engine.DownloadEngine
import com.example.engine.DownloadNotificationHelper
import com.example.engine.MediaPlaybackController
import com.example.engine.NetworkMonitor
import com.example.engine.NetworkStatus
import com.example.engine.PlaybackState
import com.example.util.UrlPolicyValidator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.UUID

data class UiMessage(
    val text: String,
    val actionLabel: String? = null,
    val navigateToProgress: Boolean = false
)

data class PendingDownloadRequest(
    val url: String,
    val fileName: String,
    val mimeType: String,
    val category: MediaCategory,
    val sizeBytes: Long
)

class GetItViewModel(application: Application) : AndroidViewModel(application) {

    private val database = GetItDatabase.getInstance(application)
    val settingsStore = SettingsDataStore(application)
    val repository = GetItRepository(application, database, settingsStore)
    val networkMonitor = NetworkMonitor(application)
    private val notificationHelper = DownloadNotificationHelper(application)
    val downloadEngine = DownloadEngine(repository, networkMonitor, notificationHelper)
    val playbackController = MediaPlaybackController()

    val settings: StateFlow<UserSettings> = repository.settings.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        UserSettings()
    )

    val networkStatus: StateFlow<NetworkStatus> = networkMonitor.status

    val activeDownloads: StateFlow<List<DownloadItemEntity>> = repository.activeDownloads.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val finishedDownloads: StateFlow<List<DownloadItemEntity>> = repository.finishedDownloads.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val privateDownloads: StateFlow<List<DownloadItemEntity>> = repository.privateDownloads.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val shortcuts: StateFlow<List<ShortcutEntity>> = repository.shortcuts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val browserHistory: StateFlow<List<BrowserHistoryEntity>> = repository.browserHistory.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val playbackState: StateFlow<PlaybackState> = playbackController.state

    private val _activeTab = MutableStateFlow(AppTab.BROWSER)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen: StateFlow<Boolean> = _isSettingsOpen.asStateFlow()

    private val _isHistoryScreenOpen = MutableStateFlow(false)
    val isHistoryScreenOpen: StateFlow<Boolean> = _isHistoryScreenOpen.asStateFlow()

    private val _showHowToGuide = MutableStateFlow(false)
    val showHowToGuide: StateFlow<Boolean> = _showHowToGuide.asStateFlow()

    private val _storageInfo = MutableStateFlow(StorageInfo())
    val storageInfo: StateFlow<StorageInfo> = _storageInfo.asStateFlow()

    // Multi-tab Browser State
    private val initialTabId = UUID.randomUUID().toString()
    private val _browserTabs = MutableStateFlow(listOf(BrowserTabState(id = initialTabId)))
    val browserTabs: StateFlow<List<BrowserTabState>> = _browserTabs.asStateFlow()

    private val _activeBrowserTabId = MutableStateFlow(initialTabId)
    val activeBrowserTabId: StateFlow<String> = _activeBrowserTabId.asStateFlow()

    // Finished Tab Filters & Vault
    private val _selectedCategory = MutableStateFlow(MediaCategory.ALL)
    val selectedCategory: StateFlow<MediaCategory> = _selectedCategory.asStateFlow()

    private val _finishedSearchQuery = MutableStateFlow("")
    val finishedSearchQuery: StateFlow<String> = _finishedSearchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _isGridView = MutableStateFlow(false)
    val isGridView: StateFlow<Boolean> = _isGridView.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    // Ask where to save prompt
    private val _pendingSaveRequest = MutableStateFlow<PendingDownloadRequest?>(null)
    val pendingSaveRequest: StateFlow<PendingDownloadRequest?> = _pendingSaveRequest.asStateFlow()

    // Celebration banner on download completion
    private val _completedBannerItem = MutableStateFlow<DownloadItemEntity?>(null)
    val completedBannerItem: StateFlow<DownloadItemEntity?> = _completedBannerItem.asStateFlow()

    // Snackbar messages
    private val _uiMessages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val uiMessages: SharedFlow<UiMessage> = _uiMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultShortcuts()
            refreshStorageInfo()
        }
        viewModelScope.launch {
            settings.collect { latest ->
                downloadEngine.updateSettings(latest)
                refreshStorageInfo(latest.storageLocation)
            }
        }
        viewModelScope.launch {
            networkStatus.collect { status ->
                downloadEngine.onNetworkChanged(status)
            }
        }
        viewModelScope.launch {
            downloadEngine.completedEvents.collect { completed ->
                refreshStorageInfo()
                _completedBannerItem.value = completed
                delay(3800L)
                if (_completedBannerItem.value?.id == completed.id) {
                    _completedBannerItem.value = null
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
        if (tab != AppTab.FINISHED) {
            _isVaultUnlocked.value = false
        }
    }

    fun openSettings() {
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isHistoryScreenOpen.value = false
        _isSettingsOpen.value = false
    }

    fun openHistoryScreen() {
        _isHistoryScreenOpen.value = true
    }

    fun closeHistoryScreen() {
        _isHistoryScreenOpen.value = false
    }

    fun setShowHowToGuide(show: Boolean) {
        _showHowToGuide.value = show
    }

    fun refreshStorageInfo(location: StorageLocation = settings.value.storageLocation) {
        viewModelScope.launch {
            _storageInfo.value = repository.readStorageInfo(location)
        }
    }

    fun emitMessage(text: String, actionLabel: String? = null, navigateToProgress: Boolean = false) {
        _uiMessages.tryEmit(UiMessage(text, actionLabel, navigateToProgress))
    }

    fun dismissCompletedBanner() {
        _completedBannerItem.value = null
    }

    // ---- Onboarding ----
    fun completeOnboarding() {
        viewModelScope.launch {
            settingsStore.setOnboardingCompleted(true)
        }
    }

    // ---- Browser Multi-Tab ----
    fun resolveSearchOrUrl(rawQuery: String): String {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return ""
        val looksLikeUrl = trimmed.startsWith("http://", true) ||
            trimmed.startsWith("https://", true) ||
            (!trimmed.contains(" ") && trimmed.contains("."))
        return if (looksLikeUrl) {
            if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) trimmed
            else "https://$trimmed"
        } else {
            val encoded = runCatching { URLEncoder.encode(trimmed, "UTF-8") }.getOrDefault(trimmed)
            String.format(settings.value.searchEngine.searchUrlTemplate, encoded)
        }
    }

    fun openUrlInActiveTab(rawInput: String) {
        val targetUrl = resolveSearchOrUrl(rawInput)
        if (targetUrl.isBlank()) return
        if (UrlPolicyValidator.isBlockedSite(targetUrl)) {
            emitMessage("This site is not supported.")
            return
        }
        val activeId = _activeBrowserTabId.value
        _browserTabs.update { tabs ->
            tabs.map { tab ->
                if (tab.id == activeId) {
                    tab.copy(
                        url = targetUrl,
                        title = targetUrl,
                        isInBrowser = true,
                        isLoading = true,
                        loadProgress = 15,
                        detectedFiles = emptyList()
                    )
                } else tab
            }
        }
    }

    fun openUrlFromHistory(url: String) {
        _isHistoryScreenOpen.value = false
        _isSettingsOpen.value = false
        _activeTab.value = AppTab.BROWSER
        openUrlInActiveTab(url)
    }

    fun returnActiveTabToHome() {
        val activeId = _activeBrowserTabId.value
        _browserTabs.update { tabs ->
            tabs.map { tab ->
                if (tab.id == activeId) {
                    tab.copy(
                        url = "",
                        title = "New Tab",
                        isInBrowser = false,
                        isLoading = false,
                        loadProgress = 0,
                        canGoBack = false,
                        canGoForward = false,
                        detectedFiles = emptyList()
                    )
                } else tab
            }
        }
    }

    fun createNewBrowserTab() {
        val newTab = BrowserTabState(id = UUID.randomUUID().toString())
        _browserTabs.update { it + newTab }
        _activeBrowserTabId.value = newTab.id
    }

    fun switchBrowserTab(tabId: String) {
        if (_browserTabs.value.any { it.id == tabId }) {
            _activeBrowserTabId.value = tabId
        }
    }

    fun closeBrowserTab(tabId: String) {
        val current = _browserTabs.value
        if (current.size <= 1) {
            val fresh = BrowserTabState(id = UUID.randomUUID().toString())
            _browserTabs.value = listOf(fresh)
            _activeBrowserTabId.value = fresh.id
            return
        }
        val updated = current.filterNot { it.id == tabId }
        _browserTabs.value = updated
        if (_activeBrowserTabId.value == tabId) {
            _activeBrowserTabId.value = updated.last().id
        }
    }

    fun updateBrowserTabPageState(
        tabId: String,
        url: String? = null,
        title: String? = null,
        isLoading: Boolean? = null,
        progress: Int? = null,
        canGoBack: Boolean? = null,
        canGoForward: Boolean? = null
    ) {
        _browserTabs.update { tabs ->
            tabs.map { tab ->
                if (tab.id == tabId) {
                    val nextUrl = url ?: tab.url
                    val nextTitle = title?.ifBlank { tab.title } ?: tab.title
                    val isYouTube = UrlPolicyValidator.isYouTubeUrlOrSearch(nextUrl, nextTitle)
                    tab.copy(
                        url = nextUrl,
                        title = nextTitle,
                        isLoading = isLoading ?: tab.isLoading,
                        loadProgress = progress ?: tab.loadProgress,
                        canGoBack = canGoBack ?: tab.canGoBack,
                        canGoForward = canGoForward ?: tab.canGoForward,
                        detectedFiles = if (isYouTube) emptyList() else tab.detectedFiles
                    )
                } else tab
            }
        }
    }

    fun recordBrowserHistory(title: String, url: String) {
        viewModelScope.launch {
            repository.recordBrowserVisit(title, url)
        }
    }

    fun onMediaDetectedInTab(tabId: String, file: DetectedMediaFile) {
        if (UrlPolicyValidator.isYouTubeUrlOrSearch(file.url) || UrlPolicyValidator.isBlockedExecutable(file.url, file.mimeType)) {
            return
        }
        _browserTabs.update { tabs ->
            tabs.map { tab ->
                if (tab.id == tabId &&
                    !UrlPolicyValidator.isYouTubeUrlOrSearch(tab.url, tab.title) &&
                    tab.detectedFiles.none { it.url == file.url }
                ) {
                    tab.copy(detectedFiles = tab.detectedFiles + file)
                } else tab
            }
        }
    }

    fun clearDetectedMediaInTab(tabId: String) {
        _browserTabs.update { tabs ->
            tabs.map { tab ->
                if (tab.id == tabId) tab.copy(detectedFiles = emptyList()) else tab
            }
        }
    }

    // ---- Shortcuts ----
    fun addShortcut(title: String, url: String, colorHex: Long) {
        if (title.isBlank() || url.isBlank()) return
        if (UrlPolicyValidator.isBlockedSite(url)) {
            emitMessage("This site is not supported.")
            return
        }
        viewModelScope.launch {
            repository.addShortcut(title, url, colorHex)
            emitMessage("Shortcut added")
        }
    }

    fun removeShortcut(id: Long) {
        viewModelScope.launch {
            repository.removeShortcut(id)
            emitMessage("Shortcut removed")
        }
    }

    // ---- Browser Direct Download Actions ----
    fun requestStartDownload(file: DetectedMediaFile) {
        requestStartDownload(
            PendingDownloadRequest(
                url = file.url,
                fileName = file.fileName,
                mimeType = file.mimeType,
                category = file.category,
                sizeBytes = file.sizeBytes
            )
        )
    }

    fun requestStartDownload(request: PendingDownloadRequest) {
        if (UrlPolicyValidator.isYouTubeUrlOrSearch(request.url)) {
            return
        }
        if (UrlPolicyValidator.isBlockedExecutable(request.fileName, request.mimeType)) {
            emitMessage("Executable files cannot be downloaded.")
            return
        }
        if (settings.value.askSaveLocation) {
            _pendingSaveRequest.value = request
        } else {
            executeDownload(request, settings.value.storageLocation)
        }
    }

    fun confirmPendingSave(location: StorageLocation) {
        val req = _pendingSaveRequest.value ?: return
        _pendingSaveRequest.value = null
        executeDownload(req, location)
    }

    fun dismissPendingSave() {
        _pendingSaveRequest.value = null
    }

    private fun executeDownload(request: PendingDownloadRequest, location: StorageLocation) {
        viewModelScope.launch {
            downloadEngine.enqueueDownload(
                url = request.url,
                fileName = request.fileName,
                mimeType = request.mimeType,
                category = request.category,
                totalBytes = request.sizeBytes,
                storageOverride = location
            )
            emitMessage(
                text = "Download started: ${request.fileName}",
                actionLabel = "View",
                navigateToProgress = true
            )
        }
    }

    // ---- Progress Tab Actions ----
    fun pauseDownload(id: Long) = downloadEngine.pauseDownload(id)
    fun resumeDownload(id: Long) = downloadEngine.resumeDownload(id)
    fun cancelDownload(id: Long) = downloadEngine.cancelDownload(id)

    // ---- Finished Tab & Vault ----
    fun setCategoryFilter(category: MediaCategory) {
        _selectedCategory.value = category
    }

    fun setFinishedSearchQuery(query: String) {
        _finishedSearchQuery.value = query
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun toggleGridView() {
        _isGridView.update { !it }
    }

    fun unlockVault() {
        _isVaultUnlocked.value = true
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
    }

    fun renameFinishedDownload(item: DownloadItemEntity, newName: String) {
        viewModelScope.launch {
            val ok = repository.renameDownload(item, newName)
            emitMessage(if (ok) "Renamed successfully" else "Could not rename file")
        }
    }

    fun moveDownloadPrivacy(item: DownloadItemEntity, moveToPrivate: Boolean) {
        viewModelScope.launch {
            val ok = repository.togglePrivateFolder(item, moveToPrivate, settings.value.storageLocation)
            if (ok) {
                emitMessage(if (moveToPrivate) "Moved to Private Folder" else "Moved back to Downloads")
            } else {
                emitMessage("Could not move file")
            }
        }
    }

    fun deleteFinishedDownload(item: DownloadItemEntity) {
        viewModelScope.launch {
            if (playbackState.value.currentItem?.id == item.id) {
                playbackController.stopAndClose()
            }
            repository.deleteDownload(item, deleteFileFromDisk = true)
            refreshStorageInfo()
            emitMessage("Deleted ${item.fileName}")
        }
    }

    // ---- History & Data Clearing ----
    fun deleteBrowserHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteBrowserHistoryItem(id)
        }
    }

    fun clearHistoryByRange(range: HistoryClearRange) {
        viewModelScope.launch {
            val duration = range.durationMillis
            if (duration == null) {
                // Permanent — delete all history from the beginning up to now
                repository.clearBrowserHistory()
                repository.clearPublicFinishedHistory()
                emitMessage("All history permanently deleted")
            } else {
                val since = System.currentTimeMillis() - duration
                repository.clearHistorySince(since)
                emitMessage("Deleted history from ${range.label.lowercase()}")
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearBrowserHistory()
            repository.clearPublicFinishedHistory()
            runCatching {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
            }
            emitMessage("All history, cookies & cache cleared")
        }
    }

    fun clearBrowserData() {
        clearAllData()
    }

    // ---- Settings Updates ----
    fun setStorageLocation(location: StorageLocation) {
        viewModelScope.launch {
            settingsStore.setStorageLocation(location)
            refreshStorageInfo(location)
        }
    }

    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setWifiOnly(enabled) }
    }

    fun setMaxSimultaneous(count: Int) {
        viewModelScope.launch { settingsStore.setMaxSimultaneous(count) }
    }

    fun setSpeedBoost(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setSpeedBoost(enabled) }
    }

    fun setAskSaveLocation(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAskSaveLocation(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            settingsStore.setLanguage(language)
            emitMessage("Language set to $language")
        }
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { settingsStore.setSearchEngine(engine) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setNotificationsEnabled(enabled) }
    }

    fun setVaultPin(pin: String) {
        viewModelScope.launch {
            settingsStore.setVaultPin(pin)
            if (pin.isEmpty()) {
                settingsStore.setBiometricEnabled(false)
                _isVaultUnlocked.value = false
                emitMessage("Private folder PIN removed")
            } else {
                emitMessage("Private folder PIN saved")
            }
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setBiometricEnabled(enabled) }
    }

    fun verifyVaultPin(pin: String): Boolean {
        return settingsStore.verifyPin(pin, settings.value.vaultPinHash)
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.unregister()
        playbackController.stopAndClose()
    }
}
