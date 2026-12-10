package com.comp350sec001group2.ekhoexplorer.ui.navigation.views

import com.comp350sec001group2.ekhoexplorer.ui.pages.settings.views.BlockedUsersScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.settings.viewmodels.BlockedUsersViewModel
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.views.FollowListScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.FollowListType
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.FollowListViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.views.AdminDashboardScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.views.AdminReportsScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.views.AdminModerationHistoryScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.views.FollowRequestsScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.settings.views.ThemeSettingsScreen
import com.comp350sec001group2.ekhoexplorer.ui.components.JournalMenuSettings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.comp350sec001group2.ekhoexplorer.ui.theme.ThemeMode
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Scaffold
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.BanAppealRequest
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.SupportRequestStatus
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.runtime.Composable
import com.comp350sec001group2.ekhoexplorer.ui.pages.auth.viewmodels.AccountBannedViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.auth.viewmodels.accountBannedViewModelFactory
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navigation
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.comp350sec001group2.ekhoexplorer.Business.Auth.AuthState
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.ui.components.AppHeader
import com.comp350sec001group2.ekhoexplorer.ui.map.MapScreen
import com.comp350sec001group2.ekhoexplorer.ui.navigation.models.AUTH_ROUTE
import com.comp350sec001group2.ekhoexplorer.ui.navigation.models.MAIN_ROUTE
import com.comp350sec001group2.ekhoexplorer.ui.navigation.models.Screen
import com.comp350sec001group2.ekhoexplorer.ui.pages.activity.views.ActivityScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.activity.views.AllTrailsScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.views.FeedScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.auth.viewmodels.SessionViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.auth.viewmodels.sessionViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.pages.auth.views.SplashScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.camera.CameraScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.createPost.views.NewPostScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.views.CardDetailScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.views.JournalScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.views.ObservationComposerScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.views.NotificationsScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.trailDetail.views.TrailDetailScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.trailWizard.views.TrailEditScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.trailWizard.views.TrailWizardScreen
import com.comp350sec001group2.ekhoexplorer.ui.species.SpeciesDetailsScreen
import com.comp350sec001group2.ekhoexplorer.ui.species.SpeciesSearchScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.auth.viewmodels.changePasswordViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.pages.auth.views.ForgotPasswordScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.views.UsernameChangeScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.views.ProfileScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.views.UserProfileScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels.FeedViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels.feedViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.viewmodels.NotificationsViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.viewmodels.notificationsViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.components.AccountMenu
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.GamificationMain
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.ProfileViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.profileViewModelFactory
import androidx.compose.material3.Text
import com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.views.AdminUserManagementScreen
import androidx.compose.foundation.layout.Column
import com.comp350sec001group2.ekhoexplorer.ui.components.AccountSuspensionBanner
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import com.comp350sec001group2.ekhoexplorer.ui.pages.settings.views.SettingsScreen
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle


@Composable
fun AppNavigation(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    sessionViewModel: SessionViewModel = viewModel(factory = sessionViewModelFactory),
) {
    val authState by sessionViewModel.authState.collectAsStateWithLifecycle()

    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()

    var initialCheckFinished by remember(activeUser.userId) {
        mutableStateOf(false)
    }

    LaunchedEffect(activeUser.userId) {
        if (activeUser.isSignedIn) {
            delay(5000L)
            initialCheckFinished = true
        }
    }

    LaunchedEffect(activeUser.accountStatusVerified, activeUser.userId) {
        if (activeUser.accountStatusVerified) {
            initialCheckFinished = true
        }
    }

    if (authState is AuthState.Checking) {
        SplashScreen()
    } else if (
        authState is AuthState.SignedIn &&
        !initialCheckFinished &&
        !activeUser.isBanned
    ) {
        SplashScreen()
    } else if (authState is AuthState.SignedIn && activeUser.isBanned) {
        AccountBannedScreen(onSignOut = sessionViewModel::signOut)
    } else {
        AppNavHost(
            authState = authState,
            onSignOut = sessionViewModel::signOut,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange
        )
    }
}

