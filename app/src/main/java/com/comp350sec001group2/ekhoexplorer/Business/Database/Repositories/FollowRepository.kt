
package com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories

import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowerIdsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowingIdsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.SetFollowCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.SetFollowPostNotificationsCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequest
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationType
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowPostNotificationsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowRequestEventIdQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowStatsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetIncomingFollowRequestsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.IsFollowingQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.IsFollowRequestPendingQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.FollowStats
import com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions.CancelFollowRequestTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions.CreateFollowRequestTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions.ResolveFollowRequestTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Notifications.NotificationService

class FollowRepository(
    private val service: FirestoreService,
    private val notifications: NotificationService
) {

    suspend fun setFollowing(targetUserId: String, follow: Boolean) {
        val me = EhkoCache.activeUser

        require(me.isSignedIn)
        require(!follow || me.canInteract) {
            "Following users is temporarily restricted."
        }
        require(targetUserId.isNotBlank())
        require(me.userId != targetUserId)

        // First, perform the follow or unfollow operation.
        service.execute(
            SetFollowCommand(me.userId, targetUserId, follow)
        )

        // Notify the recipient after a successful public follow.
        if (follow) {
            notifications.send(
                type = NotificationType.FOLLOW,
                recipientId = targetUserId
            )
        }
    }

    // Creates a pending follow request and notifies the recipient.
    suspend fun sendFollowRequest(targetUserId: String): String {
        val me = EhkoCache.activeUser

        require(me.isSignedIn)
        require(targetUserId.isNotBlank())
        require(me.userId != targetUserId)

        // Atomically create the request and obtain its saved event ID.
        val eventId = service.execute(
            CreateFollowRequestTransaction(
                followerId = me.userId,
                followingId = targetUserId
            )
        )

        // Notify the private-account owner about the new request.
        notifications.send(
            type = NotificationType.FOLLOW_REQUEST,
            recipientId = targetUserId,
            eventId = eventId
        )

        return eventId
    }

    suspend fun approveFollowRequest(requesterId: String, eventId: String) {
        val me = EhkoCache.activeUser

        require(me.isSignedIn)
        require(requesterId.isNotBlank())
        require(eventId.isNotBlank())
        require(me.userId != requesterId)

        service.execute(
            ResolveFollowRequestTransaction(
                followerId = requesterId,
                followingId = me.userId,
                eventId = eventId,
                approve = true
            )
        )

        // Notify the requester after their request is approved.
        notifications.send(
            type = NotificationType.FOLLOW_REQUEST_ACCEPTED,
            recipientId = requesterId,
            eventId = eventId
        )
    }


    // Declines the selected request and removes its notification atomically.
    suspend fun rejectFollowRequest(requesterId: String, eventId: String) {
        val me = EhkoCache.activeUser
        require(me.isSignedIn)
        require(requesterId.isNotBlank())
        require(eventId.isNotBlank())
        require(me.userId != requesterId)

        service.execute(
            ResolveFollowRequestTransaction(
                followerId = requesterId,
                followingId = me.userId,
                eventId = eventId,
                approve = false
            )
        )
    }

    // Cancels the selected request and removes its notification atomically.
    suspend fun cancelFollowRequest(targetUserId: String, eventId: String) {
        val me = EhkoCache.activeUser
        require(me.isSignedIn)
        require(targetUserId.isNotBlank())
        require(eventId.isNotBlank())
        require(me.userId != targetUserId)

        service.execute(
            CancelFollowRequestTransaction(
                followerId = me.userId,
                followingId = targetUserId,
                eventId = eventId
            )
        )
    }

    suspend fun isFollowing(targetUserId: String): Boolean {
        val me = EhkoCache.activeUser

        if (!me.isSignedIn || me.userId == targetUserId) return false

        return service.execute(
            IsFollowingQuery(me.userId, targetUserId)
        )
    }

    // Checks if the signed-in user has requested to follow another account.
    suspend fun isFollowRequestPending(targetUserId: String): Boolean {
        val me = EhkoCache.activeUser

        if (!me.isSignedIn || me.userId == targetUserId) {
            return false
        }

        return service.execute(
            IsFollowRequestPendingQuery(
                followerId = me.userId,
                followingId = targetUserId
            )
        )
    }

    // Retrieves the current user's pending follow-request event ID.
    suspend fun getPendingFollowRequestEventId(
        targetUserId: String
    ): String? {
        val me = EhkoCache.activeUser

        require(me.isSignedIn)
        require(targetUserId.isNotBlank())
        require(me.userId != targetUserId)

        return service.execute(
            GetFollowRequestEventIdQuery(
                followerId = me.userId,
                followingId = targetUserId
            )
        )
    }

    // Retrieves pending requests to follow the signed-in user's account.
    suspend fun getIncomingFollowRequests(): List<FollowRequest> {
        val me = EhkoCache.activeUser

        require(me.isSignedIn)

        return service.execute(
            GetIncomingFollowRequestsQuery(me.userId)
        )
    }

    // Returns the IDs of accounts the signed-in user follows.
    suspend fun getFollowingIds(): List<String> {
        val me = EhkoCache.activeUser

        require(me.isSignedIn)

        return service.execute(
            GetFollowingIdsQuery(me.userId)
        )
    }

    // Returns the IDs of accounts that follow the specified user.
    suspend fun getFollowerIds(userId: String): List<String> {
        require(EhkoCache.activeUser.isSignedIn)
        require(userId.isNotBlank())

        return service.execute(
            GetFollowerIdsQuery(userId)
        )
    }

    // Returns the IDs of accounts the specified user follows.
    suspend fun getFollowingIds(userId: String): List<String> {
        require(EhkoCache.activeUser.isSignedIn)
        require(userId.isNotBlank())

        return service.execute(
            GetFollowingIdsQuery(userId)
    suspend fun getPostNotificationsEnabled(
        targetUserId: String,
    ): Boolean? {
        val me = EhkoCache.activeUser

        require(me.isSignedIn)
        require(targetUserId.isNotBlank())
        require(me.userId != targetUserId)

        return service.execute(
            GetFollowPostNotificationsQuery(
                followerId = me.userId,
                followingId = targetUserId,
            ),
        )
    }

    suspend fun setPostNotificationsEnabled(
        targetUserId: String,
        enabled: Boolean,
    ) {
        val me = EhkoCache.activeUser

        require(me.isSignedIn)
        require(targetUserId.isNotBlank())
        require(me.userId != targetUserId)

        service.execute(
            SetFollowPostNotificationsCommand(
                followerId = me.userId,
                followingId = targetUserId,
                enabled = enabled,
            ),
        )
    }

    suspend fun getStats(userId: String): FollowStats {
        return service.execute(GetFollowStatsQuery(userId))
    }
}
