package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.firebase.ViralGrowRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOutUser
import com.example.data.model.AiGenState
import com.example.data.model.AiOutputRecord
import com.example.data.model.ContentItem
import com.example.data.model.ContentLanguage
import com.example.data.model.ContentStatus
import com.example.data.model.DemoSampleData
import com.example.data.model.GrowthNotification
import com.example.data.model.HashtagIdea
import com.example.data.model.TikTokAccount
import com.example.data.model.UiStreamState
import com.example.data.model.ViralUserProfile
import com.example.ui.components.ViralBackdrop
import com.example.ui.screens.AccountsManagerScreen
import com.example.ui.screens.AddTikTokAccountScreen
import com.example.ui.screens.AiGrowthEngineScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.ContentCalendarScreen
import com.example.ui.screens.ContentStudioScreen
import com.example.ui.screens.HashtagExplorerScreen
import com.example.ui.screens.LandingAuthScreen
import com.example.ui.screens.SettingsNotificationsScreen
import com.example.ui.screens.ViralDashboardScreen
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ViralBrandGradient
import com.example.ui.theme.ViralGrowTheme
import com.example.ui.viewmodel.ViralGrowViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

enum class PrimaryTab(val label: String) {
    DASHBOARD("Home"),
    GROWTH("Growth"),
    STUDIO("Studio"),
    ANALYTICS("Stats"),
    CALENDAR("Calendar")
}

enum class SecondaryDestination {
    NONE,
    ACCOUNTS_MANAGER,
    ADD_ACCOUNT,
    HASHTAG_EXPLORER,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App Check MUST run with launch intent before any Firebase or Compose setup
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            ViralGrowTheme {
                ViralGrowRootApp()
            }
        }
    }
}

