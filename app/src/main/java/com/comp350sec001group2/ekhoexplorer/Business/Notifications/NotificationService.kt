package com.comp350sec001group2.ekhoexplorer.Business.Notifications

import android.util.Log
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.RetractNotificationCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.SendNotificationCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationType
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetPostAuthorQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Pager
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowerIdsPageQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetPostQuery

/**
 * The one way to notify someone. Call it after the action that causes the notification succeeded.
 *
 *     notifications.send(NotificationType.POST_LIKE, postId = post.id, preview = post.caption, recipientId = post.userId)
 *     notifications.retract(NotificationType.POST_LIKE, postId = post.id, recipientId = post.userId)
 *
 * The actor is always the active user ([EhkoCache.activeUser]). The service
 *  - never notifies you about your own actions,
 *  - uses a fixed id per (type, post / comment, actor), so liking twice never makes two entries,
 *  - never throws: a failed notification is logged and dropped.
 *
 * To add a new kind of notification, add a [NotificationType] and an id rule in [idFor], then call [send].
 */
class NotificationService(private val service: FirestoreService) {

    /**
     * @param preview start of the post caption / comment text the notification is about.
     * @param commentId required for COMMENT_LIKE (the liked comment) and POST_COMMENT (the new comment).
     * @param recipientId who to notify. Leave null to notify the author of [postId] (costs one read).
     */
    suspend fun send(
        type: NotificationType,
        postId: String = "",
        preview: String = "",
        commentId: String? = null,
        recipientId: String? = null,
        eventId: String? = null,
    ) {
        val actor = EhkoCache.activeUser
        if (!actor.isSignedIn) return
        try {
            val recipient = recipientId ?: service.execute(GetPostAuthorQuery(postId))
            if (recipient.isNullOrEmpty() || recipient == actor.userId) return
            service.execute(
                SendNotificationCommand(
                    recipientId = recipient,
                    notificationId = idFor(type, postId, commentId, actor.userId, eventId),
                    type = type,
                    actorId = actor.userId,
                    actorName = actor.userName,
                    actorAvatarUrl = actor.avatarUrl,
                    postId = postId,
                    commentId = commentId,
                    preview = preview,
                ),
            )
        } catch (e: FirestoreException) {
            Log.w(TAG, "Could not send $type notification: ${e.kind}", e)
        }
    }

    /**
     * Notifies approved followers after a feed post has been committed.
     * Delivery is best effort, matching the existing notification service.
     */
    suspend fun notifyFollowersOfPost(
        postId: String,
        authorId: String,
    ) {
        val actor = EhkoCache.activeUser
        if (!actor.isSignedIn || actor.userId != authorId) return

        try {
            val post = service.execute(GetPostQuery(postId)) ?: return
            if (post.userId != authorId) return

            val followers = Pager { cursor ->
                service.execute(
                    GetFollowerIdsPageQuery(
                        authorId = authorId,
                        after = cursor,
                    ),
                )
            }

            while (followers.hasMore) {
                val activeUser = EhkoCache.activeUser
                if (!activeUser.isSignedIn ||
                    activeUser.userId != authorId
                ) return

                val recipients = followers.loadNext()

                for (recipientId in recipients) {
                    val currentUser = EhkoCache.activeUser
                    if (!currentUser.isSignedIn ||
                        currentUser.userId != authorId
                    ) return

                    if (recipientId.isBlank() ||
                        recipientId == authorId
                    ) continue

                    send(
                        type = NotificationType.FOLLOWED_POST,
                        postId = postId,
                        preview = post.caption,
                        recipientId = recipientId,
                    )
                }
            }
        } catch (e: FirestoreException) {
            Log.w(
                TAG,
                "Could not finish follower notifications for post $postId",
                e,
            )
        }
    }

    /** Takes back a notification, i.e. because the like that caused it was removed. */
    suspend fun retract(
        type: NotificationType,
        postId: String,
        commentId: String? = null,
        recipientId: String,
        eventId: String? = null,
    ) {
        val actor = EhkoCache.activeUser
        if (!actor.isSignedIn || recipientId.isEmpty() || recipientId == actor.userId) return
        try {
            service.execute(
                RetractNotificationCommand(
                    recipientId = recipientId,
                    notificationId = idFor(
                        type = type,
                        postId = postId,
                        commentId = commentId,
                        actorId = actor.userId,
                        eventId = eventId,
                    ),
                    actorId = actor.userId,
                ),
            )
        } catch (e: FirestoreException) {
            Log.w(TAG, "Could not retract $type notification: ${e.kind}", e)
        }
    }

    private fun idFor(
        type: NotificationType,
        postId: String,
        commentId: String?,
        actorId: String,
        eventId: String?,
    ): String {

        // Every follow-request notification must identify a request lifecycle.
        if (type == NotificationType.FOLLOW_REQUEST) {
            require(!eventId.isNullOrBlank()) {
                "FOLLOW_REQUEST requires an eventId"
            }
        }

        val base = when (type) {
            NotificationType.FOLLOWED_POST ->
                NotificationFields.followedPostId(postId, actorId)
            NotificationType.POST_REMOVED,
            NotificationType.PHOTO_REMOVED ->
                error("Moderation notifications require a moderation transaction")
            NotificationType.POST_LIKE ->
                NotificationFields.postLikeId(postId, actorId)

            NotificationType.POST_DISLIKE ->
                NotificationFields.postDislikeId(postId, actorId)

            NotificationType.COMMENT_LIKE ->
                NotificationFields.commentLikeId(
                    requireNotNull(commentId),
                    actorId,
                )

            NotificationType.COMMENT_DISLIKE ->
                NotificationFields.commentDislikeId(
                    requireNotNull(commentId),
                    actorId,
                )

            NotificationType.POST_COMMENT ->
                NotificationFields.postCommentId(
                    requireNotNull(commentId),
                )

            NotificationType.COMMENT_REPLY ->
                NotificationFields.commentReplyId(
                    requireNotNull(commentId),
                )

            NotificationType.FOLLOW ->
                NotificationFields.followId(actorId)

            NotificationType.FOLLOW_REQUEST ->
                NotificationFields.followRequestId(actorId)

            NotificationType.FOLLOW_REQUEST_ACCEPTED ->
                NotificationFields.followAcceptedId(actorId)

        }

        // Null retains the original ID format for older vote retractions.
        return if (eventId == null) {
            base
        } else {
            "${base}_event_$eventId"
        }
    }

    private companion object { const val TAG = "NotificationService" }
}
