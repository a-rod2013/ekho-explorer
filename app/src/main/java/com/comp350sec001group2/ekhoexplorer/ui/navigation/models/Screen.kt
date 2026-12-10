package com.comp350sec001group2.ekhoexplorer.ui.navigation.models

import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.FollowListType

sealed class Screen(
    val destination: String,
    val title: String
) {
    // add new navigation screens with a destination and title
    // main navigation tabs
    data object Journal : Screen(
        destination = "journal",
        title = "Journal"
    )

    data object JournalCard : Screen(
        destination = "journal/card/{cardId}",
        title = "Species Card"
    ) {
        fun route(cardId: String): String = "journal/card/${android.net.Uri.encode(cardId)}"
    }

    data object JournalNew : Screen(
        destination = "journal/new",
        title = "New Observation"
    )

    data object VisitorJournal : Screen(
        destination = "journal/user/{userId}",
        title = "Species Cards"
    ) {
        fun route(userId: String): String = "journal/user/${android.net.Uri.encode(userId)}"
    }

    data object VisitorCard : Screen(
        destination = "journal/user/{userId}/card/{cardId}",
        title = "Species Card"
    ) {
        fun route(userId: String, cardId: String): String =
            "journal/user/${android.net.Uri.encode(userId)}/card/${android.net.Uri.encode(cardId)}"
    }

    data object Games : Screen (
        destination = "games",
        title = "Games"
    )

    data object Map : Screen(
        destination = "map",
        title = "Map"
    )
    data object Activity : Screen(
        destination = "activity",
        title = "Activity"
    )
    data object Action : Screen(
        destination = "action",
        title = "Camera"
    )
    data object Feed : Screen(
        destination = "feed",
        title = "Feed"
    )

    data object Profile : Screen(
        destination = "profile",
        title = "Profile"
    )

    data object Settings : Screen(
        destination = "settings",
        title = "Settings"
    )

    data object BlockedUsers : Screen(
        destination = "blocked_users",
        title = "Blocked accounts"
    )

    data object ThemeSettings: Screen(
        destination = "theme_settings",
        title = "Theme"
    )

    // Opened when tapping a user's avatar / username in the feed
    data object UserProfile : Screen(
        destination = "userProfile/{userId}",
        title = "User Profile"
    ) {
        fun route(userId: String) = "userProfile/$userId"
    }

    // Opened when tapping a user's followers or following count.
    data object FollowList : Screen(
        destination = "followList/{userId}/{username}/{listType}",
        title = "Followers and Following"
    ) {
        fun route(
            userId: String,
            username: String,
            listType: FollowListType
        ): String =
            "followList/${android.net.Uri.encode(userId)}/${android.net.Uri.encode(username)}/${listType.name}"
    }

    data object AdminDashboard : Screen(
        destination = "adminDashboard",
        title = "Admin Dashboard"
    )

    data object AdminUserManagement : Screen(
        destination = "adminUserManagement",
        title = "User Management"
    )

    data object AdminReports : Screen(
        destination = "adminReports",
        title = "Reports"
    )


    data object AdminModerationHistory : Screen(
        destination = "adminModerationHistory",
        title = "Moderation History"
    )

    // Opened from the settings menu on the profile page
    data object UsernameChange : Screen(
        destination = "usernameChange",
        title = "Change username"
    )

    data object ChangePassword : Screen(
        destination = "changePassword",
        title = "Change password"
    )
    // additional screens outside the main navigation bar
    data object Species : Screen(
        destination = "Species",
        title = "Species"
    )
    data object SpeciesDetails : Screen(
        destination = "species/{speciesId}",
        title = "Species Details"
    ) {
        fun route(speciesId: Int) = "species/$speciesId"
    }

    data object Notifications : Screen(
        destination = "notifications",
        title = "Notifications"
    )

    data object FollowRequests : Screen(
        destination = "follow_requests",
        title = "Follow requests"
    )

    // Feed post creation
    data object NewPost : Screen(
        destination = "newPost?caption={caption}",
        title = "New post"
    ) {
        fun route(caption: String = ""): String =
            if (caption.isEmpty()) "newPost" else "newPost?caption=${android.net.Uri.encode(caption)}"
    }

    // Trails
    data object AllTrails : Screen(
        destination = "trails",
        title = "Trails"
    )

    data object TrailWizard : Screen(
        destination = "trailWizard",
        title = "Create a trail"
    )

    data object TrailDetail : Screen(
        destination = "trail/{trailId}",
        title = "Trail"
    ) {
        fun route(trailId: String) = "trail/$trailId"
    }

    data object TrailEdit : Screen(
        destination = "trail/{trailId}/edit",
        title = "Edit trail"
    ) {
        fun route(trailId: String) = "trail/$trailId/edit"
    }

    data object Camera : Screen(
        destination = "camera",
        title = "Camera"
    )
}
