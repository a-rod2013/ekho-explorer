package com.comp350sec001group2.ekhoexplorer.ui.navigation.views

import com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.views.FollowRequestsScreen
import com.comp350sec001group2.ekhoexplorer.ui.pages.settings.views.ThemeSettingsScreen
import com.comp350sec001group2.ekhoexplorer.ui.components.JournalMenuSettings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.comp350sec001group2.ekhoexplorer.ui.theme.ThemeMode
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.comp350sec001group2.ekhoexplorer.ui.pages.settings.views.SettingsScreen
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle


@Composable
fun AppNavigation(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    sessionViewModel: SessionViewModel = viewModel(factory = sessionViewModelFactory),
) {
    val authState by sessionViewModel.authState.collectAsStateWithLifecycle()

    if (authState is AuthState.Checking) {
        SplashScreen()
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


        floatingActionButton = {
            if (currentDestination == Screen.Feed.destination) {
                androidx.compose.material3.Button(
                    onClick = {
                        navController.navigate(
                            Screen.UserProfile.route("X9f1ZUoshd7lnXvqTpCZdi7baInJ")
                        )
                    }
                ) {
                    androidx.compose.material3.Text("Test Private Profile")
                }
            }
        },


        topBar = {
            if (showBottomBar) {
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

                        else -> null
                    },
                    onBackClick = if (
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
                        currentDestination == Screen.Games.destination
                    ) {
                        { navController.popBackStack() }
                    } else {
                        null
                    }
                )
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
                    )
                }

                composable(Screen.Settings.destination) {
                    SettingsScreen(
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
                        onSignOut = onSignOut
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
                        onOpenSpeciesCards = { navController.navigate(Screen.VisitorJournal.route(userId)) },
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

