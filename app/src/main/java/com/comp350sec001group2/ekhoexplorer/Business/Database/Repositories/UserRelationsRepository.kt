package com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories

import com.comp350sec001group2.ekhoexplorer.Business.Cache.ActiveUser
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.RemoveUserRelationCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.SetUserRelationCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.RelationType
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfile
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowersQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetUserProfileQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetUserRelationsQuery

/** Blocking users, hiding their posts, and following friends. */
interface UserRelationsRepository {
    /** Fills the active user's blocked / hidden / following lists from the database. Call after sign-in. */
    suspend fun load()

    /** Hide this user's posts and comments. */
    suspend fun block(targetUserId: String)

    /** Hide this user's posts. Their comments stay visible. */
    suspend fun hidePostsFrom(targetUserId: String)

    /** Follow a user. */
    suspend fun follow(targetUserId: String)

    /** Unfollow a user. */
    suspend fun unfollow(targetUserId: String)

    /** Fetches profiles of all followed users, ordered alphabetically by username. */
    suspend fun getFollowingProfiles(): List<UserProfile>

    /** Returns total number of users following [userId]. */
    suspend fun getFollowersCount(userId: String): Int

    /** Fetches profiles of all users following [userId], ordered alphabetically by username. */
    suspend fun getFollowerProfiles(userId: String): List<UserProfile>
}

class FirestoreUserRelationsRepository(
    private val service: FirestoreService,
) : UserRelationsRepository {

    override suspend fun load() {
        val me = EhkoCache.activeUser
        if (!me.isSignedIn) return
        val relations = service.execute(GetUserRelationsQuery(me.userId))
        EhkoCache.updateActiveUser { user ->
            user.copy(
                blockedUserIds = relations.filter { it.type == RelationType.BLOCKED }.mapTo(HashSet()) { it.targetUserId },
                hiddenUserIds = relations.filter { it.type == RelationType.HIDDEN }.mapTo(HashSet()) { it.targetUserId },
                following = relations.filter { it.type == RelationType.FOLLOWING }.mapTo(HashSet()) { it.targetUserId },
            )
        }
    }

    override suspend fun block(targetUserId: String) = set(targetUserId, RelationType.BLOCKED)

    override suspend fun hidePostsFrom(targetUserId: String) = set(targetUserId, RelationType.HIDDEN)

    override suspend fun follow(targetUserId: String) {
        val me = EhkoCache.activeUser
        if (!me.isSignedIn || targetUserId == me.userId || targetUserId in me.following) return

        EhkoCache.updateActiveUser { user -> user.copy(following = user.following + targetUserId) }
        try {
            service.execute(SetUserRelationCommand(me.userId, targetUserId, RelationType.FOLLOWING))
        } catch (e: Exception) {
            EhkoCache.updateActiveUser { user -> user.copy(following = user.following - targetUserId) }
            throw e
        }
    }

    override suspend fun unfollow(targetUserId: String) {
        val me = EhkoCache.activeUser
        if (!me.isSignedIn || targetUserId == me.userId || targetUserId !in me.following) return

        EhkoCache.updateActiveUser { user -> user.copy(following = user.following - targetUserId) }
        try {
            service.execute(RemoveUserRelationCommand(me.userId, targetUserId, RelationType.FOLLOWING))
        } catch (e: Exception) {
            EhkoCache.updateActiveUser { user -> user.copy(following = user.following + targetUserId) }
            throw e
        }
    }

    override suspend fun getFollowingProfiles(): List<UserProfile> {
        val me = EhkoCache.activeUser
        if (!me.isSignedIn || me.following.isEmpty()) return emptyList()

        val profiles = me.following.mapNotNull { targetId ->
            try {
                service.execute(GetUserProfileQuery(targetId))
            } catch (e: Exception) {
                null
            }
        }

        return profiles.sortedBy { it.username.lowercase() }
    }

    override suspend fun getFollowersCount(userId: String): Int {
        if (userId.isBlank()) return 0
        return try {
            val relations = service.execute(GetFollowersQuery(userId))
            relations.size
        } catch (e: Exception) {
            0
        }
    }

    override suspend fun getFollowerProfiles(userId: String): List<UserProfile> {
        if (userId.isBlank()) return emptyList()

        val relations = try {
            service.execute(GetFollowersQuery(userId))
        } catch (e: Exception) {
            emptyList()
        }

        val profiles = relations.mapNotNull { relation ->
            try {
                service.execute(GetUserProfileQuery(relation.ownerId))
            } catch (e: Exception) {
                null
            }
        }

        return profiles.sortedBy { it.username.lowercase() }
    }

    // Update the cache immediately, redirect, and then confirm with the database.
    private suspend fun set(targetUserId: String, type: RelationType) {
        val me = EhkoCache.activeUser
        if (!me.isSignedIn || targetUserId == me.userId) return

        val alreadyDone = when (type) {
            RelationType.BLOCKED -> targetUserId in me.blockedUserIds
            RelationType.HIDDEN -> targetUserId in me.hiddenUserIds
            RelationType.FOLLOWING -> targetUserId in me.following
        }
        if (alreadyDone) return

        EhkoCache.updateActiveUser { user -> user.with(type, targetUserId) }
        try {
            service.execute(SetUserRelationCommand(me.userId, targetUserId, type))
        } catch (e: FirestoreException) {
            EhkoCache.updateActiveUser { user -> user.without(type, targetUserId) }   // undo
            throw e
        }
    }

    private fun ActiveUser.with(type: RelationType, id: String) =
        when (type) {
            RelationType.BLOCKED -> copy(blockedUserIds = blockedUserIds + id)
            RelationType.HIDDEN -> copy(hiddenUserIds = hiddenUserIds + id)
            RelationType.FOLLOWING -> copy(following = following + id)
        }

    private fun ActiveUser.without(type: RelationType, id: String) =
        when (type) {
            RelationType.BLOCKED -> copy(blockedUserIds = blockedUserIds - id)
            RelationType.HIDDEN -> copy(hiddenUserIds = hiddenUserIds - id)
            RelationType.FOLLOWING -> copy(following = following - id)
        }
}
