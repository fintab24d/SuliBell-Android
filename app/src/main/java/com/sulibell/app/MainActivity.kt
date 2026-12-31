package com.sulibell.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.State
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sulibell.app.data.SuliBellThemeId
import com.sulibell.app.games.SuliBellPapirkosarBridge
import com.sulibell.app.ui.AdminUiState
import com.sulibell.app.ui.AdminViewModel
import com.sulibell.app.ui.LiveTickerState
import com.sulibell.app.ui.MainUiState
import com.sulibell.app.ui.MainViewModel
import com.sulibell.app.ui.components.SuliBellBackdrop
import com.sulibell.app.ui.components.SuliBellBottomNav
import com.sulibell.app.ui.components.SuliBellNavItem
import com.sulibell.app.ui.screens.AdminScreen
import com.sulibell.app.ui.screens.CommunityHubScreen
import com.sulibell.app.ui.screens.CountdownScreen
import com.sulibell.app.ui.screens.LeaderboardProfileScreen
import com.sulibell.app.ui.screens.ScheduleScreen
import com.sulibell.app.ui.screens.SettingsScreen
import com.sulibell.app.ui.theme.SuliBellTheme
import com.sulibell.game.papirkosar.ui.PapirkosarScreen

private val SULIBELL_NAV_ITEMS = listOf(
    SuliBellNavItem("Számláló", Icons.Rounded.Schedule),
    SuliBellNavItem("Órarend", Icons.Rounded.CalendarMonth),
    SuliBellNavItem("Zenegép", Icons.Rounded.MusicNote),
    SuliBellNavItem("Ranglista", Icons.Rounded.EmojiEvents),
    SuliBellNavItem("Opciók", Icons.Rounded.Tune)
)

private val SULIBELL_ADMIN_NAV_ITEM = SuliBellNavItem("Admin", Icons.Rounded.AdminPanelSettings)

private val STAFF_ROLE_IDS = setOf("owner", "admin", "moderator", "dj", "teacher")

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val adminViewModel: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        adminViewModel.onGlobalRefreshNeeded = { viewModel.refreshAll(initial = false) }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val tickerState = viewModel.tickerState.collectAsStateWithLifecycle()
            val adminState by adminViewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            val isLight = state.effectiveThemeId == SuliBellThemeId.LIGHT ||
                state.effectiveThemeId == SuliBellThemeId.CHRISTMAS_LIGHT

            LaunchedEffect(isLight) {
                runCatching {
                    enableEdgeToEdge(
                        statusBarStyle = if (isLight) {
                            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        },
                        navigationBarStyle = if (isLight) {
                            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        }
                    )
                }
            }

            LaunchedEffect(Unit) {
                viewModel.bellHapticEvents.collect {
                    triggerBellHaptic(context)
                }
            }

            SuliBellTheme(themeId = state.effectiveThemeId) {
                SuliBellRootScreen(
                    state = state,
                    tickerState = tickerState,
                    adminState = adminState,
                    viewModel = viewModel,
                    adminViewModel = adminViewModel
                )
            }
        }
    }

    private fun triggerBellHaptic(context: Context) {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0L, 120L, 80L, 180L), -1)
        )
    }
}

