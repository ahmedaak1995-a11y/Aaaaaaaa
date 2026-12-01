package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.SpiritualAudioManager
import com.example.data.local.LocalRoomSabhahRepository
import com.example.data.local.SabhahDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.model.SessionMode
import com.example.data.remote.BasimKarbalaeiYouTubeRepository
import com.example.data.remote.FirestoreSabhahRepository
import com.example.ui.components.DynamicSpiritualBackground
import com.example.ui.components.ExpandedQasidaPlayerOverlay
import com.example.ui.components.MiniQasidaPlayerBar
import com.example.ui.components.PersistentYouTubeWebViewHost
import com.example.ui.effects.ProvideDeviceTilt
import com.example.ui.screens.DevotionalActsScreen
import com.example.ui.screens.EntranceAuthScreen
import com.example.ui.screens.JournalStatsScreen
import com.example.ui.screens.QasidasScreen
import com.example.ui.screens.SettingsRemindersScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.theme.AlSabhahTheme
import com.example.ui.theme.FerozaBright
import com.example.ui.theme.FerozaPrimary
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.SanctuaryDeep
import com.example.ui.theme.ShrineGoldBright
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.viewmodel.QasidasViewModel
import com.example.ui.viewmodel.SabhahEvent
import com.example.ui.viewmodel.SabhahViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class SabhahTab(
    val arabicLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TASBIH("المسبحة", Icons.Filled.TouchApp, Icons.Outlined.TouchApp, "tab_tasbih"),
    ACTS("الأعمال", Icons.Filled.FormatListBulleted, Icons.Outlined.FormatListBulleted, "tab_acts"),
    QASIDAS("القصائد", Icons.Filled.QueueMusic, Icons.Outlined.QueueMusic, "tab_qasidas"),
    JOURNAL("السجل", Icons.Filled.BarChart, Icons.Outlined.BarChart, "tab_journal"),
    SETTINGS("التذكير", Icons.Filled.Notifications, Icons.Outlined.Notifications, "tab_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AlSabhahTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ProvideDeviceTilt {
                        AppContent()
                    }
                }
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { UserPreferencesStore(context.applicationContext) }
    val visualPrefs by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = null)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val audioManager = remember(context) { SpiritualAudioManager(context.applicationContext) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, audioManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> audioManager.onAppForeground()
                Lifecycle.Event.ON_PAUSE -> audioManager.onAppBackground()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioManager.release()
        }
    }

    val isGuestActive = visualPrefs?.isGuestMode == true
    val activeUser = currentUser

    if (activeUser == null && !isGuestActive) {
        EntranceAuthScreen(
            onGoogleAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                scope.launch { prefsStore.setGuestMode(false) }
            },
            onEnterAsGuest = {
                scope.launch { prefsStore.setGuestMode(true) }
            },
            attemptAutoSignInOnStart = visualPrefs != null && !isGuestActive
        )
    } else {
        val sessionMode = if (activeUser != null) {
            SessionMode.Authenticated(
                uid = activeUser.uid,
                displayName = activeUser.displayName?.takeIf { it.isNotBlank() } ?: "مؤمن السبحة",
                email = activeUser.email
            )
        } else {
            SessionMode.Guest
        }

        val sessionKey = when (sessionMode) {
            is SessionMode.Authenticated -> "auth_${sessionMode.uid}"
            SessionMode.Guest -> "guest_local"
        }

        key(sessionKey) {
            SabhahAuthenticatedShell(
                sessionKey = sessionKey,
                sessionMode = sessionMode,
                prefsStore = prefsStore,
                audioManager = audioManager,
                onSwitchToAuth = {
                    scope.launch { prefsStore.setGuestMode(false) }
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
    }
}

@Composable
private fun SabhahAuthenticatedShell(
    sessionKey: String,
    sessionMode: SessionMode,
    prefsStore: UserPreferencesStore,
    audioManager: SpiritualAudioManager,
    onSwitchToAuth: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableStateOf(SabhahTab.TASBIH) }
    var cycleBannerText by remember { mutableStateOf<String?>(null) }

    val viewModel: SabhahViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = when (sessionMode) {
                    is SessionMode.Authenticated -> {
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        FirestoreSabhahRepository(db)
                    }
                    SessionMode.Guest -> {
                        val dao = SabhahDatabase.getInstance(app).guestSabhahDao()
                        LocalRoomSabhahRepository(dao)
                    }
                }
                val displayName = when (sessionMode) {
                    is SessionMode.Authenticated -> sessionMode.displayName
                    SessionMode.Guest -> "ضيف الرحمن"
                }
                SabhahViewModel(
                    repository = repo,
                    prefsStore = prefsStore,
                    audioManager = audioManager,
                    sessionDisplayName = displayName
                )
            }
        }
    )

    val qasidasViewModel: QasidasViewModel = viewModel(
        key = "qasidas_$sessionKey",
        factory = viewModelFactory {
            initializer {
                QasidasViewModel(
                    repository = BasimKarbalaeiYouTubeRepository(),
                    prefsStore = prefsStore,
                    onStartQasidaPlayback = {
                        viewModel.toggleAmbientAudio(false)
                    }
                )
            }
        }
    )

    val qasidaState by qasidasViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SabhahEvent.CycleCompleted -> {
                    cycleBannerText = "تقبل الله أعمالكم • أتممت دورة (${event.dhikrTitle})"
                    delay(3200L)
                    cycleBannerText = null
                }
                is SabhahEvent.Message -> {
                    snackbarHostState.showSnackbar(event.text)
                }
            }
        }
    }

    when {
        qasidaState.isPlayerExpanded -> {
            BackHandler { qasidasViewModel.setPlayerExpanded(false) }
        }
        selectedTab == SabhahTab.QASIDAS && qasidaState.selectedPlaylist != null -> {
            BackHandler { qasidasViewModel.clearSelectedPlaylist() }
        }
        selectedTab != SabhahTab.TASBIH -> {
            BackHandler { selectedTab = SabhahTab.TASBIH }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val bgIndex = (uiState as? UiState.Success)?.data?.visualPrefs?.selectedBackgroundIndex ?: 0
    val autoRotate = (uiState as? UiState.Success)?.data?.visualPrefs?.autoRotateBackgrounds ?: true

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        DynamicSpiritualBackground(
            selectedIndex = bgIndex,
            autoRotate = autoRotate,
            onAutoAdvance = { nextIdx -> viewModel.setSelectedBackgroundIndex(nextIdx) },
            modifier = Modifier.fillMaxSize()
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = Color(0xCC08171F),
                        contentColor = TextPrimaryLight,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    ) {
                        SabhahTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.arabicLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.arabicLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = FerozaBright,
                                    selectedTextColor = ShrineGoldBright,
                                    indicatorColor = FerozaPrimary.copy(alpha = 0.22f),
                                    unselectedIconColor = TextMutedLight,
                                    unselectedTextColor = TextMutedLight
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = Color(0xCC08171F),
                        contentColor = TextPrimaryLight,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        SabhahTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.arabicLabel
                                    )
                                },
                                label = { Text(tab.arabicLabel, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = FerozaBright,
                                    selectedTextColor = ShrineGoldBright,
                                    indicatorColor = FerozaPrimary.copy(alpha = 0.22f),
                                    unselectedIconColor = TextMutedLight,
                                    unselectedTextColor = TextMutedLight
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = FerozaPrimary)
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LiquidGlassCard {
                                    androidx.compose.foundation.layout.Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimaryLight
                                        )
                                        Button(
                                            onClick = onSwitchToAuth,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = FerozaPrimary,
                                                contentColor = SanctuaryDeep
                                            ),
                                            modifier = Modifier.padding(top = 12.dp)
                                        ) {
                                            Text("إعادة المحاولة")
                                        }
                                    }
                                }
                            }
                        }
                        is UiState.Success -> {
                            val data = state.data
                            when (selectedTab) {
                                SabhahTab.TASBIH -> TasbihScreen(
                                    state = data,
                                    cycleBannerText = cycleBannerText,
                                    onTapBead = viewModel::onBeadTapped,
                                    onSpeakDhikr = viewModel::speakActiveDhikr,
                                    onSelectDhikr = viewModel::selectActiveDhikr,
                                    onResetCycle = viewModel::resetCurrentCycle,
                                    onToggleSoundProfile = viewModel::updateSoundProfile,
                                    onToggleAmbient = viewModel::toggleAmbientAudio,
                                    onCycleBackground = {
                                        viewModel.cycleNextBackground(data.visualPrefs.selectedBackgroundIndex)
                                    }
                                )
                                SabhahTab.ACTS -> DevotionalActsScreen(
                                    items = data.dhikrItems,
                                    activeDhikrId = data.activeDhikr?.id,
                                    onSelectForTasbih = { id ->
                                        viewModel.selectActiveDhikr(id)
                                        selectedTab = SabhahTab.TASBIH
                                    },
                                    onAddCustomDhikr = { title, subtitle, category, target ->
                                        viewModel.addCustomDhikr(
                                            title = title,
                                            subtitle = subtitle,
                                            category = category,
                                            targetCount = target,
                                            currentItemsCount = data.dhikrItems.size
                                        )
                                        selectedTab = SabhahTab.TASBIH
                                    },
                                    onDeleteCustomDhikr = viewModel::deleteCustomDhikr
                                )
                                SabhahTab.QASIDAS -> QasidasScreen(
                                    state = qasidaState,
                                    onSelectFilter = qasidasViewModel::setFilterMode,
                                    onSearchQueryChange = qasidasViewModel::updateSearchQuery,
                                    onRemoteSearch = qasidasViewModel::searchOfficialChannelRemote,
                                    onRefreshChannel = qasidasViewModel::loadInitialChannelCatalog,
                                    onLoadMore = qasidasViewModel::loadMoreVideos,
                                    onSelectPlaylist = qasidasViewModel::openPlaylist,
                                    onBackFromPlaylist = qasidasViewModel::clearSelectedPlaylist,
                                    onPlayQasida = { video ->
                                        qasidasViewModel.playQasida(video, expandPlayer = true)
                                    },
                                    onToggleFavorite = qasidasViewModel::toggleFavorite
                                )
                                SabhahTab.JOURNAL -> JournalStatsScreen(
                                    state = data,
                                    onUpdateDailyGoal = viewModel::updateDailyGoal
                                )
                                SabhahTab.SETTINGS -> SettingsRemindersScreen(
                                    state = data,
                                    sessionMode = sessionMode,
                                    onUpdateSoundProfile = viewModel::updateSoundProfile,
                                    onToggleAmbient = viewModel::toggleAmbientAudio,
                                    onSelectAmbientSoundscape = viewModel::setAmbientSoundscape,
                                    onChangeAmbientVolume = viewModel::setAmbientVolume,
                                    onToggleSpokenCompletion = viewModel::setSpokenCompletionEnabled,
                                    onUpdateReminder = viewModel::updateReminderSettings,
                                    onToggleAutoRotateBg = viewModel::setAutoRotateBackgrounds,
                                    onSelectBgIndex = viewModel::setSelectedBackgroundIndex,
                                    onSelectBeadMaterial = viewModel::setBeadMaterial,
                                    onGoogleLinkedFromGuest = {
                                        scope.launch { prefsStore.setGuestMode(false) }
                                    },
                                    onSignedOut = {
                                        viewModel.toggleAmbientAudio(false)
                                        qasidasViewModel.stopAndDismissPlayer()
                                        onSwitchToAuth()
                                    },
                                    onFeedbackMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }
                    }

                    // Persistent Floating Mini-Player when minimized so Qasida plays uninterrupted across Tasbih & other tabs
                    val activeQasida = qasidaState.currentQasida
                    if (activeQasida != null && !qasidaState.isPlayerExpanded) {
                        MiniQasidaPlayerBar(
                            state = qasidaState,
                            onExpand = { qasidasViewModel.setPlayerExpanded(true) },
                            onTogglePlayPause = qasidasViewModel::togglePlayPause,
                            onNext = qasidasViewModel::playNextQasida,
                            onDismiss = qasidasViewModel::stopAndDismissPlayer,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }

                    // Keep the YouTube WebView mounted continuously while a Qasida is active so switching tabs never drops audio
                    if (activeQasida != null) {
                        val isFav = qasidaState.favorites.any { it.videoId == activeQasida.videoId }
                        ExpandedQasidaPlayerOverlay(
                            isExpanded = qasidaState.isPlayerExpanded,
                            state = qasidaState,
                            isFavorite = isFav,
                            webViewSlot = { webMod ->
                                PersistentYouTubeWebViewHost(
                                    videoId = activeQasida.videoId,
                                    command = qasidaState.playerCommand,
                                    onStateChanged = qasidasViewModel::onWebPlayerStateChanged,
                                    onProgressChanged = qasidasViewModel::onWebPlayerProgress,
                                    onError = qasidasViewModel::onWebPlayerError,
                                    modifier = webMod
                                )
                            },
                            onTogglePlayPause = qasidasViewModel::togglePlayPause,
                            onNext = qasidasViewModel::playNextQasida,
                            onPrevious = qasidasViewModel::playPreviousQasida,
                            onSeek = qasidasViewModel::seekTo,
                            onToggleFavorite = qasidasViewModel::toggleFavorite,
                            onToggleRepeatOne = qasidasViewModel::toggleRepeatOne,
                            onCollapseToTasbih = {
                                qasidasViewModel.setPlayerExpanded(false)
                                selectedTab = SabhahTab.TASBIH
                            },
                            onCollapse = { qasidasViewModel.setPlayerExpanded(false) },
                            onRetryNoCookie = qasidasViewModel::reloadWithNoCookieEmbed,
                            onDismiss = qasidasViewModel::stopAndDismissPlayer
                        )
                    }
                }
            }
        }
    }
}
