package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.attemptAutoSignIn
import com.example.data.firebase.MistriRepository
import com.example.data.local.PreferencesStore
import com.example.data.model.DemoCatalog
import com.example.data.model.UiState
import com.example.data.model.WorkerProfile
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.stringsFor
import com.example.ui.MistriViewModel
import com.example.ui.SnackbarEvent
import com.example.ui.components.AreaSelectorSheet
import com.example.ui.components.FloatingBottomBar
import com.example.ui.components.FloatingNavItem
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.SignInPromptSheet
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AuthWelcomeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.WorkerDetailScreen
import com.example.ui.screens.WorkerFormScreen
import com.example.ui.screens.WorkersListScreen
import com.example.ui.theme.MistriBhaiTheme
import com.example.ui.theme.MistriMotion
import com.example.util.AppNotificationHelper
import com.example.util.ContactIntents
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private enum class MainTab { HOME, WORKERS, ACCOUNT }

private class Last<T>(var value: T?)

@Composable
private fun <T> keepLast(value: T?): T? {
    val last = remember { Last(value) }
    if (value != null) last.value = value
    return last.value
}

private data class FormTarget(val existing: WorkerProfile?)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        setContent {
            MistriBhaiRoot()
        }
    }
}

@Composable
private fun MistriBhaiRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefs = remember(context) { PreferencesStore(context.applicationContext) }
    val repository = remember(context) { MistriRepository(context.applicationContext) }

    val language by prefs.language.collectAsStateWithLifecycle(initialValue = AppLanguage.BN)
    val onboardingDone by remember(prefs) {
        prefs.onboardingDone.map<Boolean, Boolean?> { it }
    }.collectAsStateWithLifecycle(initialValue = null)

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var isDemoMode by remember { mutableStateOf(false) }
    // Once a user enters the app (or completes onboarding/signs in), Logout NEVER sends them back to Welcome
    var hasEnteredApp by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    // Hoisted above vmKey so signing in or out NEVER resets the active tab or scroll positions!
    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    val homeListState = rememberLazyListState()
    val workersListState = rememberLazyListState()
    val accountListState = rememberLazyListState()

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isDemoMode = false
                hasEnteredApp = true
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Keep onboarding permanently marked done for any user who signs in
    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            prefs.setOnboardingDone(true)
        }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                isDemoMode = false
                hasEnteredApp = true
            },
            onUnauthenticated = {}
        )
    }

    MistriBhaiTheme(language = language) {
        val user = currentUser
        val showWelcome = user == null && !isDemoMode && !hasEnteredApp && onboardingDone == false

        when {
            onboardingDone == null && user == null && !hasEnteredApp -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            }

            showWelcome -> {
                CompositionLocalProvider(LocalAppLanguage provides language) {
                    AuthWelcomeScreen(
                        language = language,
                        startAtAuthStep = false,
                        onSelectLanguage = { selected ->
                            scope.launch { prefs.setLanguage(selected) }
                        },
                        onToggleLanguage = {
                            val next = if (language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
                            scope.launch { prefs.setLanguage(next) }
                        },
                        onOnboardingCompleted = {
                            scope.launch { prefs.setOnboardingDone(true) }
                        },
                        onExploreDemo = {
                            hasEnteredApp = true
                            currentTab = MainTab.HOME
                            isDemoMode = true
                        },
                        onAuthSuccess = {
                            hasEnteredApp = true
                            // Coming from initial onboarding auth screen -> open Profile tab
                            currentTab = MainTab.ACCOUNT
                            scope.launch { prefs.setOnboardingDone(true) }
                            currentUser = Firebase.auth.currentUser
                            isDemoMode = false
                        }
                    )
                }
            }

            else -> {
                // Returning signed-out users land immediately on ACCOUNT (Profile login tab) with zero flash of HOME.
                // Once entered, switching tabs or logging in/out from ANY tab preserves the exact tab they were on!
                val initialReturningSignedOut =
                    onboardingDone == true && user == null && !isDemoMode && !hasEnteredApp
                val resolvedTab = if (initialReturningSignedOut) MainTab.ACCOUNT else currentTab
                LaunchedEffect(initialReturningSignedOut) {
                    if (initialReturningSignedOut) {
                        currentTab = MainTab.ACCOUNT
                        hasEnteredApp = true
                    }
                }

                val vmKey = when {
                    user != null -> user.uid
                    isDemoMode -> "demo_preview_session"
                    else -> "signed_out_session"
                }
                key(vmKey) {
                    val viewModel: MistriViewModel = viewModel(
                        key = vmKey,
                        factory = viewModelFactory {
                            initializer {
                                MistriViewModel(
                                    currentUserId = user?.uid,
                                    isDemoMode = user == null && isDemoMode,
                                    repository = repository,
                                    prefs = prefs
                                )
                            }
                        }
                    )
                    MistriBhaiAppShell(
                        currentUser = user,
                        isDemoMode = user == null && isDemoMode,
                        currentTab = resolvedTab,
                        onSelectTab = { currentTab = it },
                        homeListState = homeListState,
                        workersListState = workersListState,
                        accountListState = accountListState,
                        viewModel = viewModel,
                        onExploreDemo = {
                            hasEnteredApp = true
                            isDemoMode = true
                            currentTab = MainTab.HOME
                        },
                        onAuthSuccess = {
                            // Keep currentTab unchanged so user stays on the EXACT tab where they logged in!
                            hasEnteredApp = true
                            scope.launch { prefs.setOnboardingDone(true) }
                            currentUser = Firebase.auth.currentUser
                            isDemoMode = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MistriBhaiAppShell(
    currentUser: FirebaseUser?,
    isDemoMode: Boolean,
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    homeListState: LazyListState,
    workersListState: LazyListState,
    accountListState: LazyListState,
    viewModel: MistriViewModel,
    onExploreDemo: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val language by viewModel.language.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val workersState by viewModel.workersState.collectAsStateWithLifecycle()
    val filteredWorkersState by viewModel.filteredWorkers.collectAsStateWithLifecycle()
    val hasMoreWorkers by viewModel.hasMoreWorkers.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val myWorkerState by viewModel.myWorkerState.collectAsStateWithLifecycle()
    val pendingAdminState by viewModel.pendingAdminWorkersState.collectAsStateWithLifecycle()
    val adminFeedbackState by viewModel.adminFeedbackState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val selectedReviewsState by viewModel.selectedWorkerReviews.collectAsStateWithLifecycle()
    val userDisplayName by viewModel.userDisplayName.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var activeDetailWorker by remember { mutableStateOf<WorkerProfile?>(null) }
    var openAvatarKey by remember { mutableStateOf<String?>(null) }
    var showFormForWorker by remember { mutableStateOf<WorkerProfile?>(null) }
    var isCreatingNewWorker by remember { mutableStateOf(false) }
    var showAreaSheet by remember { mutableStateOf(false) }
    var showSignInSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showDemoBanner by remember(isDemoMode) { mutableStateOf(true) }

    // Seed notification channel once; baseline-track IDs so existing records never spam on startup.
    LaunchedEffect(Unit) {
        AppNotificationHelper.ensureChannel(context)
    }
    var seenNotificationIds by remember { mutableStateOf<Set<String>?>(null) }
    var seenAreaWorkerIds by remember(filter.areaId) { mutableStateOf<Set<String>?>(null) }
    var seenPendingAdminIds by remember { mutableStateOf<Set<String>?>(null) }

    val s = stringsFor(language)

    // Real system notification when a NEW unread Firestore notification arrives for this user (mistri or seeker)
    LaunchedEffect(notificationsState, notificationsEnabled, language) {
        val list = (notificationsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val ids = list.map { it.id }.toSet()
        val previous = seenNotificationIds
        if (previous == null) {
            seenNotificationIds = ids
            return@LaunchedEffect
        }
        val newUnread = list.filter { it.id !in previous && !it.read }
        seenNotificationIds = previous + ids
        if (notificationsEnabled) {
            newUnread.take(3).forEach { notif ->
                AppNotificationHelper.showLocalNotification(
                    context = context,
                    notificationId = notif.id.hashCode(),
                    title = notif.title(language),
                    body = notif.body(language)
                )
            }
        }
    }

    // Real system notification for mistri seekers when a new approved worker joins their selected area
    LaunchedEffect(workersState, filter.areaId, notificationsEnabled, isDemoMode, language) {
        if (isDemoMode || currentUser == null) return@LaunchedEffect
        val allApproved = (workersState as? UiState.Success)?.data ?: return@LaunchedEffect
        val scoped = filter.areaId?.let { area -> allApproved.filter { it.areaId == area } } ?: allApproved
        val ids = scoped.map { it.id }.toSet()
        val previous = seenAreaWorkerIds
        if (previous == null) {
            seenAreaWorkerIds = ids
            return@LaunchedEffect
        }
        val added = scoped.filter { it.id !in previous && it.ownerUid != currentUser.uid }
        seenAreaWorkerIds = previous + ids
        if (notificationsEnabled && added.isNotEmpty()) {
            val worker = added.first()
            AppNotificationHelper.showLocalNotification(
                context = context,
                notificationId = ("w_${worker.id}").hashCode(),
                title = s.notifNewWorkerTitle,
                body = s.notifNewWorkerBody(worker.name)
            )
        }
    }

    // Real system notification for admin when a new worker profile awaits approval
    LaunchedEffect(pendingAdminState, viewModel.isAdmin, notificationsEnabled, language) {
        if (!viewModel.isAdmin) return@LaunchedEffect
        val list = (pendingAdminState as? UiState.Success)?.data ?: return@LaunchedEffect
        val ids = list.map { it.id }.toSet()
        val previous = seenPendingAdminIds
        if (previous == null) {
            seenPendingAdminIds = ids
            return@LaunchedEffect
        }
        val added = list.filter { it.id !in previous }
        seenPendingAdminIds = previous + ids
        if (notificationsEnabled && added.isNotEmpty()) {
            val worker = added.first()
            AppNotificationHelper.showLocalNotification(
                context = context,
                notificationId = ("adm_${worker.id}").hashCode(),
                title = s.notifPendingAdminTitle,
                body = s.notifPendingAdminBody(worker.name)
            )
        }
    }

    // Stagger warming inactive tabs one at a time after initial data arrives so startup stays crisp.
    // A tab the user taps mounts immediately, and once mounted a tab is never removed.
    var homeTabMounted by remember { mutableStateOf(currentTab == MainTab.HOME) }
    var workersTabMounted by remember { mutableStateOf(currentTab == MainTab.WORKERS) }
    var accountTabMounted by remember { mutableStateOf(currentTab == MainTab.ACCOUNT) }

    LaunchedEffect(currentTab) {
        when (currentTab) {
            MainTab.HOME -> homeTabMounted = true
            MainTab.WORKERS -> workersTabMounted = true
            MainTab.ACCOUNT -> accountTabMounted = true
        }
    }

    val initialDataReady = workersState !is UiState.Loading
    LaunchedEffect(initialDataReady) {
        if (!initialDataReady) return@LaunchedEffect
        val order = listOf(MainTab.WORKERS, MainTab.ACCOUNT, MainTab.HOME)
        for (tab in order) {
            val alreadyMounted = when (tab) {
                MainTab.HOME -> homeTabMounted
                MainTab.WORKERS -> workersTabMounted
                MainTab.ACCOUNT -> accountTabMounted
            }
            if (!alreadyMounted) {
                delay(320L)
                when (tab) {
                    MainTab.HOME -> homeTabMounted = true
                    MainTab.WORKERS -> workersTabMounted = true
                    MainTab.ACCOUNT -> accountTabMounted = true
                }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { event ->
            val msg = when (event) {
                is SnackbarEvent.Info -> event.message
                is SnackbarEvent.Error -> event.message
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val syncedDetailWorker = remember(activeDetailWorker, workersState) {
        val current = activeDetailWorker ?: return@remember null
        val list = (workersState as? UiState.Success)?.data
        list?.firstOrNull { it.id == current.id } ?: current
    }
    val shownWorker = keepLast(syncedDetailWorker)
    val shownReviewsState = keepLast(
        if (syncedDetailWorker != null) selectedReviewsState else null
    ) ?: UiState.Success(emptyList())
    val shownAvatarKey = keepLast(
        if (syncedDetailWorker != null) openAvatarKey else null
    )
    val formOpen = isCreatingNewWorker || showFormForWorker != null
    val shownForm = keepLast(if (formOpen) FormTarget(showFormForWorker) else null)

    // Back from Workers or Account returns to Home first before exiting the app.
    BackHandler(enabled = currentTab != MainTab.HOME && syncedDetailWorker == null && !formOpen) {
        onSelectTab(MainTab.HOME)
    }

    val handleCall: (WorkerProfile) -> Unit = remember(isDemoMode, language, context, scope) {
        { worker ->
            if (isDemoMode || DemoCatalog.isDemoWorker(worker.id)) {
                scope.launch { snackbarHostState.showSnackbar(s.demoCallBlocked) }
            } else if (!ContactIntents.dialWorker(context, worker.phone)) {
                scope.launch { snackbarHostState.showSnackbar(s.noPhoneApp) }
            }
        }
    }

    val handleWhatsApp: (WorkerProfile) -> Unit = remember(isDemoMode, language, context, scope) {
        { worker ->
            if (isDemoMode || DemoCatalog.isDemoWorker(worker.id)) {
                scope.launch { snackbarHostState.showSnackbar(s.demoCallBlocked) }
            } else {
                val number = worker.whatsapp?.takeIf { it.isNotBlank() } ?: worker.phone
                val greeting = if (language == AppLanguage.BN) {
                    "আসসালামু আলাইকুম ${worker.name}, মিস্ত্রি ভাই অ্যাপ থেকে আপনার সাথে যোগাযোগ করছি।"
                } else {
                    "Assalamu Alaikum ${worker.name}, reaching out from the Mistri Bhai app."
                }
                if (!ContactIntents.openWhatsApp(context, number, greeting)) {
                    scope.launch { snackbarHostState.showSnackbar(s.whatsappMissing) }
                }
            }
        }
    }

    val handleJoinAsWorker: () -> Unit = remember(currentUser, myWorkerState) {
        {
            if (currentUser == null) {
                showSignInSheet = true
            } else {
                val myWorker = (myWorkerState as? UiState.Success)?.data
                if (myWorker == null) {
                    isCreatingNewWorker = true
                } else {
                    onSelectTab(MainTab.ACCOUNT)
                }
            }
        }
    }

    // Single critically-damped iOS-feel spring shared by the tab stack AND the floating bottom bar.
    // Kept as State<Float> (no `by`) and read strictly inside graphicsLayer{} so there is:
    // - ZERO 1-frame snap/flicker (no LaunchedEffect snapTo delay)
    // - ZERO recompositions per animation frame
    // - 100% lockstep motion between the page slide and the bottom pill capsule
    val tabOffset = animateFloatAsState(
        targetValue = currentTab.ordinal.toFloat(),
        animationSpec = MistriMotion.TabSpring,
        label = "ios_tab_offset"
    )
    val tabOffsetProvider: () -> Float = remember(tabOffset) { { tabOffset.value } }

    CompositionLocalProvider(LocalAppLanguage provides language) {
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Layer 1: Permanently warm Main Tab Shell (zero recreation on tab switch!)
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                val floatingNavItems = remember(currentTab, language) {
                    listOf(
                        FloatingNavItem(
                            id = "home",
                            label = s.navHome,
                            selectedIcon = Icons.Rounded.Home,
                            unselectedIcon = Icons.Outlined.Home,
                            selected = currentTab == MainTab.HOME,
                            testTag = "nav_home_tab",
                            onClick = { onSelectTab(MainTab.HOME) }
                        ),
                        FloatingNavItem(
                            id = "workers",
                            label = s.navWorkers,
                            selectedIcon = Icons.Rounded.Handyman,
                            unselectedIcon = Icons.Outlined.Handyman,
                            selected = currentTab == MainTab.WORKERS,
                            testTag = "nav_workers_tab",
                            onClick = { onSelectTab(MainTab.WORKERS) }
                        ),
                        FloatingNavItem(
                            id = "account",
                            label = s.navAccount,
                            selectedIcon = Icons.Rounded.Person,
                            unselectedIcon = Icons.Outlined.Person,
                            selected = currentTab == MainTab.ACCOUNT,
                            testTag = "nav_account_tab",
                            onClick = { onSelectTab(MainTab.ACCOUNT) }
                        )
                    )
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        Box(
                            modifier = Modifier.padding(
                                bottom = if (useRail) 12.dp else 88.dp
                            )
                        ) {
                            SnackbarHost(snackbarHostState)
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    floatingNavItems.forEach { item ->
                                        NavigationRailItem(
                                            selected = item.selected,
                                            onClick = item.onClick,
                                            icon = {
                                                Icon(
                                                    if (item.selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            },
                                            label = { Text(item.label) }
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AnimatedVisibility(
                                    visible = isDemoMode && showDemoBanner,
                                    enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                                ) {
                                    DemoModeBanner(
                                        text = s.demoModeBanner,
                                        badge = s.demoBadgeShort,
                                        signInText = s.signInShort,
                                        onSignIn = { showSignInSheet = true },
                                        onDismiss = { showDemoBanner = false },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 680.dp)
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }

                                val contentModifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                                    .fillMaxSize()

                                // Persistent GPU-layered tab stack: zero measure/layout/recompose jank!
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clipToBounds()
                                ) {
                                    if (homeTabMounted || currentTab == MainTab.HOME) {
                                        IosTabLayer(
                                            tab = MainTab.HOME,
                                            currentTab = currentTab,
                                            tabOffset = tabOffsetProvider
                                        ) {
                                            HomeScreen(
                                                language = language,
                                                selectedAreaId = filter.areaId,
                                                workersState = workersState,
                                                photoFor = viewModel::photo,
                                                onToggleLanguage = viewModel::toggleLanguage,
                                                onOpenAreaPicker = { showAreaSheet = true },
                                                onFindWorkerClick = { onSelectTab(MainTab.WORKERS) },
                                                onJoinAsWorkerClick = handleJoinAsWorker,
                                                onCategoryClick = { catId ->
                                                    viewModel.selectCategory(catId)
                                                    onSelectTab(MainTab.WORKERS)
                                                },
                                                onSeeAllWorkers = {
                                                    viewModel.selectCategory(null)
                                                    onSelectTab(MainTab.WORKERS)
                                                },
                                                onOpenWorkerDetail = { worker ->
                                                    openAvatarKey = "avatar-${MainTab.HOME.name}-${worker.id}"
                                                    viewModel.selectWorker(worker.id)
                                                    activeDetailWorker = worker
                                                },
                                                onCall = handleCall,
                                                onWhatsApp = handleWhatsApp,
                                                onEnsurePhoto = viewModel::ensurePhotoLoaded,
                                                unreadNotificationsCount = unreadNotificationsCount,
                                                onOpenNotifications = {
                                                    if (currentUser == null) showSignInSheet = true
                                                    else showNotificationsSheet = true
                                                },
                                                avatarModifierProvider = { workerId ->
                                                    val key = "avatar-${MainTab.HOME.name}-$workerId"
                                                    Modifier.sharedElementWithCallerManagedVisibility(
                                                        sharedContentState = rememberSharedContentState(key),
                                                        visible = openAvatarKey != key
                                                    )
                                                },
                                                modifier = contentModifier,
                                                listState = homeListState
                                            )
                                        }
                                    }

                                    if (workersTabMounted || currentTab == MainTab.WORKERS) {
                                        IosTabLayer(
                                            tab = MainTab.WORKERS,
                                            currentTab = currentTab,
                                            tabOffset = tabOffsetProvider
                                        ) {
                                            WorkersListScreen(
                                                language = language,
                                                filter = filter,
                                                searchText = viewModel.searchText,
                                                workersState = filteredWorkersState,
                                                photoFor = viewModel::photo,
                                                onToggleLanguage = viewModel::toggleLanguage,
                                                onOpenAreaPicker = { showAreaSheet = true },
                                                onSearchChange = viewModel::setSearchQuery,
                                                onSelectCategory = viewModel::selectCategory,
                                                onToggleAvailableOnly = viewModel::setAvailableOnly,
                                                onSelectSort = viewModel::setSortOption,
                                                onResetFilters = viewModel::resetFilters,
                                                onJoinAsWorkerClick = handleJoinAsWorker,
                                                onOpenWorkerDetail = { worker ->
                                                    openAvatarKey = "avatar-${MainTab.WORKERS.name}-${worker.id}"
                                                    viewModel.selectWorker(worker.id)
                                                    activeDetailWorker = worker
                                                },
                                                onCall = handleCall,
                                                onWhatsApp = handleWhatsApp,
                                                onEnsurePhoto = viewModel::ensurePhotoLoaded,
                                                avatarModifierProvider = { workerId ->
                                                    val key = "avatar-${MainTab.WORKERS.name}-$workerId"
                                                    Modifier.sharedElementWithCallerManagedVisibility(
                                                        sharedContentState = rememberSharedContentState(key),
                                                        visible = openAvatarKey != key
                                                    )
                                                },
                                                modifier = contentModifier,
                                                hasMoreWorkers = hasMoreWorkers,
                                                isLoadingMore = isLoadingMore,
                                                onLoadMore = viewModel::loadMoreWorkers,
                                                listState = workersListState,
                                                showSignInCta = currentUser == null && !isDemoMode,
                                                onRequireSignIn = { showSignInSheet = true }
                                            )
                                        }
                                    }

                                    if (accountTabMounted || currentTab == MainTab.ACCOUNT) {
                                        IosTabLayer(
                                            tab = MainTab.ACCOUNT,
                                            currentTab = currentTab,
                                            tabOffset = tabOffsetProvider
                                        ) {
                                            AccountScreen(
                                                language = language,
                                                currentUser = currentUser,
                                                userDisplayName = userDisplayName,
                                                isDemoMode = isDemoMode,
                                                isAdmin = viewModel.isAdmin,
                                                myWorkerState = myWorkerState,
                                                pendingAdminState = pendingAdminState,
                                                adminFeedbackState = adminFeedbackState,
                                                photoFor = viewModel::photo,
                                                isBusy = isBusy,
                                                onToggleLanguage = viewModel::toggleLanguage,
                                                onAuthSuccess = onAuthSuccess,
                                                onAuthError = { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                },
                                                onRequireSignIn = { showSignInSheet = true },
                                                onExploreDemo = onExploreDemo,
                                                onUpdateDisplayName = viewModel::updateDisplayName,
                                                onOpenCreateForm = { isCreatingNewWorker = true },
                                                onOpenEditForm = { worker -> showFormForWorker = worker },
                                                onToggleAvailability = viewModel::toggleMyAvailability,
                                                onUploadPhoto = { workerId, uri ->
                                                    viewModel.uploadWorkerPhoto(context, workerId, uri)
                                                },
                                                onRemovePhoto = viewModel::removeWorkerPhoto,
                                                onDeleteWorker = { workerId ->
                                                    viewModel.deleteWorkerProfile(workerId)
                                                },
                                                onModerateWorker = viewModel::moderateWorker,
                                                onSubmitFeedback = viewModel::submitAppFeedback,
                                                onUpdateFeedbackStatus = viewModel::updateFeedbackStatus,
                                                onEnsurePhoto = viewModel::ensurePhotoLoaded,
                                                unreadNotificationsCount = unreadNotificationsCount,
                                                onOpenNotifications = {
                                                    if (currentUser == null) showSignInSheet = true
                                                    else showNotificationsSheet = true
                                                },
                                                notificationsEnabled = notificationsEnabled,
                                                onToggleNotifications = viewModel::setNotificationsEnabled,
                                                modifier = contentModifier,
                                                listState = accountListState
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!useRail) {
                            FloatingBottomBar(
                                items = floatingNavItems,
                                activePositionProvider = tabOffsetProvider,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }

            // Layer 2: Fluid Worker Detail overlay (keeps last worker & reviews during exit!)
            AnimatedVisibility(
                visible = syncedDetailWorker != null,
                enter = slideInHorizontally(
                    animationSpec = MistriMotion.ScreenEnterSpring
                ) { if (shownAvatarKey != null) it / 6 else it } + fadeIn(tween(MistriMotion.SCREEN_FADE_IN_MS)),
                exit = slideOutHorizontally(
                    animationSpec = MistriMotion.ScreenExitSpring
                ) { if (shownAvatarKey != null) it / 6 else it } + fadeOut(tween(MistriMotion.SCREEN_FADE_OUT_MS)),
                modifier = Modifier.fillMaxSize().zIndex(10f)
            ) {
                shownWorker?.let { worker ->
                    val detailBitmap by viewModel.photo(worker.id)
                    val sharedAvatarModifier = shownAvatarKey?.let { key ->
                        Modifier.sharedElement(
                            sharedContentState = rememberSharedContentState(key),
                            animatedVisibilityScope = this@AnimatedVisibility
                        )
                    } ?: Modifier

                    WorkerDetailScreen(
                        worker = worker,
                        bitmap = detailBitmap,
                        language = language,
                        currentUserId = currentUser?.uid,
                        reviewsState = shownReviewsState,
                        isBusy = isBusy,
                        onBack = {
                            activeDetailWorker = null
                            openAvatarKey = null
                            viewModel.selectWorker(null)
                        },
                        onCall = { handleCall(worker) },
                        onWhatsApp = { handleWhatsApp(worker) },
                        onRequireSignIn = { showSignInSheet = true },
                        onSubmitReview = { rating, comment, onDone ->
                            viewModel.submitReview(worker, rating, comment, onDone)
                        },
                        onSubmitReport = { reason, details, onDone ->
                            viewModel.submitReport(worker.id, reason, details, onDone)
                        },
                        onEnsurePhoto = { viewModel.ensurePhotoLoaded(worker) },
                        avatarModifier = sharedAvatarModifier
                    )
                }
            }

            // Layer 3: iOS-style slide-in Worker Create/Edit Form overlay (keeps last FormTarget during exit!)
            AnimatedVisibility(
                visible = formOpen,
                enter = slideInHorizontally(
                    animationSpec = MistriMotion.ScreenEnterSpring
                ) { it } + fadeIn(tween(MistriMotion.SCREEN_FADE_IN_MS)),
                exit = slideOutHorizontally(
                    animationSpec = MistriMotion.ScreenExitSpring
                ) { it } + fadeOut(tween(MistriMotion.SCREEN_FADE_OUT_MS)),
                modifier = Modifier.fillMaxSize().zIndex(20f)
            ) {
                shownForm?.let { target ->
                    WorkerFormScreen(
                        language = language,
                        existing = target.existing,
                        isBusy = isBusy,
                        onBack = {
                            isCreatingNewWorker = false
                            showFormForWorker = null
                        },
                        onSave = { input ->
                            viewModel.saveWorkerProfile(input) {
                                isCreatingNewWorker = false
                                showFormForWorker = null
                                onSelectTab(MainTab.ACCOUNT)
                            }
                        }
                    )
                }
            }
        }
        }

        if (showAreaSheet) {
            AreaSelectorSheet(
                language = language,
                selectedAreaId = filter.areaId,
                onSelectArea = viewModel::selectArea,
                onDismiss = { showAreaSheet = false }
            )
        }

        if (showSignInSheet) {
            SignInPromptSheet(
                language = language,
                onAuthSuccess = {
                    showSignInSheet = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onDismiss = { showSignInSheet = false }
            )
        }

        if (showNotificationsSheet) {
            NotificationsSheet(
                language = language,
                notificationsState = notificationsState,
                notificationsEnabled = notificationsEnabled,
                onToggleEnabled = viewModel::setNotificationsEnabled,
                onMarkRead = viewModel::markNotificationRead,
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onDelete = viewModel::deleteNotification,
                onDismiss = { showNotificationsSheet = false }
            )
        }
    }
}

/**
 * 100% opaque, GPU-only side-by-side tab container modeled after Apple iOS UIScrollView paging:
 * - Zero semi-transparent ghosting/double-exposure during transitions
 * - Zero 1-frame snap/flicker (driven directly by a continuous spring read inside graphicsLayer{})
 * - Zero recompositions per frame; offscreen tabs are pushed past width*2 so they never take touches
 */
@Composable
private fun IosTabLayer(
    tab: MainTab,
    currentTab: MainTab,
    tabOffset: () -> Float,
    content: @Composable () -> Unit
) {
    val isActive = tab == currentTab
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (isActive) 1f else 0f)
            .graphicsLayer {
                val delta = tab.ordinal - tabOffset()
                translationX = if (abs(delta) >= 1.005f) {
                    size.width * 2f
                } else {
                    delta * size.width
                }
            }
            .background(MaterialTheme.colorScheme.background)
            .then(if (isActive) Modifier else Modifier.clearAndSetSemantics {}),
        contentAlignment = Alignment.TopCenter
    ) {
        content()
    }
}

@Composable
private fun DemoModeBanner(
    text: String,
    badge: String,
    signInText: String,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.48f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondary
                    )
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onSignIn,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("demo_banner_sign_in_button")
            ) {
                Text(signInText, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("demo_banner_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Hide demo banner",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
