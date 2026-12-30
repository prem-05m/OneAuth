package com.oneauth.app.ui.passwords

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.ui.platform.LocalContext
import com.oneauth.app.data.model.PasswordEntryUi
import com.oneauth.app.ui.components.EmptyStateView
import com.oneauth.app.ui.components.PasswordCard
import com.oneauth.app.ui.settings.SettingsViewModel
import com.oneauth.app.util.ClipboardHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordScreen(
    triggerAdd: Boolean = false,
    onAddHandled: () -> Unit = {},
    viewModel: PasswordViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settingsState.collectAsStateWithLifecycle()
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddSheet by remember { mutableStateOf(false) }
    var editEntry by remember { mutableStateOf<PasswordEntryUi?>(null) }
    var showDetailSheet by remember { mutableStateOf<PasswordEntryUi?>(null) }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Open add sheet when TopIslandBar + is tapped
    LaunchedEffect(triggerAdd) {
        if (triggerAdd) {
            showAddSheet = true
            onAddHandled()
        }
    }

    if (showAddSheet || editEntry != null) {
        AddPasswordSheet(
            initialEntry = editEntry,
            onSave = { title, providerId, username, password, notes, url, tags ->
                if (editEntry != null) {
                    viewModel.updatePasswordEntry(editEntry!!.id, title, providerId, username, password, notes, url, tags, editEntry!!.createdAt)
                    editEntry = null
                } else {
                    viewModel.addPasswordEntry(title, providerId, username, password, notes, url, tags)
                    showAddSheet = false
                }
            },
            onDismiss = { showAddSheet = false; editEntry = null }
        )
    }

    showDetailSheet?.let { entry ->
        PasswordDetailSheet(
            entry = entry,
            onEdit = {
                showDetailSheet = null
                editEntry = entry
            },
            onDelete = {
                viewModel.deleteEntry(entry.id)
                showDetailSheet = null
            },
            onCopyPassword = {
                ClipboardHelper.copyAndAutoClear(
                    clipboardManager = clipboard,
                    text = entry.password,
                    autoClearEnabled = settings.autoClearClipboard,
                    delaySeconds = settings.autoClearSeconds
                )
                viewModel.showSnackbar("Password copied!")
            },
            onCopyUsername = {
                ClipboardHelper.copyAndAutoClear(
                    clipboardManager = clipboard,
                    text = entry.username,
                    autoClearEnabled = settings.autoClearClipboard,
                    delaySeconds = settings.autoClearSeconds
                )
                viewModel.showSnackbar("Username copied!")
            },
            onDismiss = { showDetailSheet = null }
        )
    }

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 100.dp)
            ) {
                item {
                    Text(
                        text = "Passwords",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 48.dp, bottom = 8.dp)
                    )
                }
                itemsIndexed(
                    items = uiState.entries,
                    key = { _, entry -> entry.id }
                ) { index, entry ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(300, delayMillis = index * 30)) +
                                slideInVertically(tween(300, delayMillis = index * 30)) { it / 2 }
                    ) {
                            val context = LocalContext.current
                            PasswordCard(
                                entry = entry,
                                isTop = index == 0,
                                isBottom = index == uiState.entries.lastIndex,
                                onCopyPassword = {
                                    ClipboardHelper.copyAndAutoClear(
                                        clipboardManager = clipboard,
                                        text = entry.password,
                                        autoClearEnabled = settings.autoClearClipboard,
                                        delaySeconds = settings.autoClearSeconds
                                    )
                                    viewModel.showSnackbar("Password copied!")
                                },
                                onLongPress = {
                                    showDetailSheet = entry
                                }
                            )
                    }
                }
            }

            if (uiState.entries.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Password,
                    title = "Your vault is empty",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top Scrim Gradient
        AnimatedVisibility(
            visible = isScrolled,
            enter = fadeIn(animationSpec = tween(300)),
            exit = fadeOut(animationSpec = tween(300))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.8f),
                                androidx.compose.ui.graphics.Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}
