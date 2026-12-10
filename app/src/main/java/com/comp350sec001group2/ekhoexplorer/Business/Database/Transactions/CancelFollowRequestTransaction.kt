package com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.TransactionScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequestFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationFields

// Cancels only the request identified by the UI's original event ID.
class CancelFollowRequestTransaction(
    private val followerId: String,
    private val followingId: String,
    private val eventId: String
) : FirestoreTransaction<Unit>() {

    override fun run(tx: TransactionScope) {
        val activeUser = EhkoCache.activeUser

        if (!activeUser.isSignedIn || activeUser.userId != followerId) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Only the requester may cancel this request"
            )
        }

        require(followerId.isNotBlank())
        require(followingId.isNotBlank())
        require(eventId.isNotBlank())
        require(followerId != followingId)

        val requestDocument = tx.db.document(
            FollowRequestFields.COLLECTION,
            FollowRequestFields.documentId(followerId, followingId)
        )

        // All reads occur before any writes, as Firestore transactions require.
        val snapshot = tx.read(requestDocument)
        if (!snapshot.exists() ||
            snapshot.getString(FollowRequestFields.FOLLOWER_ID) != followerId ||
            snapshot.getString(FollowRequestFields.FOLLOWING_ID) != followingId ||
            snapshot.getString(FollowRequestFields.EVENT_ID) != eventId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Follow request no longer matches the selected request"
            )
        }

        val notificationId =
            "${NotificationFields.followRequestId(followerId)}_event_$eventId"
        val notificationDocument = tx.db.document(
            NotificationFields.USERS,
            followingId,
            NotificationFields.COLLECTION,
            notificationId
        )

        // Deleting both documents together prevents a stale visible notification.
        tx.delete(notificationDocument)
        tx.delete(requestDocument)
    }
}
