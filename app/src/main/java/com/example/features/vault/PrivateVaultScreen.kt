package com.example.features.vault

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.LocalMinimalColors
import com.example.core.preferences.MinimalPreferences
import com.example.features.home.AppContextMenuSheet
import com.example.features.home.MinimalAppIcon
import com.example.features.launcher.LauncherUiState
import com.example.platform.packages.AppShortcutItem
import com.example.platform.packages.InstalledApp

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PrivateVaultScreen(
    state: LauncherUiState,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    getShortcuts: (InstalledApp) -> List<AppShortcutItem>,
    onBack: () -> Unit,
    onUnlockSuccess: () -> Unit,
    onLockNow: (Boolean) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onToggleVaultApp: (InstalledApp) -> Unit,
    onRenameApp: (InstalledApp, String?) -> Unit,
    onSetCustomIcon: (InstalledApp, String?) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onRequestSystemPrivateSpaceLock: (Boolean) -> Unit,
    onOpenSystemPrivateSpaceSettings: () -> Unit,
    onUpdatePreferences: ((MinimalPreferences) -> MinimalPreferences) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val extended = LocalMinimalColors.current
    val prefs = state.preferences

    var authError by remember { mutableStateOf<String?>(null) }
    var vaultSearch by remember { mutableStateOf("") }
    var showAddAppsSheet by remember { mutableStateOf(false) }
    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var autoPromptedOnce by remember { mutableStateOf(false) }

    val legacyCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            authError = null
            onUnlockSuccess()
        } else {
            authError = "Authentication cancelled"
        }
    }

    fun triggerAuthentication() {
        authError = null
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguard == null || !keyguard.isDeviceSecure) {
            // No device screen lock configured — allow direct access transparently
            onUnlockSuccess()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val prompt = BiometricPrompt.Builder(context)
                    .setTitle("Unlock Private Vault")
                    .setSubtitle("Use Fingerprint, Face, or Device PIN")
                    .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                    .build()
                prompt.authenticate(
                    CancellationSignal(),
                    context.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            authError = null
                            onUnlockSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            authError = errString?.toString() ?: "Authentication cancelled"
                        }

                        override fun onAuthenticationFailed() {
                            authError = "Try again"
                        }
                    }
                )
            }.onFailure {
                @Suppress("DEPRECATION")
                val intent = keyguard.createConfirmDeviceCredentialIntent(
                    "Unlock Private Vault",
                    "Authenticate to access private apps"
                )
                if (intent != null) {
                    legacyCredentialLauncher.launch(intent)
                } else {
                    onUnlockSuccess()
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val intent = keyguard.createConfirmDeviceCredentialIntent(
                "Unlock Private Vault",
                "Authenticate to access private apps"
            )
            if (intent != null) {
                legacyCredentialLauncher.launch(intent)
            } else {
                onUnlockSuccess()
            }
        }
    }

    LaunchedEffect(state.isPrivateVaultUnlocked) {
        if (!state.isPrivateVaultUnlocked && !autoPromptedOnce) {
            autoPromptedOnce = true
            triggerAuthentication()
        }
    }

    val totalVaultCount = state.systemPrivateSpaceApps.size + state.privateVaultApps.size
    val filteredSystemPrivate = remember(vaultSearch, state.systemPrivateSpaceApps) {
        if (vaultSearch.isBlank()) state.systemPrivateSpaceApps
        else state.systemPrivateSpaceApps.filter {
            it.displayLabel.contains(vaultSearch, ignoreCase = true)
        }
    }
    val filteredMinimalVault = remember(vaultSearch, state.privateVaultApps) {
        if (vaultSearch.isBlank()) state.privateVaultApps
        else state.privateVaultApps.filter {
            it.displayLabel.contains(vaultSearch, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("private_vault_screen")
    ) {
        // Minimal Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("vault_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back to Home",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    text = "PRIVATE VAULT",
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    letterSpacing = 1.6.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (state.isPrivateVaultUnlocked) {
                        "$totalVaultCount private apps · Auto-locks on exit"
                    } else {
                        "Locked · Device authentication required"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.mutedText
                )
            }
            if (state.isPrivateVaultUnlocked) {
                IconButton(
                    onClick = { showAddAppsSheet = true },
                    modifier = Modifier.testTag("vault_add_apps_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add apps to Private Vault",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = { onLockNow(true) },
                    modifier = Modifier.testTag("vault_lock_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Lock Private Vault",
                        tint = extended.signalAccent
                    )
                }
            }
        }

        if (!state.isPrivateVaultUnlocked) {
            // Clean architectural Biometric Lock Gate
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, extended.hairline, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = "Private Vault Locked",
                            tint = extended.signalAccent,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Text(
                        text = "Private Vault is Locked",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Text(
                        text = "Access your Android Private Space apps and hidden vault apps with Fingerprint, Face, or device PIN.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extended.mutedText,
                        textAlign = TextAlign.Center
                    )

                    if (!authError.isNullOrBlank()) {
                        Text(
                            text = authError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.signalAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { triggerAuthentication() },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vault_unlock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Unlock Vault")
                    }
                }
            }
        } else {
            // Unlocked Vault Contents
            if (totalVaultCount > 4) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(0.5.dp, extended.hairline, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = extended.mutedText,
                        modifier = Modifier.size(17.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (vaultSearch.isEmpty()) {
                            Text(
                                text = "Filter private apps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extended.mutedText
                            )
                        }
                        BasicTextField(
                            value = vaultSearch,
                            onValueChange = { vaultSearch = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            cursorBrush = SolidColor(extended.signalAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (vaultSearch.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear filter",
                            tint = extended.mutedText,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { vaultSearch = "" }
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("vault_apps_list")
            ) {
                // SECTION 1: Android 15+ Native Private Space Profile
                if (state.privateSpaceStatus.isSupportedByOs || state.privateSpaceStatus.hasSystemPrivateProfile) {
                    item(key = "sys_private_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) {
                            Text(
                                text = "ANDROID PRIVATE SPACE",
                                fontFamily = extended.monoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.4.sp,
                                color = extended.mutedText
                            )
                            if (state.privateSpaceStatus.hasSystemPrivateProfile) {
                                val isLocked = state.privateSpaceStatus.isSystemPrivateLocked
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isLocked) extended.signalAccent.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .border(
                                            0.5.dp,
                                            if (isLocked) extended.signalAccent else extended.hairline,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { onRequestSystemPrivateSpaceLock(!isLocked) }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                        .testTag("vault_toggle_system_space_btn")
                                ) {
                                    Text(
                                        text = if (isLocked) "Unlock Space" else "Lock Space",
                                        fontFamily = extended.monoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isLocked) extended.signalAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (!state.privateSpaceStatus.hasSystemPrivateProfile) {
                        item(key = "sys_private_setup") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(0.5.dp, extended.hairline, RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenSystemPrivateSpaceSettings)
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = "Android Private Space",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (state.isDefaultLauncher) {
                                            "Set up Private Space in Android Settings to see its isolated apps here."
                                        } else {
                                            "Set MINIMAL as default Home app to access Android Private Space apps directly."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extended.mutedText
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Open Private Space Settings",
                                    tint = extended.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else if (state.privateSpaceStatus.isUnlocking && filteredSystemPrivate.isEmpty()) {
                        item(key = "sys_private_unlocking") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(0.5.dp, extended.signalAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                                    .testTag("sys_private_unlocking_card")
                            ) {
                                CircularProgressIndicator(
                                    color = extended.signalAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Unlocking Android Private Space…",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Loading private profile apps as soon as Android unlocks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extended.mutedText
                                    )
                                }
                            }
                        }
                    } else if (state.privateSpaceStatus.isSystemPrivateLocked) {
                        item(key = "sys_private_locked") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(0.5.dp, extended.hairline, RoundedCornerShape(14.dp))
                                    .clickable { onRequestSystemPrivateSpaceLock(false) }
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Shield,
                                        contentDescription = null,
                                        tint = extended.signalAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "System Private Space is locked",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Tap to authenticate and reveal Android Private Space apps",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extended.mutedText
                                        )
                                    }
                                }
                            }
                        }
                    } else if (filteredSystemPrivate.isEmpty()) {
                        item(key = "sys_private_empty") {
                            Text(
                                text = "Android Private Space is unlocked (no apps found).",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.mutedText
                            )
                        }
                    } else {
                        items(filteredSystemPrivate, key = { it.componentKey }) { app ->
                            VaultAppRow(
                                app = app,
                                prefs = prefs,
                                loadIcon = loadIcon,
                                badgeLabel = "SPACE",
                                onClick = { onLaunchApp(app) },
                                onLongClick = { contextMenuApp = app }
                            )
                        }
                    }

                    item(key = "vault_section_divider") {
                        HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }

                // SECTION 2: MINIMAL Private Vault Apps (Works on all Android versions)
                item(key = "minimal_vault_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "VAULTED APPS (${state.privateVaultApps.size})",
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            color = extended.mutedText
                        )
                        Text(
                            text = "+ Add / Edit",
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.signalAccent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAddAppsSheet = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (filteredMinimalVault.isEmpty()) {
                    item(key = "minimal_vault_empty") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(0.5.dp, extended.hairline, RoundedCornerShape(16.dp))
                                .padding(20.dp)
                        ) {
                            Text(
                                text = "No apps in MINIMAL Vault yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Vaulted apps are completely hidden from Home, All Apps, and Search until unlocked.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.mutedText,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = { showAddAppsSheet = true },
                                shape = RoundedCornerShape(50)
                            ) {
                                Text("Select Apps to Hide in Vault")
                            }
                        }
                    }
                } else {
                    items(filteredMinimalVault, key = { it.componentKey }) { app ->
                        VaultAppRow(
                            app = app,
                            prefs = prefs,
                            loadIcon = loadIcon,
                            badgeLabel = null,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { contextMenuApp = app }
                        )
                    }
                }

                // Stealth container visibility toggle (per Android 15 Private Space launcher guidelines)
                item(key = "vault_stealth_toggle") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(0.5.dp, extended.hairline, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Show Private Vault in All Apps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Turn off for stealth mode — access anytime by typing \"vault\" in Search.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.mutedText
                            )
                        }
                        Switch(
                            checked = prefs.showPrivateVaultInDrawer,
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(showPrivateVaultInDrawer = enabled) }
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    // Add / Remove Apps Checklist Bottom Sheet
    if (showAddAppsSheet) {
        var pickerQuery by remember { mutableStateOf("") }
        val pickerApps = remember(pickerQuery, state.allApps) {
            if (pickerQuery.isBlank()) state.allApps
            else state.allApps.filter { it.displayLabel.contains(pickerQuery, ignoreCase = true) }
        }
        ModalBottomSheet(
            onDismissRequest = { showAddAppsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "SELECT APPS FOR PRIVATE VAULT",
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = extended.mutedText
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = extended.mutedText,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (pickerQuery.isEmpty()) {
                            Text("Search installed apps", style = MaterialTheme.typography.bodySmall, color = extended.mutedText)
                        }
                        BasicTextField(
                            value = pickerQuery,
                            onValueChange = { pickerQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(extended.signalAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    items(pickerApps, key = { "pick_${it.componentKey}" }) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleVaultApp(app) }
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            MinimalAppIcon(
                                app = app,
                                iconShape = prefs.iconShape,
                                iconSize = 32.dp,
                                monochrome = prefs.monochromeIconTint,
                                loadIcon = loadIcon,
                                iconStyleMode = prefs.iconStyleMode,
                                hasExternalIconPack = prefs.selectedIconPackPackage != null
                            )
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (app.isInPrivateVault) extended.signalAccent
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        0.75.dp,
                                        if (app.isInPrivateVault) extended.signalAccent else extended.hairline,
                                        CircleShape
                                    )
                            ) {
                                if (app.isInPrivateVault) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "In Vault",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    contextMenuApp?.let { app ->
        AppContextMenuSheet(
            app = app,
            shortcuts = remember(app.componentKey) { getShortcuts(app) },
            onDismiss = { contextMenuApp = null },
            onToggleFavorite = {},
            onRename = { onRenameApp(app, it) },
            onSetCustomIcon = { onSetCustomIcon(app, it) },
            onTogglePrivateVault = if (!app.isPrivateSpace) ({ onToggleVaultApp(app) }) else null,
            onToggleHidden = {},
            onLaunchShortcut = onLaunchShortcut,
            onOpenAppInfo = { onOpenAppInfo(app.packageName) },
            onUninstall = { onUninstall(app.packageName) },
            showFavoriteAndHide = false
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultAppRow(
    app: InstalledApp,
    prefs: MinimalPreferences,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    badgeLabel: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val extended = LocalMinimalColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag("vault_app_${app.packageName}")
    ) {
        MinimalAppIcon(
            app = app,
            iconShape = prefs.iconShape,
            iconSize = prefs.iconSizeDp.dp,
            monochrome = prefs.monochromeIconTint,
            loadIcon = loadIcon,
            iconStyleMode = prefs.iconStyleMode,
            hasExternalIconPack = prefs.selectedIconPackPackage != null
        )
        Text(
            text = app.displayLabel,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (badgeLabel != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(0.5.dp, extended.hairline, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeLabel,
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.mutedText
                )
            }
        }
    }
}
