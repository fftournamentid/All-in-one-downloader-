package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.SearchEngine
import com.example.data.model.StorageInfo
import com.example.data.model.StorageLocation
import com.example.data.model.ThemeMode
import com.example.data.model.UserSettings
import com.example.ui.components.GetItCard
import com.example.ui.components.StorageIndicatorStrip
import com.example.ui.components.VaultPinDialog
import com.example.ui.theme.LocalGetItColors
import com.example.util.FormatUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    storageInfo: StorageInfo,
    historyCount: Int,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onSetStorageLocation: (StorageLocation) -> Unit,
    onSetWifiOnly: (Boolean) -> Unit,
    onSetMaxSimultaneous: (Int) -> Unit,
    onSetSpeedBoost: (Boolean) -> Unit,
    onSetAskSaveLocation: (Boolean) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onClearBrowserData: () -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onSetVaultPin: (String) -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    var showStorageDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSearchEngineDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var infoDialogContent by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showRemoveAdsDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetNotifications(true)
            onShowMessage("Download notifications enabled")
        } else {
            onSetNotifications(false)
            onShowMessage("Notification permission denied")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Storage usage strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StorageIndicatorStrip(storageInfo = storageInfo)
                    Text(
                        text = "GetIt saved files: ${FormatUtils.formatBytes(storageInfo.appDownloadsBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // Downloads Section
            item {
                SettingsSectionHeader("Downloads")
                GetItCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsClickableRow(
                            icon = Icons.Rounded.FolderOpen,
                            title = "Download location",
                            subtitle = settings.storageLocation.label,
                            onClick = { showStorageDialog = true },
                            testTag = "settings_download_location"
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Wifi,
                            title = "Download over Wi-Fi only",
                            subtitle = "Pause downloads automatically on mobile data",
                            checked = settings.wifiOnly,
                            onCheckedChange = onSetWifiOnly,
                            testTag = "settings_wifi_only"
                        )
                        SettingsDivider()
                        // Max Simultaneous Downloads (1 to 5)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SettingsIconBadge(Icons.Rounded.Speed)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Simultaneous downloads",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Run 1 to 5 downloads at the same time",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${settings.maxSimultaneousDownloads}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Slider(
                                value = settings.maxSimultaneousDownloads.toFloat(),
                                onValueChange = { onSetMaxSimultaneous(it.roundToInt()) },
                                valueRange = 1f..5f,
                                steps = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .testTag("settings_max_simultaneous_slider")
                            )
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Bolt,
                            title = "Download speed boost",
                            subtitle = "High-throughput buffered multi-connection engine",
                            checked = settings.speedBoostEnabled,
                            onCheckedChange = onSetSpeedBoost,
                            testTag = "settings_speed_boost"
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Save,
                            title = "Ask where to save each time",
                            subtitle = "Choose internal or SD card before each download",
                            checked = settings.askSaveLocation,
                            onCheckedChange = onSetAskSaveLocation,
                            testTag = "settings_ask_save"
                        )
                    }
                }
            }

            // Appearance & Browser Section
            item {
                SettingsSectionHeader("Appearance & Browser")
                GetItCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconBadge(Icons.Rounded.DarkMode)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Theme",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                ThemeMode.entries.forEachIndexed { index, mode ->
                                    SegmentedButton(
                                        selected = settings.themeMode == mode,
                                        onClick = { onSetThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = ThemeMode.entries.size
                                        ),
                                        modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                                    ) {
                                        Text(mode.label, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                        SettingsDivider()
                        SettingsClickableRow(
                            icon = Icons.Rounded.Language,
                            title = "Language",
                            subtitle = settings.language,
                            onClick = { showLanguageDialog = true },
                            testTag = "settings_language"
                        )
                        SettingsDivider()
                        SettingsClickableRow(
                            icon = Icons.Rounded.Search,
                            title = "Default search engine",
                            subtitle = settings.searchEngine.label,
                            onClick = { showSearchEngineDialog = true },
                            testTag = "settings_search_engine"
                        )
                        SettingsDivider()
                        SettingsClickableRow(
                            icon = Icons.Rounded.History,
                            title = "History",
                            subtitle = if (historyCount == 0) "Manage & delete history (1 day, 7 days, 30 days, permanent)"
                            else "$historyCount saved entries • Delete by 1 day, 7 days, 30 days or permanent",
                            onClick = onOpenHistory,
                            testTag = "settings_history"
                        )
                        SettingsDivider()
                        SettingsClickableRow(
                            icon = Icons.Rounded.CleaningServices,
                            title = "Clear all data",
                            subtitle = "Erase all history, cookies & cache immediately",
                            onClick = { showClearConfirmDialog = true },
                            testTag = "settings_clear_browser_data"
                        )
                    }
                }
            }

            // Privacy & Notifications Section
            item {
                SettingsSectionHeader("Privacy & Alerts")
                GetItCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsClickableRow(
                            icon = Icons.Rounded.Lock,
                            title = "Private folder PIN",
                            subtitle = if (settings.hasVaultPin) "PIN active — tap to change" else "Not set — tap to create 4-digit PIN",
                            onClick = { showPinSetupDialog = true },
                            testTag = "settings_vault_pin"
                        )
                        if (settings.hasVaultPin) {
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Fingerprint,
                                title = "Fingerprint unlock",
                                subtitle = "Unlock private folder using device biometrics",
                                checked = settings.biometricEnabled,
                                onCheckedChange = onSetBiometric,
                                testTag = "settings_biometric"
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.RemoveCircleOutline,
                                title = "Remove private folder PIN",
                                subtitle = "Turn off PIN lock protection",
                                onClick = { onSetVaultPin("") },
                                testTag = "settings_remove_pin"
                            )
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Download notifications",
                            subtitle = "Show progress and completion alerts",
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetNotifications(enable)
                                }
                            },
                            testTag = "settings_notifications"
                        )
                    }
                }
            }

            // Pro / Remove Ads Placeholder Card
            item {
                GetItCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showRemoveAdsDialog = true }
                        .testTag("settings_remove_ads")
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
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Remove ads",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Upgrade for a clean, uninterrupted experience",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Legal, Disclaimer & About Section
            item {
                SettingsSectionHeader("Legal & About")
                GetItCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        // Prominent Policy Disclaimer
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PrivacyTip,
                                    contentDescription = "Disclaimer",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Download only content you own or have permission to save.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        SettingsDivider()
                        SettingsClickableRow(
                            icon = Icons.Rounded.Description,
                            title = "Terms of Service",
                            subtitle = "Usage rules & supported sites",
                            onClick = {
                                infoDialogContent = "Terms of Service" to
                                    "GetIt is a general-purpose direct file download manager and mobile browser. You agree to download only content that you own, created, or have explicit legal permission to save. Downloading from YouTube or services that forbid downloading in their terms is not supported."
                            }
                        )
                        SettingsDivider()
                        SettingsClickableRow(
                            icon = Icons.Rounded.Gavel,
                            title = "Privacy Policy",
                            subtitle = "All downloads & PIN stay on your device",
                            onClick = {
                                infoDialogContent = "Privacy Policy" to
                                    "GetIt stores your download history, browser shortcuts, preferences, and private folder PIN strictly locally on your Android device. We do not upload your files or browsing activity to external servers."
                            }
                        )
                        SettingsDivider()
                        SettingsClickableRow(
                            icon = Icons.Rounded.Info,
                            title = "About GetIt",
                            subtitle = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            onClick = {
                                infoDialogContent = "About GetIt" to
                                    "GetIt v${BuildConfig.VERSION_NAME}\n\nA fast, friendly direct file and media downloader with built-in browser, offline media player, and PIN-protected private vault.\n\nDisclaimer: Download only content you own or have permission to save."
                            }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // Storage Location Dialog
    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            title = { Text("Download location") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StorageLocation.entries.forEach { loc ->
                        val available = loc == StorageLocation.INTERNAL || storageInfo.hasSdCard
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = available) {
                                    onSetStorageLocation(loc)
                                    showStorageDialog = false
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.storageLocation == loc,
                                onClick = {
                                    if (available) {
                                        onSetStorageLocation(loc)
                                        showStorageDialog = false
                                    }
                                },
                                enabled = available
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = loc.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (available) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (available) loc.description else "No removable SD card detected",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStorageDialog = false }) { Text("Close") }
            }
        )
    }

    // Language Dialog
    if (showLanguageDialog) {
        val languages = listOf("English", "हिन्दी (Hindi)", "Español", "Français", "Português")
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("Choose language") },
            text = {
                Column {
                    languages.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.language == lang,
                                onClick = {
                                    onSetLanguage(lang)
                                    showLanguageDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(lang, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Close") }
            }
        )
    }

    // Search Engine Dialog
    if (showSearchEngineDialog) {
        AlertDialog(
            onDismissRequest = { showSearchEngineDialog = false },
            title = { Text("Default search engine") },
            text = {
                Column {
                    SearchEngine.entries.forEach { engine ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetSearchEngine(engine)
                                    showSearchEngineDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.searchEngine == engine,
                                onClick = {
                                    onSetSearchEngine(engine)
                                    showSearchEngineDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(engine.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSearchEngineDialog = false }) { Text("Close") }
            }
        )
    }

    // Clear Browser Data Confirmation
    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Clear browser data?") },
            text = { Text("This will clear visited history, cookies, and web cache inside GetIt's built-in browser.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearBrowserData()
                        showClearConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }

    // PIN Setup Dialog
    if (showPinSetupDialog) {
        VaultPinDialog(
            title = if (settings.hasVaultPin) "Change Vault PIN" else "Create Vault PIN",
            subtitle = "Enter a new 4-digit PIN for your private folder",
            isSetupMode = true,
            biometricEnabled = false,
            onVerifyPin = { true },
            onPinCreated = { newPin ->
                onSetVaultPin(newPin)
                showPinSetupDialog = false
            },
            onSuccess = {},
            onDismiss = { showPinSetupDialog = false }
        )
    }

    // Remove Ads Placeholder Dialog
    if (showRemoveAdsDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveAdsDialog = false },
            title = { Text("GetIt Ad-Free") },
            text = {
                Text("In-app purchase integration is ready to connect with Google Play Billing. Once published on Play Store, users can unlock an ad-free experience with a one-time purchase.")
            },
            confirmButton = {
                Button(onClick = { showRemoveAdsDialog = false }) { Text("Got it") }
            }
        )
    }

    // Legal / About Dialog
    infoDialogContent?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoDialogContent = null },
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(onClick = { infoDialogContent = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = LocalGetItColors.current.cardBorder,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}
