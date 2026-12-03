package com.comp350sec001group2.ekhoexplorer.Business.Cache

data class UserSettings(
    /** Master switch for in-app notifications. */
    val notificationsEnabled: Boolean = true,
)

data class ActiveUser(
    val userId: String,
    val userName: String,
    val avatarUrl: String? = null,
    val settings: UserSettings = UserSettings(),
    val blockedUserIds: Set<String> = emptySet(),
    val hiddenUserIds: Set<String> = emptySet(),
    val isAdmin: Boolean = false,
    val following: Set<String> = emptySet(),
    val accountStatus: String = "active",
    val suspendedUntil: Long? = null,
    val accountStatusVerified: Boolean = false,
    val lastStatusActionId: String? = null
) {
    val isSignedIn: Boolean get() = userId.isNotEmpty()

    val isSuspended: Boolean
        get() = accountStatus == "suspended" &&
            (suspendedUntil == null ||
                suspendedUntil > System.currentTimeMillis())

    val isBanned: Boolean
        get() = accountStatus == "banned"

    val canInteract: Boolean
        get() = isSignedIn &&
            accountStatusVerified &&
            !isSuspended &&
            !isBanned

    fun isBlocked(userId: String): Boolean = userId in blockedUserIds

    fun hidesPostsFrom(userId: String): Boolean = userId in blockedUserIds || userId in hiddenUserIds

    companion object {
        val SignedOut = ActiveUser(userId = "", userName = "")
    }
}
