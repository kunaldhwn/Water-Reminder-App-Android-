package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.signOutFromHydroTap
import com.example.data.ActivityLevel
import com.example.data.HydrationRepository
import com.example.nfc.NfcScanEvent
import com.example.nfc.NfcTagManager
import com.example.reminders.HydrationReminderScheduler
import com.example.ui.BottleNfcRemindersScreen
import com.example.ui.CompanionScreen
import com.example.ui.FriendsArenaScreen
import com.example.ui.GoalCelebrationDialog
import com.example.ui.GoalsScreen
import com.example.ui.HydrationUiState
import com.example.ui.HydrationViewModel
import com.example.ui.LogsScreen
import com.example.ui.TodayScreen
import com.example.ui.character.CharacterCreatorScreen
import com.example.ui.character.FallingTreatOverlay
import com.example.ui.theme.ExpressiveFloatingNavBar
import com.example.ui.theme.FloatingNavItem
import com.example.ui.theme.HydroTapTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

object HydroRoutes {
    const val ROUTE_TODAY = "today"
    const val ROUTE_LOGS = "logs"
    const val ROUTE_ARENA = "arena"
    const val ROUTE_SETUP = "setup"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val HydroDestinations = listOf(
    NavDestination(
        route = HydroRoutes.ROUTE_TODAY,
        labelRes = R.string.nav_today,
        selectedIcon = Icons.Rounded.WaterDrop,
        unselectedIcon = Icons.Outlined.WaterDrop,
        testTag = "nav_today"
    ),
    NavDestination(
        route = HydroRoutes.ROUTE_LOGS,
        labelRes = R.string.nav_logs,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Rounded.History,
        testTag = "nav_logs"
    ),
    NavDestination(
        route = HydroRoutes.ROUTE_ARENA,
        labelRes = R.string.nav_arena,
        selectedIcon = Icons.Rounded.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        testTag = "nav_arena"
    ),
    NavDestination(
        route = HydroRoutes.ROUTE_SETUP,
        labelRes = R.string.nav_setup,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_setup"
    )
)

class MainActivity : ComponentActivity() {

    private val _nfcEvents = MutableSharedFlow<NfcScanEvent>(extraBufferCapacity = 4)
    private val nfcEvents: SharedFlow<NfcScanEvent> = _nfcEvents.asSharedFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        HydrationReminderScheduler.ensureNotificationChannel(this)
        handleNfcIntent(intent)

        setContent {
            var useDynamicWallpaperColors by remember { mutableStateOf(true) }
            HydroTapTheme(dynamicColor = useDynamicWallpaperColors) {
                HydroTapRoot(
                    nfcEvents = nfcEvents,
                    onDynamicColorSynced = { useDynamicWallpaperColors = it }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        NfcTagManager.enableForegroundDispatch(this)
    }

    override fun onPause() {
        NfcTagManager.disableForegroundDispatch(this)
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNfcIntent(intent)
    }

    private fun handleNfcIntent(intent: Intent?) {
        val event = NfcTagManager.extractScanEvent(intent) ?: return
        _nfcEvents.tryEmit(event)
    }
}

@Composable
private fun HydroTapRoot(
    nfcEvents: SharedFlow<NfcScanEvent>,
    onDynamicColorSynced: (Boolean) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            HydroTapAuthenticatedShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Hydration Friend",
                userEmail = user.email,
                nfcEvents = nfcEvents,
                onDynamicColorSynced = onDynamicColorSynced
            )
        }
    }
}

