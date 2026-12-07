package com.comp350sec001group2.ekhoexplorer.Business.Database.Models

import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentData
import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader
import java.util.Date

data class UserProfile(
    val userId: String,
    val username: String,
    val bio: String = "",
    val createdAt: Date? = null,
    val permission: String = "user",
    val accountStatus: String = "active",
    val suspendedUntil: Date? = null,
    val isFlagged: Boolean = false,
    val lastStatusActionId: String? = null,
    val isPrivate: Boolean = false,
    val privacySyncPending: Boolean = false,
) {
    val effectiveAccountStatus: String
        get() = if (
            accountStatus == "suspended" &&
            suspendedUntil?.let {
                it.time <= System.currentTimeMillis()
            } == true
        ) "active" else accountStatus
}

object UserProfileFields {
    const val COLLECTION = "users"
    const val USERNAME = "username"
    const val USERNAME_LOWER = "usernameLower"
    const val CREATED_AT = "createdAt"
    const val BIO = "bio"
    const val PERMISSION = "permission"
    const val ACCOUNT_STATUS = "accountStatus"
    const val SUSPENDED_UNTIL = "suspendedUntil"
    const val IS_PRIVATE = "isPrivate"
    const val PRIVACY_SYNC_PENDING = "privacySyncPending"
}

object UserProfileMapper : DocumentReader<UserProfile> {
    override fun read(doc: DocumentData) = UserProfile(
        userId = doc.id,
        username = doc.string(UserProfileFields.USERNAME),
        bio = doc.stringOrNull(UserProfileFields.BIO) ?: "",
        createdAt = doc.dateOrNull(UserProfileFields.CREATED_AT),
        permission = doc.stringOrNull(UserProfileFields.PERMISSION) ?: "user",
        accountStatus = doc.stringOrNull(UserProfileFields.ACCOUNT_STATUS) ?: "active",
        suspendedUntil = doc.dateOrNull(UserProfileFields.SUSPENDED_UNTIL),
        lastStatusActionId = doc.stringOrNull("lastStatusActionId"),
        isPrivate = doc.booleanOrNull(UserProfileFields.IS_PRIVATE) ?: false,
        privacySyncPending = doc.booleanOrNull(UserProfileFields.PRIVACY_SYNC_PENDING) ?: false,
    )
}
