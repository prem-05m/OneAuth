package com.oneauth.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import com.oneauth.app.data.repository.PasswordRepository
import com.oneauth.app.data.repository.TotpRepository
import com.oneauth.app.data.security.BiometricHelper
import com.oneauth.app.data.security.BiometricStatus
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateBackup: () -> Unit,
    onNavigateRestore: () -> Unit,
    onNavigateSyncPC: () -> Unit,
    biometricHelper: BiometricHelper? = null,
    totpRepository: TotpRepository? = null,
    passwordRepository: PasswordRepository? = null,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.settingsState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Danger zone dialog states
    var showClearAuthConfirm by remember { mutableStateOf(false) }
    var showClearPassConfirm by remember { mutableStateOf(false) }
    var pendingClearAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Main scrollable content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(top = 160.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {

                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // ── Sync ─────────────────────────────────────────────────────────
                SettingsGroup(title = "Sync") {
                    SettingsItem(
                        icon = Icons.Rounded.Devices,
                        title = "Sync with PC",
                        onClick = {
                            if (biometricHelper != null && context is FragmentActivity) {
                                when (biometricHelper.checkBiometricStatus()) {
                                    BiometricStatus.AVAILABLE -> biometricHelper.showBiometricPrompt(
                                        activity = context as FragmentActivity,
                                        onSuccess = { onNavigateSyncPC() },
                                        onError = { _, _ -> },
                                        onFailed = {}
                                    )
                                    else -> onNavigateSyncPC()
                                }
                            } else {
                                onNavigateSyncPC()
                            }
                        },
                        isTop = true,
                        isBottom = true
                    )
                }

                // ── Security ─────────────────────────────────────────────────────
                SettingsGroup(title = "Security") {
                    SettingsSwitch(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Biometric Auth",
                        checked = state.biometricEnabled,
                        onCheckedChange = viewModel::setBiometricEnabled,
                        isTop = true
                    )
                    
                    SettingsSwitch(
                        icon = Icons.Rounded.Screenshot,
                        title = "Block Screenshots",
                        checked = state.screenCaptureEnabled,
                        onCheckedChange = viewModel::setScreenCaptureEnabled,
                        isBottom = true
                    )
                }

                SettingsGroup(title = "App Lock") {
                    SettingsDropdown(
                        icon = Icons.AutoMirrored.Rounded.ExitToApp,
                        title = "Lock After (App Leave)",
                        options = listOf(
                            0 to "Immediately",
                            10 to "10 seconds",
                            30 to "30 seconds",
                            60 to "1 minute",
                            120 to "2 minutes",
                            300 to "5 minutes"
                        ),
                        selectedValue = state.lockAfterSeconds,
                        onSelect = { viewModel.setLockAfterSeconds(it) },
                        isTop = true,
                        isBottom = false
                    )

                    SettingsSwitch(
                        icon = Icons.Rounded.LockClock,
                        title = "Inactivity Lock",
                        checked = state.inactivityLockEnabled,
                        onCheckedChange = viewModel::setInactivityLockEnabled,
                        isTop = false,
                        isBottom = !state.inactivityLockEnabled
                    )

                    if (state.inactivityLockEnabled) {
                        SettingsDropdown(
                            icon = Icons.Rounded.Timer,
                            title = "Inactivity Timeout",
                            options = listOf(
                                10 to "10 seconds",
                                30 to "30 seconds",
                                60 to "1 minute",
                                120 to "2 minutes",
                                300 to "5 minutes"
                            ),
                            selectedValue = state.inactivitySeconds,
                            onSelect = { viewModel.setInactivitySeconds(it) },
                            isBottom = true
                        )
                    }
                }

                // ── Backup ───────────────────────────────────────────────────────
                SettingsGroup(title = "Backup & Restore") {
                    SettingsItem(
                        icon = Icons.Rounded.CloudUpload,
                        title = "Create Backup",
                        onClick = onNavigateBackup,
                        isTop = true
                    )

                    SettingsItem(
                        icon = Icons.Rounded.SettingsBackupRestore,
                        title = "Restore Backup",
                        onClick = onNavigateRestore,
                        isTop = false,
                        isBottom = true
                    )
                }

                // ── Appearance ───────────────────────────────────────────────────
                SettingsGroup(title = "Appearance") {
                    SettingsSwitch(
                        icon = Icons.Rounded.Palette,
                        title = "Dynamic Color",
                        checked = state.dynamicColorEnabled,
                        onCheckedChange = viewModel::setDynamicColor,
                        isTop = true
                    )

                    SettingsDropdown(
                        icon = Icons.Rounded.DarkMode,
                        title = "Theme",
                        options = listOf(0 to "System Default", 1 to "Light Theme", 2 to "Dark Theme"),
                        selectedValue = state.darkTheme,
                        onSelect = { viewModel.setDarkTheme(it) },
                        isBottom = true
                    )
                }

                Spacer(Modifier.height(16.dp))

                // ── Danger Zone ────────────────────────────────────────────────
                SettingsGroup(title = "Danger Zone") {
                    // Clear Auth Accounts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                            .clickable { showClearAuthConfirm = true }
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Clear All Auth Accounts",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Remove all TOTP accounts permanently",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Clear Password Vault
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                            .clickable { showClearPassConfirm = true }
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Clear All Passwords",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Delete all saved passwords permanently",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Spacer(Modifier.height(48.dp))
            }

            // Top Scrim Gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.8f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Floating back button island
            Surface(
                modifier = Modifier
                    .padding(top = WindowInsets.systemBars.asPaddingValues().calculateTopPadding() + 16.dp, start = 24.dp)
                    .size(48.dp)
                    .align(Alignment.TopStart),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                ),
                onClick = onBack
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    // ── Confirmation Dialogs ──────────────────────────────────────────────────

    fun triggerBiometricAndClear(action: suspend () -> Unit) {
        if (biometricHelper == null || context !is FragmentActivity) {
            coroutineScope.launch { action() }
            return
        }
        when (biometricHelper.checkBiometricStatus()) {
            BiometricStatus.AVAILABLE -> {
                biometricHelper.showBiometricPrompt(
                    activity = context as FragmentActivity,
                    onSuccess = { coroutineScope.launch { action() } },
                    onError = { _, _ -> },
                    onFailed = {}
                )
            }
            else -> coroutineScope.launch { action() }
        }
    }

    if (showClearAuthConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAuthConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Clear All Auth Accounts?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will permanently delete ALL your TOTP authenticator accounts.\n\n" +
                        "⚠\uFE0F You will lose access to any accounts that use these codes. " +
                        "Make sure you have backup access methods before proceeding.\n\n" +
                        "This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAuthConfirm = false
                        triggerBiometricAndClear { totpRepository?.deleteAll() }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAuthConfirm = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    if (showClearPassConfirm) {
        AlertDialog(
            onDismissRequest = { showClearPassConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Clear All Passwords?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will permanently delete ALL saved passwords from your vault.\n\n" +
                        "⚠\uFE0F There is no way to recover deleted passwords. " +
                        "Export a backup before proceeding.\n\n" +
                        "This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearPassConfirm = false
                        triggerBiometricAndClear { passwordRepository?.deleteAll() }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearPassConfirm = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            ),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics { heading() }
        )
        Column(
            content = content,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        )
    }
}

@Composable
private fun SettingsSwitch(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isTop: Boolean = false,
    isBottom: Boolean = false
) {
    val shape = when {
        isTop && isBottom -> RoundedCornerShape(24.dp)
        isTop -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        isBottom -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
        else -> RoundedCornerShape(4.dp)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.width(16.dp))
        PremiumSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PremiumSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        animationSpec = androidx.compose.animation.core.tween(300),
        label = "trackColor"
    )
    val thumbOffset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (checked) 26.dp else 4.dp,
        animationSpec = androidx.compose.animation.core.tween(300),
        label = "thumbOffset"
    )

    Box(
        modifier = modifier
            .width(50.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(trackColor)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
        )
    }
}

@Composable
private fun SettingsItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit,
    isTop: Boolean = false,
    isBottom: Boolean = false
) {
    val shape = when {
        isTop && isBottom -> RoundedCornerShape(24.dp)
        isTop -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        isBottom -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
        else -> RoundedCornerShape(4.dp)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.width(16.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun <T> SettingsDropdown(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    options: List<Pair<T, String>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    isTop: Boolean = false,
    isBottom: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.find { it.first == selectedValue }?.second ?: ""
    val shape = when {
        isTop && isBottom -> RoundedCornerShape(24.dp)
        isTop -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        isBottom -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
        else -> RoundedCornerShape(4.dp)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { expanded = true }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.width(16.dp))
        Box {
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            
            MaterialTheme(
                shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(20.dp))
            ) {
                DropdownMenu(
                    expanded = expanded, 
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    options.forEach { (value, label) ->
                        val isSelected = value == selectedValue
                        DropdownMenuItem(
                            text = { 
                                Text(
                                    text = label, 
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                ) 
                            },
                            trailingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) }
                            } else null,
                            onClick = { onSelect(value); expanded = false },
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}