@Composable
private fun AppNavHost(
    authState: AuthState,
    onSignOut: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val navController = rememberNavController()

    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()

    val app = LocalContext.current.applicationContext as EkhoApp

    val profileViewModel: ProfileViewModel = viewModel(
        factory = profileViewModelFactory
    )

    val profileUiState = profileViewModel.uiState

    val notificationsViewModel: NotificationsViewModel =
        viewModel(factory = notificationsViewModelFactory)

    val notificationsState by notificationsViewModel.uiState
        .collectAsStateWithLifecycle()

    val feedViewModel: FeedViewModel = viewModel(factory = feedViewModelFactory)
    val unreadNotifications by feedViewModel.unreadNotifications
        .collectAsStateWithLifecycle()

    val privacyViewModel: com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.JournalPrivacyViewModel =
        viewModel(factory = com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.journalPrivacyViewModelFactory)
    val privacyState by privacyViewModel.state.collectAsStateWithLifecycle()

    val devViewModel: com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.DevDataViewModel =
        viewModel(factory = com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.devDataViewModelFactory)
    val devState by devViewModel.state.collectAsStateWithLifecycle()
    val appInfo = androidx.compose.ui.platform.LocalContext.current.applicationInfo
    val isDebugBuild = (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

    var showSpeciesSearch by remember { mutableStateOf(false) }
    var showMapSearch by remember { mutableStateOf(false) }
    var showMapFilters by remember { mutableStateOf(false) }

    // Temporary authentication navigation
    val startRoute = remember {
        if (authState is AuthState.SignedIn) {
            MAIN_ROUTE
        } else {
            AUTH_ROUTE
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()

    val currentDestination =
        backStackEntry?.destination?.route ?: Screen.Map.destination

    // Show the bottom bar only inside the main app
    val showBottomBar =
        backStackEntry?.destination?.hierarchy?.any {
            it.route == MAIN_ROUTE
        } ?: (startRoute == MAIN_ROUTE)

    AuthNavigationEffect(navController, authState)

    Scaffold(
        topBar = {
            if (showBottomBar) {
                Column(
                    modifier = Modifier.statusBarsPadding()
                ) {
                    AppHeader(
                    unreadNotifications = unreadNotifications,
                    onMarkAllRead = notificationsViewModel::onMarkAllRead,
                    canMarkAllRead = notificationsState.unreadCount > 0,
                    onGameClick = {
                        navController.navigate(Screen.Games.destination)
                    },
                    onCreateTrailClick = {
                        navController.navigate(Screen.TrailWizard.destination)
                    },
                    onViewTrailsClick = {
                        navController.navigate(Screen.AllTrails.destination) {
                            launchSingleTop = true
                        }
                    },
                    onSpeciesClick = {
                        navController.navigate(Screen.Species.destination) {
                            launchSingleTop = true
                        }
                    },
                        accountMenu = if (currentDestination == Screen.Profile.destination) {
                            {
                                IconButton(
                                    onClick = {
                                        navController.navigate(Screen.Settings.destination) {
                                            launchSingleTop = true
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = "Open settings",
                                        tint = AppStyle.colors.textSecondary
                                    )
                                }
                            }
                        } else {
                            null
                        },

                    onSearchClick = {
                        when (currentDestination) {
                            Screen.Species.destination -> {
                                showSpeciesSearch = !showSpeciesSearch
                            }
                        }
                    },
                    onNotificationsClick = {
                        navController.navigate(Screen.Notifications.destination) {
                            launchSingleTop = true
                        }
                    },
                    onSignOut = onSignOut,
                    onMapSearchClick = {
                        showMapSearch = !showMapSearch
                        showMapFilters = false
                    },
                    onMapFilterClick = {
                        showMapFilters = !showMapFilters
                        showMapSearch = false
                    },
                    isJournal = currentDestination == Screen.Journal.destination,
                    isFeed = currentDestination == Screen.Feed.destination,
                    pageTitle = when (currentDestination) {
                        Screen.AdminDashboard.destination -> "Admin Dashboard"
                        Screen.AdminUserManagement.destination -> "User Management"
                        Screen.AdminReports.destination -> "Reports"
                        Screen.AdminModerationHistory.destination -> "Moderation History"
                        Screen.Journal.destination -> "Field Journal"
                        Screen.JournalCard.destination -> "Species Card"
                        Screen.JournalNew.destination -> "New Observation"
                        Screen.Species.destination -> "Species Search"
                        Screen.SpeciesDetails.destination -> "Species Details"
                        Screen.Map.destination -> "Map"
                        Screen.Feed.destination -> "Feed"
                        Screen.Notifications.destination -> "Notifications"
                        Screen.FollowRequests.destination -> "Follow requests"
                        Screen.Activity.destination -> "Activity"
                        Screen.AllTrails.destination -> "All Trails"
                        Screen.TrailDetail.destination -> "Trail Details"
                        Screen.Profile.destination -> "Profile"

                        Screen.VisitorJournal.destination -> "Species Cards"
                        Screen.VisitorCard.destination -> "Species Card"
                        Screen.Games.destination -> "Games"

                        Screen.ThemeSettings.destination -> "Theme"

                        Screen.BlockedUsers.destination -> "Blocked accounts"

                        else -> null
                    },
                    onBackClick = if (
                        currentDestination == Screen.BlockedUsers.destination ||
                        currentDestination == Screen.ThemeSettings.destination ||
                        currentDestination == Screen.Settings.destination ||
                        currentDestination == Screen.Species.destination ||
                        currentDestination == Screen.JournalCard.destination ||
                        currentDestination == Screen.JournalNew.destination ||
                        currentDestination == Screen.Notifications.destination ||
                        currentDestination == Screen.FollowRequests.destination ||
                        currentDestination == Screen.SpeciesDetails.destination ||
                        currentDestination == Screen.AllTrails.destination ||
                        currentDestination == Screen.TrailDetail.destination ||
                        currentDestination == Screen.VisitorJournal.destination ||
                        currentDestination == Screen.VisitorCard.destination ||
                        currentDestination == Screen.Games.destination ||
                        currentDestination == Screen.AdminDashboard.destination ||
                        currentDestination == Screen.AdminUserManagement.destination ||
                        currentDestination == Screen.AdminReports.destination ||
                        currentDestination == Screen.AdminModerationHistory.destination
                    ) {
                        { navController.popBackStack() }
                    } else {
                        null
                    }
                    )

                    if (activeUser.isSuspended) {
                        AccountSuspensionBanner()
                    }
                }
            }
        },
        bottomBar = {
            if (showBottomBar) {
                AppBottomBar(
                    currentDestination = currentDestination,
                    onNavigate = { screen ->
                        if (screen == Screen.Action) {
                            navController.navigate(Screen.Camera.destination) {
                                launchSingleTop = true
                            }
                        } else {
                            navController.navigate(screen.destination) {
                                popUpTo(Screen.Map.destination) {
                                    saveState = false
                                }
                                launchSingleTop = true
                                restoreState = false
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.padding(innerPadding)
        ) {

            // Authentication screens
            authGraph(navController)

            // Main application screens
            navigation(
                startDestination = Screen.Map.destination,
                route = MAIN_ROUTE
            ) {

                composable(Screen.Journal.destination) {
                    JournalScreen(
                        onOpenCard = { cardId ->
                            navController.navigate(Screen.JournalCard.route(cardId))
                        },

                        onNewObservation = {
                            navController.navigate(Screen.JournalNew.destination) {
                                launchSingleTop = true
                            }
                        },
                        onOpenSpecies = {
                            navController.navigate(Screen.Species.destination)
                        },
                    )
                }

                composable(Screen.Games.destination) {
                    GamificationMain()
                }

                composable(
                    route = Screen.JournalCard.destination,
                    arguments = listOf(
                        navArgument("cardId") {
                            type = NavType.StringType
                        }
                    ),
                ) { cardEntry ->
                    val cardId = requireNotNull(cardEntry.arguments?.getString("cardId"))
                    CardDetailScreen(
                        cardId = cardId,
                        onBack = { navController.popBackStack() },
                        onShare = { caption ->
                            navController.navigate(Screen.NewPost.route(caption)) {
                                launchSingleTop = true
                            }
                        },
                        onShowOnMap = { id ->
                            com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins.MapSpeciesRequest.set(id)
                            navController.navigate(Screen.Map.destination) {
                                popUpTo(Screen.Map.destination) { saveState = false }
                                launchSingleTop = true
                                restoreState = false
                            }
                        },
                    )
                }

                composable(Screen.JournalNew.destination) {
                    ObservationComposerScreen(
                        onSaved = { cardId ->
                            // Replace the form with the card it saved to, so Back returns to the journal.
                            navController.navigate(Screen.JournalCard.route(cardId)) {
                                popUpTo(Screen.JournalNew.destination) { inclusive = true }
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                // Map
                composable(Screen.Map.destination) {
                    MapScreen(
                        showSearch = showMapSearch,
                        showFilters = showMapFilters,
                        onNewObservation = {
                            navController.navigate(Screen.JournalNew.destination) {
                                launchSingleTop = true
                            }
                        },
                        onOpenCard = { cardId ->
                            navController.navigate(Screen.JournalCard.route(cardId))
                        },
                        onOpenTrail = { trailId ->
                            navController.navigate(Screen.TrailDetail.route(trailId))
                        },
                    )
                }

                // Activity
                composable(Screen.Activity.destination) {
                    ActivityScreen(
                        onViewTrails = {
                            navController.navigate(Screen.AllTrails.destination)
                        },
                        onOpenTrail = { id ->
                            navController.navigate(
                                Screen.TrailDetail.route(id)
                            )
                        }
                    )
                }

                // Species Search
                composable(Screen.Species.destination) {
                    SpeciesSearchScreen(
                        onBack = {
                            navController.popBackStack()
                        },
                        showSearchField = showSpeciesSearch,
                        onSpeciesClick = { speciesId ->
                            navController.navigate(
                                Screen.SpeciesDetails.route(speciesId)
                            )
                        }
                    )
                }

                // Species Details
                composable(Screen.SpeciesDetails.destination) { entry ->
                    val speciesId = entry.arguments
                        ?.getString("speciesId")
                        ?.toIntOrNull() ?: 0

                    SpeciesDetailsScreen(
                        speciesId = speciesId,
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                }

                // All Trails
                composable(Screen.AllTrails.destination) {
                    AllTrailsScreen(
                        onCreateTrail = {
                            navController.navigate(
                                Screen.TrailWizard.destination
                            )
                        },
                        onOpenTrail = { id ->
                            navController.navigate(
                                Screen.TrailDetail.route(id)
                            )
                        }
                    )
                }

                // Trail Wizard
                composable(Screen.TrailWizard.destination) {
                    TrailWizardScreen(
                        onSaved = { id ->
                            navController.navigate(
                                Screen.TrailDetail.route(id)
                            ) {
                                popUpTo(Screen.TrailWizard.destination) {
                                    inclusive = true
                                }
                            }
                        }
                    )
                }

                // Trail Details
                composable(Screen.TrailDetail.destination) { entry ->
                    val trailId =
                        entry.arguments?.getString("trailId").orEmpty()

                    TrailDetailScreen(
                        trailId = trailId,
                        onEdit = { id ->
                            navController.navigate(
                                Screen.TrailEdit.route(id)
                            )
                        },
                        onDeleted = {
                            navController.popBackStack()
                        }
                    )
                }

                // Feed
                composable(Screen.Feed.destination) {
                    FeedScreen(
                        onOpenNotifications = {
                            navController.navigate(
                                Screen.Notifications.destination
                            )
                        },
                        onSignOut = onSignOut,
                        onUserClick = { userId ->
                            val activeUserId = EhkoCache.activeUser.userId

                            if (activeUserId.isNotBlank() && userId == activeUserId) {
                                navController.navigate(Screen.Profile.destination) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(
                                    Screen.UserProfile.route(userId)
                                )
                            }
                        },
                        onNewPost = {
                            navController.navigate(Screen.NewPost.route()) {
                                launchSingleTop = true
                            }
                        },
                    )
                }

                // Trail Editing
                composable(Screen.TrailEdit.destination) { entry ->
                    TrailEditScreen(
                        trailId = entry.arguments
                            ?.getString("trailId")
                            .orEmpty(),
                        onSaved = {
                            navController.popBackStack()
                        }
                    )
                }

                // Notifications
                composable(Screen.Notifications.destination) {
                    NotificationsScreen(
                        onBack = {
                            navController.popBackStack()
                        },
                        onOpenFollowRequests = {
                            navController.navigate(Screen.FollowRequests.destination) {
                                launchSingleTop = true
                            }
                        },
                        onOpenUserProfile = { userId ->
                            if (userId == EhkoCache.activeUser.userId) {
                                navController.navigate(Screen.Profile.destination) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(Screen.UserProfile.route(userId)) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }

                // Displays incoming follow requests.
                composable(Screen.FollowRequests.destination) {
                    FollowRequestsScreen(
                        onOpenUserProfile = { userId ->
                            navController.navigate(
                                Screen.UserProfile.route(userId)
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                // Camera
                composable(Screen.Camera.destination) {
                    CameraScreen(
                        onPosted = {
                            navController.navigate(Screen.Feed.destination) {
                                popUpTo(Screen.Camera.destination) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                // New Post
                composable(
                    route = Screen.NewPost.destination,
                    arguments = listOf(
                        navArgument("caption") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    ),
                ) { postEntry ->
                    NewPostScreen(
                        onBack = {
                            navController.popBackStack()
                        },
                        initialCaption = postEntry.arguments?.getString("caption").orEmpty(),
                    )
                }

                composable(Screen.Profile.destination) {
                    ProfileScreen(
                        onSignOut = onSignOut,
                        onChangePassword = {
                            navController.navigate(Screen.ChangePassword.destination) {
                                launchSingleTop = true
                            }
                        },
                        onRequestUsernameChange = {
                            navController.navigate(Screen.UsernameChange.destination) {
                                launchSingleTop = true
                            }
                        },
                        onOpenFollowList = { username, listType ->
                            if (activeUser.isSignedIn) {
                                navController.navigate(
                                    Screen.FollowList.route(
                                        activeUser.userId,
                                        username,
                                        listType
                                    )
                                ) {
                                    launchSingleTop = true
                                }
                            }
                        },
                    )
                }

                composable(Screen.Settings.destination) {
                    SettingsScreen(
                        dev = if (isDebugBuild) {
                            com.comp350sec001group2.ekhoexplorer.ui.components.DevMenuSettings(
                                busy = devState.busy,
                                status = devState.status,
                                message = devState.message,
                                onReset = devViewModel::onReset,
                                onClear = devViewModel::onClear,
                                onMessageShown = devViewModel::onMessageShown
                            )
                        } else {
                            null
                        },

                        journal = JournalMenuSettings(
                            journalPrivate = privacyState.journalPrivate,
                            busy = privacyState.busy,
                            message = privacyState.message,
                            onSetPrivate = privacyViewModel::onSetPrivate,
                            onClearPins = privacyViewModel::onClearPins,
                            onMessageShown = privacyViewModel::onMessageShown
                        ),

                        username = profileUiState.username,

                        onOpenTheme = {
                            navController.navigate(Screen.ThemeSettings.destination) {
                                launchSingleTop = true
                            }
                        },

                        notificationEnabled = notificationsState.notificationsEnabled,
                        onNotificationEnabledChange = notificationsViewModel::onSetEnabled,

                        accountPrivate = profileUiState.isPrivate,
                        isSavingAccountPrivacy = profileUiState.isSavingPrivacy,
                        onAccountPrivacyChange = profileViewModel::setAccountPrivacy,
                        accountPrivacyError = profileUiState.privacyErrorMessage,
                        onRetryAccountPrivacy = profileUiState.privacyRetryTarget?.let { target ->
                            { profileViewModel.setAccountPrivacy(target) }
                        },
                        onAdminDashboard = if (
                            activeUser.isSignedIn && activeUser.isAdmin
                        ) {
                            {
                                navController.navigate(Screen.AdminDashboard.destination) {
                                    launchSingleTop = true
                                }
                            }
                        } else {
                            null
                        },

                        onChangePassword = {
                            navController.navigate(Screen.ChangePassword.destination) {
                                launchSingleTop = true
                            }
                        },

                        onRequestUsernameChange = {
                            navController.navigate(Screen.UsernameChange.destination) {
                                launchSingleTop = true
                            }
                        },

                        onOpenBlockedUsers = {
                            navController.navigate(Screen.BlockedUsers.destination) {
                                launchSingleTop = true
                            }
                        },
                        onSignOut = onSignOut
                    )
                }

                // Displays and manages the signed-in user's blocked accounts.
                composable(Screen.BlockedUsers.destination) { entry ->

                    val blockedUsersViewModel: BlockedUsersViewModel =
                        viewModel(
                            viewModelStoreOwner = entry,
                            factory = viewModelFactory {
                                initializer {
                                    BlockedUsersViewModel(
                                        container = app.container
                                    )
                                }
                            }
                        )

                    BlockedUsersScreen(
                        viewModel = blockedUsersViewModel
                    )
                }

                composable(Screen.ThemeSettings.destination) {
                    ThemeSettingsScreen(
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange
                    )
                }

                composable(Screen.UserProfile.destination) { entry ->
                    val userId = entry.arguments?.getString("userId").orEmpty()
                    UserProfileScreen(
                        userId = userId,
                        onBack = { navController.popBackStack() },
                        onOpenSpeciesCards = {
                            navController.navigate(Screen.VisitorJournal.route(userId))
                        },
                        onOpenFollowList = { username, listType ->
                            navController.navigate(
                                Screen.FollowList.route(
                                    userId,
                                    username,
                                    listType
                                )
                            ) {
                                launchSingleTop = true
                            }
                        },
                    )
                }

                composable(
                    route = Screen.FollowList.destination,
                    arguments = listOf(
                        navArgument("userId") {
                            type = NavType.StringType
                        },
                        navArgument("username") {
                            type = NavType.StringType
                        },
                        navArgument("listType") {
                            type = NavType.StringType
                        }
                    )
                ) { entry ->
                    val userId = entry.arguments?.getString("userId").orEmpty()
                    val username = entry.arguments?.getString("username").orEmpty()

                    val initialTab =
                        if (entry.arguments?.getString("listType") ==
                            FollowListType.FOLLOWING.name
                        ) {
                            FollowListType.FOLLOWING
                        } else {
                            FollowListType.FOLLOWERS
                        }

                    val followListViewModel: FollowListViewModel = viewModel(
                        viewModelStoreOwner = entry,
                        factory = viewModelFactory {
                            initializer {
                                FollowListViewModel(
                                    container = app.container,
                                    userId = userId,
                                    initialTab = initialTab
                                )
                            }
                        }
                    )

                    FollowListScreen(
                        viewModel = followListViewModel,
                        username = username,
                        onBack = {
                            navController.popBackStack()
                        },
                        onOpenUserProfile = { selectedUserId ->
                            if (selectedUserId == activeUser.userId) {
                                navController.navigate(Screen.Profile.destination) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(
                                    Screen.UserProfile.route(selectedUserId)
                                ) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }

                composable(
                    route = Screen.VisitorJournal.destination,
                    arguments = listOf(navArgument("userId") { type = NavType.StringType }),
                ) { entry ->
                    val ownerId = entry.arguments?.getString("userId").orEmpty()
                    com.comp350sec001group2.ekhoexplorer.ui.pages.journal.views.VisitorJournalScreen(
                        ownerId = ownerId,
                        onOpenCard = { cardId -> navController.navigate(Screen.VisitorCard.route(ownerId, cardId)) },
                    )
                }

                composable(
                    route = Screen.VisitorCard.destination,
                    arguments = listOf(
                        navArgument("userId") { type = NavType.StringType },
                        navArgument("cardId") { type = NavType.StringType },
                    ),
                ) { entry ->
                    com.comp350sec001group2.ekhoexplorer.ui.pages.journal.views.VisitorCardScreen(
                        ownerId = entry.arguments?.getString("userId").orEmpty(),
                        cardId = entry.arguments?.getString("cardId").orEmpty(),
                    )
                }

                composable(Screen.AdminDashboard.destination) {
                    if (activeUser.isSignedIn && activeUser.isAdmin) {
                        AdminDashboardScreen(
                            onUserManagement = {
                                navController.navigate(Screen.AdminUserManagement.destination)
                            },
                            onReports = {
                                navController.navigate(Screen.AdminReports.destination)
                            },
                            onModerationHistory = {
                                navController.navigate(Screen.AdminModerationHistory.destination)
                            }
                        )
                    } else {
                        Text("Access denied")
                    }
                }

                composable(Screen.AdminUserManagement.destination) {
                    if (activeUser.isSignedIn && activeUser.isAdmin) {
                        AdminUserManagementScreen()
                    } else {
                        Text("Access denied")
                    }
                }

                composable(Screen.AdminReports.destination) {
                    if (activeUser.isSignedIn && activeUser.isAdmin) {
                        AdminReportsScreen()
                    } else {
                        Text("Access denied")
                    }
                }


                composable(Screen.AdminModerationHistory.destination) {
                    if (activeUser.isSignedIn && activeUser.isAdmin) {
                        AdminModerationHistoryScreen()
                    } else {
                        Text("Access denied")
                    }
                }

                composable(Screen.UsernameChange.destination) {
                    UsernameChangeScreen(onBack = { navController.popBackStack() })
                }

                composable(Screen.ChangePassword.destination) {
                    ForgotPasswordScreen(
                        onBackToLogin = { navController.popBackStack() },
                        viewModel = viewModel(factory = changePasswordViewModelFactory),
                        title = "Change your password",
                        subtitle = "We will email a link to your account address so you can choose a new password.",
                        backLabel = "Back to settings",
                    )
                }
            }
        }
    }
}



@Composable
private fun AccountBannedScreen(
    onSignOut: () -> Unit,
    bannedViewModel: AccountBannedViewModel =
        viewModel(factory = accountBannedViewModelFactory)
) {
    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()
    val actionId = activeUser.lastStatusActionId

    var banReason by remember(activeUser.userId, actionId) {
        mutableStateOf<String?>(null)
    }

    var isLoading by remember(activeUser.userId, actionId) {
        mutableStateOf(true)
    }

    LaunchedEffect(activeUser.userId, actionId, activeUser.accountStatusVerified) {
        if (actionId != null && activeUser.accountStatusVerified) {
            do {
                banReason = bannedViewModel.getBanReason(actionId)
                isLoading = false

                if (banReason == null) {
                    delay(30000L)
                }
            } while (banReason == null)
        } else {
            isLoading = false
        }
    }
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Column(
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Account Banned",
                style = androidx.compose.material3.MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Your account has been permanently banned.",
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Text(
                text = when {
                    isLoading -> "Retrieving ban reason..."
                    banReason != null -> "Reason: $banReason"
                    else -> "Unable to retrieve your ban reason. Please check your internet connection and try again."
                },
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            if (actionId != null && activeUser.accountStatusVerified) {
                androidx.compose.runtime.key(activeUser.userId, actionId) {
                    BanAppealSection(
                        userId = activeUser.userId,
                        actionId = actionId,
                        bannedViewModel = bannedViewModel
                    )
                }
            }

            androidx.compose.material3.Button(onClick = onSignOut) {
                Text("Sign Out")
            }
        }
    }
}


@Composable
private fun BanAppealSection(
    userId: String,
    actionId: String,
    bannedViewModel: AccountBannedViewModel,
) {
    val scope = rememberCoroutineScope()

    var appeal by remember { mutableStateOf<BanAppealRequest?>(null) }
    var loading by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null

        try {
            appeal = withTimeout(15000L) {
                bannedViewModel.getBanAppeal(userId, actionId)
            }
        } catch (e: TimeoutCancellationException) {
            error = "Unable to retrieve your appeal status."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "Unable to retrieve your appeal status."
        } finally {
            loading = false
        }
    }

    when {
        loading -> Text("Checking appeal status...")

        submitting -> Text("Submitting appeal...")

        error != null -> {
            Text(
                text = error.orEmpty(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            TextButton(onClick = { refresh++ }) {
                Text("Retry")
            }
        }

        appeal == null -> {
            androidx.compose.material3.Button(
                onClick = { showDialog = true }
            ) {
                Text("Request Review")
            }
        }

        appeal?.status == SupportRequestStatus.PENDING -> {
            Text(
                text = "Your appeal is awaiting admin review.",
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            TextButton(onClick = { refresh++ }) {
                Text("Check Status")
            }
        }

        appeal?.status == SupportRequestStatus.REJECTED -> {
            Text("Your appeal was reviewed and denied.")

            appeal?.adminNote?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }

        appeal?.status == SupportRequestStatus.APPROVED -> {
            Text("Your appeal has been approved.")
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!submitting) showDialog = false
            },
            title = { Text("Request Account Review") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text("Explain why your account should be reviewed.")

                    OutlinedTextField(
                        value = reason,
                        onValueChange = {
                            if (it.length <= 500) reason = it
                        },
                        label = { Text("Explanation") },
                        supportingText = { Text("${reason.length}/500") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = reason.isNotBlank() && !submitting,
                    onClick = {
                        submitting = true
                        showDialog = false

                        scope.launch {
                            try {
                                withTimeout(15000L) {
                                    bannedViewModel.submitBanAppeal(
                                        userId,
                                        actionId,
                                        reason
                                    )
                                }

                                reason = ""
                                refresh++
                            } catch (e: TimeoutCancellationException) {
                                error = "Submission could not be confirmed. Check your appeal status."
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                error = "Unable to confirm submission. Check your appeal status."
                            } finally {
                                submitting = false
                            }
                        }
                    }
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
