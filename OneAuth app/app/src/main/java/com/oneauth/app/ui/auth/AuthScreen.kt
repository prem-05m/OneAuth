package com.oneauth.app.ui.auth

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oneauth.app.ui.components.*
import com.oneauth.app.ui.settings.SettingsViewModel
import com.oneauth.app.util.ClipboardHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    onScanQr: () -> Unit,
    triggerAdd: Boolean = false,
    onAddHandled: () -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settingsState.collectAsStateWithLifecycle()
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddSheet by remember { mutableStateOf(false) }
    var showDetailSheetId by remember { mutableStateOf<String?>(null) }

    // Snackbar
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

    // Detail bottom sheet
    showDetailSheetId?.let { id ->
        val liveState = uiState.cards.find { it.account.id == id }
        if (liveState != null) {
            TotpDetailSheet(
                account = liveState.account,
                currentCode = liveState.code,
                secondsRemaining = liveState.secondsRemaining,
                onCopyCode = {
                    ClipboardHelper.copyAndAutoClear(
                        clipboardManager = clipboard,
                        text = liveState.code,
                        autoClearEnabled = settings.autoClearClipboard,
                        delaySeconds = settings.autoClearSeconds
                    )
                    viewModel.showSnackbar("Code copied!")
                },
                onDelete = {
                    viewModel.deleteAccount(liveState.account.id)
                    showDetailSheetId = null
                },
                onDismiss = { showDetailSheetId = null }
            )
        } else {
            showDetailSheetId = null
        }
    }

    // Add sheet
    if (showAddSheet) {
        AddTotpSheet(
            onScanQr = {
                showAddSheet = false
                onScanQr()
            },
            onManualEntry = { provider, account, secret, alg, digits, period ->
                viewModel.addTotpAccount(provider, account, secret, alg, digits, period)
                showAddSheet = false
            },
            onDismiss = { showAddSheet = false }
        )
    }

    if (uiState.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 100.dp)
        ) {
            item {
                Text(
                    text = "OneAuth",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 48.dp, bottom = 8.dp)
                )
            }
            itemsIndexed(
                items = uiState.cards,
                key = { _, card -> card.account.id }
            ) { index, cardState ->
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(300, delayMillis = index * 30)) +
                            slideInVertically(tween(300, delayMillis = index * 30)) { it / 2 }
                ) {
                    TotpCard(
                        account = cardState.account,
                        currentCode = cardState.code,
                        secondsRemaining = cardState.secondsRemaining,
                        isTop = index == 0,
                        isBottom = index == uiState.cards.lastIndex,
                        onCardClick = { showDetailSheetId = cardState.account.id },
                        onCopy = { code ->
                            ClipboardHelper.copyAndAutoClear(
                                clipboardManager = clipboard,
                                text = code,
                                autoClearEnabled = settings.autoClearClipboard,
                                delaySeconds = settings.autoClearSeconds
                            )
                            viewModel.showSnackbar("Code copied!")
                        }
                    )
                }
            }
        }

        if (uiState.cards.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Key,
                title = "No accounts yet",
                modifier = Modifier.fillMaxSize()
            )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TotpDetailSheet(
    account: com.oneauth.app.data.model.TotpAccountUi,
    currentCode: String,
    secondsRemaining: Int,
    onCopyCode: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ProviderAvatar(
                providerName = account.providerName,
                size = 64.dp
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = account.providerName,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = account.accountName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            
            Spacer(Modifier.height(32.dp))

            // Code and timer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                onClick = onCopyCode
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedContent(
                        targetState = currentCode.chunked(3).joinToString(" "),
                        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
                        label = "CodeVisibilityAnimation"
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                letterSpacing = 6.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TimerArc(
                            secondsRemaining = secondsRemaining,
                            period = account.period,
                            size = 16.dp,
                            strokeWidth = 2.dp,
                            showText = false
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Tap to copy",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            Button(
                onClick = onDelete,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = androidx.compose.foundation.shape.CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Text(
                    text = "Delete Account",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
