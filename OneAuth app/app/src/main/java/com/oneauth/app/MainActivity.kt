package com.oneauth.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.oneauth.app.data.repository.PasswordRepository
import com.oneauth.app.data.repository.TotpRepository
import com.oneauth.app.data.security.BiometricHelper
import com.oneauth.app.data.security.BiometricStatus
import com.oneauth.app.ui.auth.AuthScreen
import com.oneauth.app.ui.auth.ScanQrScreen
import com.oneauth.app.ui.components.FloatingNavBar
import com.oneauth.app.ui.components.TopIslandBar
import com.oneauth.app.ui.lock.LockScreen
import com.oneauth.app.ui.navigation.Screen
import com.oneauth.app.ui.passwords.PasswordScreen
import com.oneauth.app.ui.settings.BackupScreen
import com.oneauth.app.ui.settings.RestoreScreen
import com.oneauth.app.ui.settings.SettingsScreen
import com.oneauth.app.ui.settings.SettingsViewModel
import com.oneauth.app.ui.theme.OneAuthTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    val interactionFlow = MutableStateFlow(System.currentTimeMillis())

    override fun onUserInteraction() {
        super.onUserInteraction()
        interactionFlow.value = System.currentTimeMillis()
    }

    @Inject
    lateinit var biometricHelper: BiometricHelper

    @Inject
    lateinit var totpRepository: TotpRepository

    @Inject
    lateinit var passwordRepository: PasswordRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val settings by settingsViewModel.settingsState.collectAsStateWithLifecycle()

            LaunchedEffect(settings.screenCaptureEnabled) {
                if (settings.screenCaptureEnabled) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            OneAuthTheme(
                darkTheme = when (settings.darkTheme) {
                    1 -> false
                    2 -> true
                    else -> isSystemInDarkTheme()
                },
                dynamicColor = settings.dynamicColorEnabled
            ) {
                OneAuthAppContent(
                    biometricHelper = biometricHelper,
                    activity = this,
                    totpRepository = totpRepository,
                    passwordRepository = passwordRepository
                )
            }
        }

        intent?.data?.let { uri ->
            if (uri.scheme == "oneauth" && uri.host == "import") {
                val data = uri.getQueryParameter("data")
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun OneAuthAppContent(
    biometricHelper: BiometricHelper,
    activity: MainActivity,
    totpRepository: TotpRepository,
    passwordRepository: PasswordRepository
) {
    // NavController only for Settings/ScanQr/Backup/Restore overlays
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var isLocked by remember { mutableStateOf(true) }
    var isAuthenticating by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var addTriggerForTab by remember { mutableStateOf<Int?>(null) }
    var isFirstLaunch by remember { mutableStateOf(true) }

    // Pager state for Auth (0) and Passwords (1)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val currentTab = pagerState.currentPage

    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStack?.destination?.route

    // Show nav bars only when on the pager (Auth/Passwords) — not Settings etc.
    val showNavBars = currentRoute == null || currentRoute == "pager"

    val interactionTime by activity.interactionFlow.collectAsStateWithLifecycle()
    val settingsViewModel: SettingsViewModel = hiltViewModel(activity)
    val settings by settingsViewModel.settingsState.collectAsStateWithLifecycle()

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()

    // Sync nav bar tab taps → pager
    LaunchedEffect(currentTab) { /* pager drives the tab, nothing to sync */ }

    // Handle Inactivity Timeout
    LaunchedEffect(interactionTime, settings.inactivityLockEnabled, settings.inactivitySeconds, lifecycleState, currentRoute) {
        if (lifecycleState == androidx.lifecycle.Lifecycle.State.RESUMED && !isLocked) {
            if (currentRoute == Screen.SyncPC.route) {
                kotlinx.coroutines.delay(120_000L)
                isLocked = true
            } else if (settings.inactivityLockEnabled && settings.inactivitySeconds > 0) {
                kotlinx.coroutines.delay(settings.inactivitySeconds * 1000L)
                isLocked = true
            }
        }
    }

    // Handle Lock After App Leave
    LaunchedEffect(lifecycleState, settings.lockAfterSeconds) {
        if (lifecycleState != androidx.lifecycle.Lifecycle.State.RESUMED && !isLocked) {
            if (settings.lockAfterSeconds == 0) {
                isLocked = true
            } else {
                kotlinx.coroutines.delay(settings.lockAfterSeconds * 1000L)
                isLocked = true
            }
        }
    }

    // Auto-trigger biometric on first launch only
    LaunchedEffect(isLocked) {
        if (isLocked && isFirstLaunch) {
            isFirstLaunch = false
            triggerBiometric(biometricHelper, activity,
                onAuthenticating = { isAuthenticating = it },
                onSuccess = { isLocked = false; authError = null },
                onError = { code, msg ->
                    isAuthenticating = false
                    authError = if (code == 13) null else msg
                }
            )
        }
    }

    if (isLocked) {
        LockScreen(
            isAuthenticating = isAuthenticating,
            authError = authError,
            onBiometricClick = {
                authError = null
                triggerBiometric(biometricHelper, activity,
                    onAuthenticating = { isAuthenticating = it },
                    onSuccess = { isLocked = false; authError = null },
                    onError = { _, msg -> isAuthenticating = false; authError = msg }
                )
            },
            onDismissError = { authError = null }
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Settings/ScanQr/Backup/Restore overlay via NavController
            NavHost(
                navController = navController,
                startDestination = "pager",
                enterTransition = { fadeIn(tween(200)) + slideInHorizontally(tween(200)) { it / 4 } },
                exitTransition = { fadeOut(tween(150)) },
                popEnterTransition = { fadeIn(tween(200)) },
                popExitTransition = { fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { it / 4 } }
            ) {
                composable("pager") {
                    // Native pager for Auth ↔ Passwords
                    Box(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            beyondViewportPageCount = 1
                        ) { page ->
                            when (page) {
                                0 -> AuthScreen(
                                    onScanQr = { navController.navigate(Screen.ScanQr.route) },
                                    triggerAdd = addTriggerForTab == 0,
                                    onAddHandled = { addTriggerForTab = null }
                                )
                                1 -> PasswordScreen(
                                    triggerAdd = addTriggerForTab == 1,
                                    onAddHandled = { addTriggerForTab = null }
                                )
                            }
                        }

                        // Top right dynamic island
                        AnimatedVisibility(
                            visible = showNavBars,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(top = 16.dp, end = 16.dp),
                            enter = fadeIn() + slideInVertically { -it },
                            exit = fadeOut() + slideOutVertically { -it }
                        ) {
                            TopIslandBar(
                                currentTab = currentTab,
                                onAddClick = { addTriggerForTab = currentTab },
                                onSettingsClick = {
                                    navController.navigate(Screen.Settings.route)
                                }
                            )
                        }

                        // Floating bottom nav bar
                        AnimatedVisibility(
                            visible = showNavBars,
                            modifier = Modifier.align(Alignment.BottomCenter),
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut()
                        ) {
                            FloatingNavBar(
                                selectedTab = currentTab,
                                onTabSelected = { tab ->
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(tab)
                                    }
                                },
                                modifier = Modifier
                                    .padding(horizontal = 32.dp)
                                    .navigationBarsPadding()
                                    .padding(bottom = 12.dp)
                            )
                        }
                    }
                }

                composable(Screen.Settings.route) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onNavigateBackup = { navController.navigate(Screen.Backup.route) },
                        onNavigateRestore = { navController.navigate(Screen.Restore.route) },
                        onNavigateSyncPC = { navController.navigate(Screen.SyncPC.route) },
                        biometricHelper = biometricHelper,
                        totpRepository = totpRepository,
                        passwordRepository = passwordRepository
                    )
                }

                composable(Screen.ScanQr.route) {
                    ScanQrScreen(
                        onQrScanned = { navController.popBackStack() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.Backup.route) {
                    BackupScreen(onBack = { navController.popBackStack() })
                }

                composable(Screen.Restore.route) {
                    RestoreScreen(onBack = { navController.popBackStack() })
                }

                composable(Screen.SyncPC.route) {
                    com.oneauth.app.ui.sync.SyncScreen(onNavigateBack = { navController.popBackStack() })
                }
            }
        }
    }
}

private fun triggerBiometric(
    biometricHelper: BiometricHelper,
    activity: MainActivity,
    onAuthenticating: (Boolean) -> Unit,
    onSuccess: () -> Unit,
    onError: (Int, String) -> Unit
) {
    when (biometricHelper.checkBiometricStatus()) {
        BiometricStatus.AVAILABLE -> {
            onAuthenticating(true)
            biometricHelper.showBiometricPrompt(
                activity = activity,
                onSuccess = { onAuthenticating(false); onSuccess() },
                onError = { code, msg -> onError(code, msg) },
                onFailed = { onAuthenticating(false) }
            )
        }
        BiometricStatus.NO_BIOMETRIC_ENROLLED -> {
            onSuccess()
        }
        else -> onSuccess()
    }
}