@Composable
private fun ViralGrowRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var preAuthDemoMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isSigningIn = false
                authError = null
                preAuthDemoMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isSigningIn = false
                },
                onUnauthenticated = { isSigningIn = false },
                scope = scope
            )
        }
    }

    val startGoogleSignIn: () -> Unit = {
        isSigningIn = true
        authError = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                isSigningIn = false
            },
            onAuthError = { msg ->
                isSigningIn = false
                authError = msg
            },
            scope = scope,
            onAuthCancelled = { isSigningIn = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ViralBackdrop()

        val user = currentUser
        if (user == null && !preAuthDemoMode) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                LandingAuthScreen(
                    isSigningIn = isSigningIn,
                    authError = authError,
                    onGoogleSignInClick = startGoogleSignIn,
                    onPreviewDemoClick = { preAuthDemoMode = true },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        } else if (user == null && preAuthDemoMode) {
            DemoPreviewShell(
                onExitToSignIn = { preAuthDemoMode = false }
            )
        } else {
            val signedInUser = user!!
            key(signedInUser.uid) {
                val repository = remember(signedInUser.uid) { ViralGrowRepository(context) }
                val vm: ViralGrowViewModel = viewModel(
                    key = signedInUser.uid,
                    factory = ViralGrowViewModel.Factory(repository)
                )
                AuthenticatedViralGrowShell(
                    user = signedInUser,
                    viewModel = vm,
                    onSignOut = {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { currentUser = null }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun DemoPreviewShell(onExitToSignIn: () -> Unit) {
    var activeAccount by remember { mutableStateOf<TikTokAccount?>(DemoSampleData.demoAccounts.first()) }
    var preferredLanguage by remember { mutableStateOf(ContentLanguage.ENGLISH) }
    var localMessage by remember { mutableStateOf<String?>(null) }

    ViralGrowScaffoldShell(
        displayName = "Creator (Demo)",
        userEmail = null,
        isSignedIn = false,
        profile = null,
        demoModeEnabled = true,
        accounts = DemoSampleData.demoAccounts,
        activeAccount = activeAccount,
        contentItems = DemoSampleData.sampleCalendarItems,
        aiState = AiGenState.Idle,
        aiHistory = emptyList(),
        hashtagsState = UiStreamState.Success(DemoSampleData.sampleHashtags),
        hashtagsFromAi = false,
        notifications = DemoSampleData.sampleNotifications,
        isBusy = false,
        statusMessage = localMessage,
        onClearStatusMessage = { localMessage = null },
        onShowNotice = { localMessage = it },
        onSelectAccount = { activeAccount = it },
        onToggleDemoMode = { localMessage = "Sign in with Google to customize Demo Mode and save your own profiles." },
        onUpdateLanguage = { preferredLanguage = it },
        onToggleReminders = { localMessage = "Sign in to save notification preferences." },
        onToggleWeeklyReport = { localMessage = "Sign in to save report preferences." },
        onAddAccount = { _, _, _, _, _, _ -> onExitToSignIn() },
        onRequestOAuth = { localMessage = "Sign in and add your own TikTok handle first." },
        onRemoveAccount = { localMessage = "Demo accounts are read-only preview samples." },
        onRunAi = { _, _, _ -> onExitToSignIn() },
        onDeleteAiHistory = {},
        onExploreHashtags = { _, _ -> onExitToSignIn() },
        onSaveContentItem = { _, _, _, _, _, _, _, _, _, _ -> onExitToSignIn() },
        onUpdateContentStatus = { _, _, _ -> onExitToSignIn() },
        onDeleteContentItem = {},
        onMarkNotificationRead = {},
        onDeleteNotification = {},
        onSignOut = onExitToSignIn,
        onRequireSignIn = onExitToSignIn,
        overrideLanguage = preferredLanguage
    )
}

@Composable
private fun AuthenticatedViralGrowShell(
    user: FirebaseUser,
    viewModel: ViralGrowViewModel,
    onSignOut: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val savedAccountsState by viewModel.savedAccountsState.collectAsStateWithLifecycle()
    val savedContentState by viewModel.savedContentState.collectAsStateWithLifecycle()
    val aiHistoryState by viewModel.aiHistoryState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val selectedAccountId by viewModel.selectedAccountId.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val hashtagsState by viewModel.hashtagsState.collectAsStateWithLifecycle()
    val hashtagsFromAi by viewModel.hashtagsFromAi.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? UiStreamState.Success)?.data
    val demoModeEnabled = profile?.demoModeEnabled ?: true
    val savedAccounts = (savedAccountsState as? UiStreamState.Success)?.data.orEmpty()
    val savedContent = (savedContentState as? UiStreamState.Success)?.data.orEmpty()
    val aiHistory = (aiHistoryState as? UiStreamState.Success)?.data.orEmpty()
    val savedNotifications = (notificationsState as? UiStreamState.Success)?.data.orEmpty()

    val combinedAccounts = remember(savedAccounts, demoModeEnabled) {
        if (demoModeEnabled) savedAccounts + DemoSampleData.demoAccounts else savedAccounts
    }
    val combinedContent = remember(savedContent, demoModeEnabled) {
        if (demoModeEnabled) savedContent + DemoSampleData.sampleCalendarItems else savedContent
    }
    val combinedNotifications = remember(savedNotifications, demoModeEnabled) {
        if (demoModeEnabled && savedNotifications.size < 2) savedNotifications + DemoSampleData.sampleNotifications
        else savedNotifications
    }
    val activeAccount = remember(combinedAccounts, selectedAccountId, profile?.activeAccountId) {
        combinedAccounts.firstOrNull { it.id == selectedAccountId }
            ?: combinedAccounts.firstOrNull { it.id == profile?.activeAccountId }
            ?: combinedAccounts.firstOrNull()
    }

    var localNotice by remember { mutableStateOf<String?>(null) }
    val mergedMessage = statusMessage ?: localNotice

    ViralGrowScaffoldShell(
        displayName = profile?.displayName ?: user.displayName ?: "Creator",
        userEmail = user.email,
        isSignedIn = true,
        profile = profile,
        demoModeEnabled = demoModeEnabled,
        accounts = combinedAccounts,
        activeAccount = activeAccount,
        contentItems = combinedContent,
        aiState = aiState,
        aiHistory = aiHistory,
        hashtagsState = hashtagsState,
        hashtagsFromAi = hashtagsFromAi,
        notifications = combinedNotifications,
        isBusy = isBusy,
        statusMessage = mergedMessage,
        onClearStatusMessage = {
            viewModel.clearStatusMessage()
            localNotice = null
        },
        onShowNotice = { localNotice = it },
        onSelectAccount = { viewModel.selectAccount(it.id) },
        onToggleDemoMode = { viewModel.toggleDemoMode(it) },
        onUpdateLanguage = { viewModel.updateLanguage(it) },
        onToggleReminders = { viewModel.updateNotificationPrefs(reminders = it) },
        onToggleWeeklyReport = { viewModel.updateNotificationPrefs(weeklyReport = it) },
        onAddAccount = { username, displayName, niche, bio, pendingOAuth, onDone ->
            viewModel.addTikTokAccount(username, displayName, niche, bio, pendingOAuth, onDone)
        },
        onRequestOAuth = { viewModel.requestOAuthForAccount(it) },
        onRemoveAccount = { viewModel.removeTikTokAccount(it) },
        onRunAi = { tool, lang, notes ->
            viewModel.runAiTool(
                toolType = tool,
                language = lang,
                topicOrNotes = notes,
                account = activeAccount,
                isDemoMode = demoModeEnabled && (activeAccount == null || activeAccount.dataSource == "DEMO")
            )
        },
        onDeleteAiHistory = { viewModel.deleteAiOutput(it) },
        onExploreHashtags = { kw, lang -> viewModel.exploreHashtags(kw, lang) },
        onSaveContentItem = { title, hook, caption, desc, tags, lang, status, date, time, remind ->
            viewModel.saveDraftOrCalendarItem(
                account = activeAccount,
                title = title,
                hook = hook,
                caption = caption,
                description = desc,
                hashtagsRaw = tags,
                language = lang,
                status = status,
                scheduledDateIso = date,
                scheduledTimeLabel = time,
                reminderEnabled = remind
            )
        },
        onUpdateContentStatus = { item, status, remind -> viewModel.updateContentStatus(item, status, remind) },
        onDeleteContentItem = { viewModel.deleteContentItem(it) },
        onMarkNotificationRead = { viewModel.markNotificationRead(it) },
        onDeleteNotification = { viewModel.deleteNotification(it) },
        onSignOut = onSignOut,
        onRequireSignIn = {},
        overrideLanguage = null
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViralGrowScaffoldShell(
    displayName: String,
    userEmail: String?,
    isSignedIn: Boolean,
    profile: ViralUserProfile?,
    demoModeEnabled: Boolean,
    accounts: List<TikTokAccount>,
    activeAccount: TikTokAccount?,
    contentItems: List<ContentItem>,
    aiState: AiGenState,
    aiHistory: List<AiOutputRecord>,
    hashtagsState: UiStreamState<List<HashtagIdea>>,
    hashtagsFromAi: Boolean,
    notifications: List<GrowthNotification>,
    isBusy: Boolean,
    statusMessage: String?,
    onClearStatusMessage: () -> Unit,
    onShowNotice: (String) -> Unit,
    onSelectAccount: (TikTokAccount) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onUpdateLanguage: (ContentLanguage) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onToggleWeeklyReport: (Boolean) -> Unit,
    onAddAccount: (String, String, String, String, Boolean, () -> Unit) -> Unit,
    onRequestOAuth: (TikTokAccount) -> Unit,
    onRemoveAccount: (TikTokAccount) -> Unit,
    onRunAi: (com.example.data.model.AiToolType, ContentLanguage, String) -> Unit,
    onDeleteAiHistory: (String) -> Unit,
    onExploreHashtags: (String, ContentLanguage) -> Unit,
    onSaveContentItem: (String, String, String, String, String, ContentLanguage, ContentStatus, String, String, Boolean) -> Unit,
    onUpdateContentStatus: (ContentItem, ContentStatus, Boolean?) -> Unit,
    onDeleteContentItem: (ContentItem) -> Unit,
    onMarkNotificationRead: (GrowthNotification) -> Unit,
    onDeleteNotification: (GrowthNotification) -> Unit,
    onSignOut: () -> Unit,
    onRequireSignIn: () -> Unit,
    overrideLanguage: ContentLanguage?
) {
    var activeTab by remember { mutableStateOf(PrimaryTab.DASHBOARD) }
    var secondary by remember { mutableStateOf(SecondaryDestination.NONE) }
    val snackbarHostState = remember { SnackbarHostState() }
    val preferredLanguage = overrideLanguage ?: ContentLanguage.fromRaw(profile?.preferredLanguage)
    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMessage)
            onClearStatusMessage()
        }
    }

    BackHandler(enabled = secondary != SecondaryDestination.NONE || activeTab != PrimaryTab.DASHBOARD) {
        when {
            secondary == SecondaryDestination.ADD_ACCOUNT -> secondary = SecondaryDestination.ACCOUNTS_MANAGER
            secondary != SecondaryDestination.NONE -> secondary = SecondaryDestination.NONE
            activeTab != PrimaryTab.DASHBOARD -> activeTab = PrimaryTab.DASHBOARD
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(ViralBrandGradient, RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ViralGrow AI",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { secondary = SecondaryDestination.HASHTAG_EXPLORER },
                            modifier = Modifier.testTag("topbar_hashtags_btn")
                        ) {
                            Icon(Icons.Filled.Tag, contentDescription = "Hashtag Explorer", tint = HyperCyan)
                        }
                        IconButton(
                            onClick = { secondary = SecondaryDestination.ACCOUNTS_MANAGER },
                            modifier = Modifier.testTag("topbar_accounts_btn")
                        ) {
                            Icon(Icons.Filled.Groups, contentDescription = "Multi-Account Manager", tint = ElectricBlue)
                        }
                        IconButton(
                            onClick = { secondary = SecondaryDestination.SETTINGS },
                            modifier = Modifier.testTag("topbar_settings_btn")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge(containerColor = RoseAlert) {
                                            Text(unreadCount.coerceAtMost(9).toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = "Settings & Alerts", tint = NeonPurple)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianVoid.copy(alpha = 0.72f),
                        titleContentColor = TextPrimary
                    )
                )
            },
            bottomBar = {
                if (!useRail && secondary == SecondaryDestination.NONE) {
                    NavigationBar(
                        containerColor = MidnightSurface.copy(alpha = 0.94f),
                        contentColor = TextPrimary,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        PrimaryTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    secondary = SecondaryDestination.NONE
                                    activeTab = tab
                                },
                                icon = { PrimaryTabIcon(tab, selected) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = ElectricBlue,
                                    indicatorColor = ElectricBlue,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.name}")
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
                        containerColor = CardSurface.copy(alpha = 0.85f),
                        contentColor = TextPrimary,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        PrimaryTab.entries.forEach { tab ->
                            val selected = activeTab == tab && secondary == SecondaryDestination.NONE
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    secondary = SecondaryDestination.NONE
                                    activeTab = tab
                                },
                                icon = { PrimaryTabIcon(tab, selected) },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = ElectricBlue,
                                    indicatorColor = ElectricBlue,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (secondary) {
                        SecondaryDestination.ACCOUNTS_MANAGER -> {
                            AccountsManagerScreen(
                                accounts = accounts,
                                activeAccountId = activeAccount?.id,
                                onSelectAccount = {
                                    onSelectAccount(it)
                                    onShowNotice("Switched to ${it.username}")
                                },
                                onAddAccountClick = { secondary = SecondaryDestination.ADD_ACCOUNT },
                                onRequestOAuth = onRequestOAuth,
                                onRemoveAccount = onRemoveAccount,
                                onBack = { secondary = SecondaryDestination.NONE }
                            )
                        }
                        SecondaryDestination.ADD_ACCOUNT -> {
                            AddTikTokAccountScreen(
                                isBusy = isBusy,
                                isSignedIn = isSignedIn,
                                onSubmit = { username, displayName, niche, bio, pending ->
                                    onAddAccount(username, displayName, niche, bio, pending) {
                                        secondary = SecondaryDestination.ACCOUNTS_MANAGER
                                    }
                                },
                                onRequireSignIn = onRequireSignIn,
                                onBack = { secondary = SecondaryDestination.ACCOUNTS_MANAGER }
                            )
                        }
                        SecondaryDestination.HASHTAG_EXPLORER -> {
                            HashtagExplorerScreen(
                                preferredLanguage = preferredLanguage,
                                hashtagsState = hashtagsState,
                                hashtagsFromAi = hashtagsFromAi,
                                isSignedIn = isSignedIn,
                                onExplore = onExploreHashtags,
                                onCopiedNotice = onShowNotice,
                                onRequireSignIn = onRequireSignIn
                            )
                        }
                        SecondaryDestination.SETTINGS -> {
                            SettingsNotificationsScreen(
                                profile = profile,
                                userEmail = userEmail,
                                isSignedIn = isSignedIn,
                                demoModeEnabled = demoModeEnabled,
                                notifications = notifications,
                                onToggleDemoMode = onToggleDemoMode,
                                onSelectLanguage = onUpdateLanguage,
                                onToggleReminders = onToggleReminders,
                                onToggleWeeklyReport = onToggleWeeklyReport,
                                onMarkNotificationRead = onMarkNotificationRead,
                                onDeleteNotification = onDeleteNotification,
                                onOpenAccountsManager = { secondary = SecondaryDestination.ACCOUNTS_MANAGER },
                                onSignOut = onSignOut,
                                onSignInClick = onRequireSignIn
                            )
                        }
                        SecondaryDestination.NONE -> {
                            Crossfade(targetState = activeTab, label = "primaryTabFade") { tab ->
                                when (tab) {
                                    PrimaryTab.DASHBOARD -> ViralDashboardScreen(
                                        displayName = displayName,
                                        accounts = accounts,
                                        activeAccount = activeAccount,
                                        demoModeActive = demoModeEnabled,
                                        upcomingItems = contentItems,
                                        onSelectAccount = onSelectAccount,
                                        onHideDemoMode = if (isSignedIn) ({ onToggleDemoMode(false) }) else null,
                                        onOpenAddAccount = { secondary = SecondaryDestination.ADD_ACCOUNT },
                                        onOpenAccountsManager = { secondary = SecondaryDestination.ACCOUNTS_MANAGER },
                                        onOpenGrowthEngine = { activeTab = PrimaryTab.GROWTH },
                                        onOpenContentStudio = { activeTab = PrimaryTab.STUDIO },
                                        onOpenHashtagExplorer = { secondary = SecondaryDestination.HASHTAG_EXPLORER },
                                        onOpenAnalytics = { activeTab = PrimaryTab.ANALYTICS },
                                        onOpenCalendar = { activeTab = PrimaryTab.CALENDAR }
                                    )
                                    PrimaryTab.GROWTH -> AiGrowthEngineScreen(
                                        activeAccount = activeAccount,
                                        preferredLanguage = preferredLanguage,
                                        isDemoMode = demoModeEnabled && (activeAccount == null || activeAccount.dataSource == "DEMO"),
                                        isSignedIn = isSignedIn,
                                        aiState = aiState,
                                        savedHistory = aiHistory,
                                        onRunAi = onRunAi,
                                        onDeleteHistory = onDeleteAiHistory,
                                        onCopiedNotice = onShowNotice,
                                        onRequireSignIn = onRequireSignIn
                                    )
                                    PrimaryTab.STUDIO -> ContentStudioScreen(
                                        activeAccount = activeAccount,
                                        preferredLanguage = preferredLanguage,
                                        isSignedIn = isSignedIn,
                                        aiState = aiState,
                                        onGenerate = onRunAi,
                                        onSaveOutputAsDraft = { title, body, lang ->
                                            onSaveContentItem(
                                                title,
                                                "",
                                                body.take(1800),
                                                "",
                                                "#TikTokGrowth #OrganicReach",
                                                lang,
                                                ContentStatus.DRAFT,
                                                "2026-12-23",
                                                "8:00 PM PKT",
                                                true
                                            )
                                            activeTab = PrimaryTab.CALENDAR
                                        },
                                        onCopiedNotice = onShowNotice,
                                        onRequireSignIn = onRequireSignIn
                                    )
                                    PrimaryTab.ANALYTICS -> AnalyticsScreen(
                                        accounts = accounts,
                                        activeAccount = activeAccount,
                                        onSelectAccount = onSelectAccount,
                                        onAddAccount = { secondary = SecondaryDestination.ADD_ACCOUNT },
                                        onRequestOAuth = onRequestOAuth
                                    )
                                    PrimaryTab.CALENDAR -> ContentCalendarScreen(
                                        items = contentItems,
                                        activeAccount = activeAccount,
                                        preferredLanguage = preferredLanguage,
                                        isSignedIn = isSignedIn,
                                        isBusy = isBusy,
                                        onCreateDraft = { title, hook, caption, tags, lang, status, date, time, remind ->
                                            onSaveContentItem(title, hook, caption, "", tags, lang, status, date, time, remind)
                                        },
                                        onUpdateStatus = onUpdateContentStatus,
                                        onDelete = onDeleteContentItem,
                                        onRequireSignIn = onRequireSignIn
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

@Composable
private fun PrimaryTabIcon(tab: PrimaryTab, selected: Boolean) {
    val icon = when (tab) {
        PrimaryTab.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
        PrimaryTab.GROWTH -> if (selected) Icons.Filled.Insights else Icons.Outlined.Insights
        PrimaryTab.STUDIO -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
        PrimaryTab.ANALYTICS -> if (selected) Icons.Filled.Analytics else Icons.Outlined.Analytics
        PrimaryTab.CALENDAR -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}