@Composable
private fun SuliBellRootScreen(
    state: MainUiState,
    tickerState: State<LiveTickerState>,
    adminState: AdminUiState,
    viewModel: MainViewModel,
    adminViewModel: AdminViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var communitySubTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var adminTabUnlocked by rememberSaveable { mutableStateOf(false) }
    var activeGame by rememberSaveable { mutableStateOf<String?>(null) }
    var lastResumeSyncMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val hasStaffRole = state.session.roles.any { STAFF_ROLE_IDS.contains(it.lowercase()) }
    val showAdminTab = adminState.isAuthenticated || adminTabUnlocked || hasStaffRole
    val navItems = if (showAdminTab) SULIBELL_NAV_ITEMS + SULIBELL_ADMIN_NAV_ITEM else SULIBELL_NAV_ITEMS

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = System.currentTimeMillis()
                if (now - lastResumeSyncMs >= 15_000L) {
                    lastResumeSyncMs = now
                    viewModel.refreshAll(initial = false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
        } else {
            viewModel.setNotificationsEnabled(false)
            viewModel.setOngoingNotificationEnabled(false)
            viewModel.setMuteReminderEnabled(false)
        }
        pendingNotificationAction = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                action()
            } else {
                pendingNotificationAction = action
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    if (activeGame == "papirkosar") {
        val activity = remember(context) { context.findActivity() }
        val papirkosarBridge = remember(context) { SuliBellPapirkosarBridge(context.applicationContext) }
        DisposableEffect(activity) {
            val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            onDispose {
                activity?.requestedOrientation = prevOrientation
            }
        }
        PapirkosarScreen(
            bridge = papirkosarBridge,
            onExit = { activeGame = null },
        )
        return
    }

    SuliBellBackdrop(
        phase = state.snapshot.phase,
        showSnow = state.effectiveThemeId.isHoliday && state.prefs.snowEffectEnabled
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            bottomBar = {
                SuliBellBottomNav(
                    items = navItems,
                    selectedIndex = selectedTabIndex,
                    onSelect = { selectedTabIndex = it }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTabIndex) {
                    0 -> CountdownScreen(
                        state = state,
                        tickerState = tickerState,
                        onRefresh = { viewModel.refreshAll(initial = false) },
                        onVotePoll = viewModel::voteOnPoll,
                        onSendVibe = viewModel::sendVibe,
                        onOpenAdventDoor = viewModel::openAdventDoor,
                        onApplyTheme = viewModel::setTheme,
                        onResetScheduleOverride = { viewModel.setScheduleOverrideMode("auto") },
                        onOpenCommunityTab = { subTab ->
                            communitySubTabIndex = subTab
                            selectedTabIndex = 2
                        }
                    )

                    1 -> ScheduleScreen(
                        state = state,
                        tickerState = tickerState,
                        onSavePersonalLesson = viewModel::savePersonalLesson,
                        onSavePersonalDaySchedule = viewModel::savePersonalDaySchedule,
                        onSelectScheduleMode = viewModel::setScheduleOverrideMode,
                        onSaveCustomSchedule = viewModel::setCustomScheduleConfig
                    )

                    2 -> CommunityHubScreen(
                        state = state,
                        tickerState = tickerState,
                        selectedSubTab = communitySubTabIndex,
                        onSelectSubTab = { communitySubTabIndex = it },
                        onRefresh = { viewModel.refreshAll(initial = false) },
                        onVotePoll = viewModel::voteOnPoll,
                        onSendVibe = viewModel::sendVibe,
                        onPreviewYouTubeTitle = viewModel::previewYouTubeTitle,
                        onSubmitSong = viewModel::submitSongWish,
                        onClearJukeboxFeedback = viewModel::clearJukeboxFeedback,
                        onRunDjAction = viewModel::runDjAction,
                        onOpenAdventDoor = viewModel::openAdventDoor,
                        onApplyTheme = viewModel::setTheme,
                        onAskAi = viewModel::askAi,
                        onSendFeedback = viewModel::sendFeedback
                    )

                    3 -> LeaderboardProfileScreen(
                        state = state,
                        tickerState = tickerState,
                        onLoginWithPin = viewModel::loginWithPin,
                        onRegisterProfile = viewModel::registerOrSaveProfile,
                        onVerifyTwoFa = viewModel::verifyTwoFaCode,
                        onCancelTwoFa = viewModel::cancelTwoFa,
                        onResendTwoFa = viewModel::resendTwoFa,
                        onRequestPinReset = viewModel::requestPinReset,
                        onRedeemVipCode = viewModel::redeemVipCode,
                        onLogout = viewModel::logout,
                        onOpenPapirkosar = { activeGame = "papirkosar" }
                    )

                    4 -> SettingsScreen(
                        state = state,
                        tickerState = tickerState,
                        onToggleNotifications = { wantEnable ->
                            if (!wantEnable) viewModel.setNotificationsEnabled(false)
                            else runWithNotificationPermission { viewModel.setNotificationsEnabled(true) }
                        },
                        onSelectLeadMinutes = viewModel::setLeadMinutes,
                        onSelectAlertMode = viewModel::setAlertMode,
                        onToggleInAppHaptics = viewModel::setInAppBellHaptics,
                        onToggleOngoingNotification = { wantEnable ->
                            if (!wantEnable) viewModel.setOngoingNotificationEnabled(false)
                            else runWithNotificationPermission { viewModel.setOngoingNotificationEnabled(true) }
                        },
                        onToggleMuteReminder = { wantEnable ->
                            if (!wantEnable) viewModel.setMuteReminderEnabled(false)
                            else runWithNotificationPermission { viewModel.setMuteReminderEnabled(true) }
                        },
                        onSelectMuteReminderLeadMinutes = viewModel::setMuteReminderLeadMinutes,
                        onSelectTheme = viewModel::setTheme,
                        onToggleHolidayAutoTheme = viewModel::setHolidayAutoTheme,
                        onToggleSnowEffect = viewModel::setSnowEffectEnabled,
                        onToggleSantaFrame = viewModel::setSantaFrameEnabled,
                        onSendTestNotification = viewModel::sendTestNotification,
                        onSyncNow = { viewModel.refreshAll(initial = false) },
                        onOpenAdmin = {
                            adminTabUnlocked = true
                            selectedTabIndex = 5
                        }
                    )

                    5 -> AdminScreen(
                        appState = state,
                        tickerState = tickerState,
                        adminState = adminState,
                        adminViewModel = adminViewModel
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