@Composable
private fun HydroTapAuthenticatedShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    nfcEvents: SharedFlow<NfcScanEvent>,
    onDynamicColorSynced: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: HydrationViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HydrationViewModel(
                    repository = HydrationRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                    reminderScheduler = HydrationReminderScheduler(app)
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val celebrationEvent by viewModel.celebrationEvent.collectAsStateWithLifecycle()
    val treatDropEvent by viewModel.treatDropEvent.collectAsStateWithLifecycle()
    val isMusicMuted by viewModel.isMusicMuted.collectAsStateWithLifecycle()

    var showCharacterCreator by remember { mutableStateOf(false) }
    var showWardrobe by remember { mutableStateOf(false) }
    var showGoalEditor by remember { mutableStateOf(false) }

    val readyDashboard = (uiState as? HydrationUiState.Ready)?.dashboard

    // Sync wallpaper dynamic color preference to the root theme
    LaunchedEffect(readyDashboard?.profile?.useDynamicColor) {
        readyDashboard?.profile?.useDynamicColor?.let { onDynamicColorSynced(it) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: HydroRoutes.ROUTE_TODAY

    LaunchedEffect(nfcEvents) {
        nfcEvents.collect { event ->
            viewModel.handleIncomingNfcEvent(event)
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusBanner()
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Root Box ensures edge-to-edge full-screen cookie/berry shower covers EVERYTHING!
    Box(modifier = Modifier.fillMaxSize()) {
        if (readyDashboard != null && (!readyDashboard.profile.characterCreated || showCharacterCreator)) {
            val isOnboarding = !readyDashboard.profile.characterCreated
            if (!isOnboarding) {
                BackHandler { showCharacterCreator = false }
            }
            CharacterCreatorScreen(
                initialName = readyDashboard.profile.companionName,
                initialSpecies = readyDashboard.characterSpecies,
                initialColor = readyDashboard.characterColor,
                initialTreat = readyDashboard.characterTreat,
                equippedAccessory = readyDashboard.profile.equippedAccessory,
                initialDailyGoalMl = readyDashboard.profile.dailyGoalMl,
                initialActivityLevel = ActivityLevel.fromKey(readyDashboard.profile.activityLevel),
                initialWeightKg = readyDashboard.profile.weightKg,
                isOnboarding = isOnboarding,
                onCancel = if (isOnboarding) null else ({ showCharacterCreator = false }),
                onSave = { name, species, color, treat, goalMl, activityLevel ->
                    viewModel.saveCharacterCustomization(
                        name = name,
                        species = species,
                        color = color,
                        treat = treat,
                        dailyGoalMl = goalMl,
                        activityLevel = activityLevel
                    )
                    showCharacterCreator = false
                }
            )
        } else if (readyDashboard != null && showWardrobe) {
            CompanionScreen(
                dashboard = readyDashboard,
                onEquipReward = { id -> viewModel.equipAccessory(id) },
                onOpenCustomizeBuddy = {
                    showWardrobe = false
                    showCharacterCreator = true
                },
                onBack = { showWardrobe = false }
            )
        } else if (readyDashboard != null && showGoalEditor) {
            GoalsScreen(
                dashboard = readyDashboard,
                onSaveSmartGoal = { goalMl, weightKg, useMetric, activity, climate ->
                    viewModel.saveSmartGoal(goalMl, weightKg, useMetric, activity, climate)
                    showGoalEditor = false
                },
                onBack = { showGoalEditor = false }
            )
        } else {
            val floatingNavItems = HydroDestinations.map { dest ->
                FloatingNavItem(
                    route = dest.route,
                    label = stringResource(dest.labelRes),
                    selectedIcon = dest.selectedIcon,
                    unselectedIcon = dest.unselectedIcon,
                    testTag = dest.testTag
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 700.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                shape = RoundedCornerShape(20.dp),
                                containerColor = MaterialTheme.colorScheme.inverseSurface,
                                contentColor = MaterialTheme.colorScheme.inverseOnSurface
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            ExpressiveFloatingNavBar(
                                items = floatingNavItems,
                                currentRoute = currentRoute,
                                onSelect = navigateTo
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(Modifier.height(12.dp))
                                HydroDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (val state = uiState) {
                                HydrationUiState.Loading -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(44.dp)
                                            )
                                            Spacer(Modifier.height(14.dp))
                                            Text(
                                                text = "Loading your habit buddy…",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                is HydrationUiState.Error -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(28.dp),
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier.padding(8.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = "Sync interrupted",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                Text(
                                                    text = state.message,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    textAlign = TextAlign.Center
                                                )
                                                Spacer(Modifier.height(16.dp))
                                                Button(
                                                    onClick = {
                                                        signOutFromHydroTap(credentialManager, scope)
                                                    }
                                                ) {
                                                    Text(stringResource(R.string.auth_sign_out))
                                                }
                                            }
                                        }
                                    }
                                }

                                is HydrationUiState.Ready -> {
                                    val dashboard = state.dashboard
                                    NavHost(
                                        navController = navController,
                                        startDestination = HydroRoutes.ROUTE_TODAY
                                    ) {
                                        composable(HydroRoutes.ROUTE_TODAY) {
                                            TodayScreen(
                                                dashboard = dashboard,
                                                isMusicMuted = isMusicMuted,
                                                onToggleMusicMuted = { viewModel.toggleMusicMuted() },
                                                onLogBottle = { viewModel.logPrimaryBottle(fromNfc = false) },
                                                onLogQuick = { amt, src, note -> viewModel.logWater(amt, src, note) },
                                                onUpdateBottle = { size, label -> viewModel.updateBottleSettings(size, label) },
                                                onTapBuddy = { viewModel.triggerBuddyCheer() },
                                                onOpenWardrobe = { showWardrobe = true }
                                            )
                                        }
                                        composable(HydroRoutes.ROUTE_LOGS) {
                                            LogsScreen(
                                                dashboard = dashboard,
                                                onDeleteLog = { id -> viewModel.deleteLog(id) }
                                            )
                                        }
                                        composable(HydroRoutes.ROUTE_ARENA) {
                                            FriendsArenaScreen(
                                                dashboard = dashboard,
                                                onAddFriendByCode = { code, onClear ->
                                                    viewModel.addFriendByCode(code, onClear)
                                                },
                                                onRemoveFriend = { uid, name ->
                                                    viewModel.removeFriend(uid, name)
                                                },
                                                onShowMessage = { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                }
                                            )
                                        }
                                        composable(HydroRoutes.ROUTE_SETUP) {
                                            BottleNfcRemindersScreen(
                                                dashboard = dashboard,
                                                userEmail = userEmail,
                                                onSetDynamicColor = { enabled -> viewModel.setUseDynamicColor(enabled) },
                                                onOpenCustomizeBuddy = { showCharacterCreator = true },
                                                onOpenWardrobe = { showWardrobe = true },
                                                onOpenEditGoal = { showGoalEditor = true },
                                                onUpdateBottle = { size, label -> viewModel.updateBottleSettings(size, label) },
                                                onSetNfcEnabled = { enabled -> viewModel.setNfcEnabled(enabled) },
                                                onSetNfcScanMode = { mode -> viewModel.setNfcScanMode(mode) },
                                                onUnpairNfcTag = { viewModel.unpairNfcTag() },
                                                onSimulateNfcTap = { viewModel.logPrimaryBottle(fromNfc = true) },
                                                onUpdateReminders = { enabled, interval, wake, sleep ->
                                                    viewModel.updateReminders(enabled, interval, wake, sleep)
                                                },
                                                onSendTestReminder = { viewModel.sendTestReminder() },
                                                onSignOut = { signOutFromHydroTap(credentialManager, scope) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Edge-to-edge full-screen falling cookies/berries + goal-hit happy music & mute button!
        FallingTreatOverlay(
            event = treatDropEvent,
            isMusicMuted = isMusicMuted,
            onToggleMuteMusic = { viewModel.toggleMusicMuted() },
            onFinished = { viewModel.clearTreatDropEvent() }
        )
    }

    celebrationEvent?.let { event ->
        GoalCelebrationDialog(
            event = event,
            isMusicMuted = isMusicMuted,
            onToggleMusicMuted = { viewModel.toggleMusicMuted() },
            onDismiss = { viewModel.dismissCelebration() }
        )
    }
}
