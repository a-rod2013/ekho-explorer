package com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.TransactionScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequestFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationFields
import com.google.firebase.firestore.FieldValue

// Atomically accepts or declines an existing follow request.
class ResolveFollowRequestTransaction(
    private val followerId: String,
    private val followingId: String,
    private val eventId: String,
    private val approve: Boolean
) : FirestoreTransaction<String>() {

    override fun run(tx: TransactionScope): String {

        val activeUser = EhkoCache.activeUser

        // Only the recipient may approve or decline a request.
        if (!activeUser.isSignedIn ||
            activeUser.userId != followingId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Only the recipient can process this request"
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

        // Read the request inside the transaction.
        val snapshot = tx.read(requestDocument)

        if (!snapshot.exists()) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Follow request no longer exists"
            )
        }

        val savedFollowerId =
            snapshot.getString(FollowRequestFields.FOLLOWER_ID)

        val savedFollowingId =
            snapshot.getString(FollowRequestFields.FOLLOWING_ID)

        val savedEventId =
            snapshot.getString(FollowRequestFields.EVENT_ID)

        // Prevent processing a replaced or mismatched request.
        if (savedFollowerId != followerId ||
            savedFollowingId != followingId ||
            savedEventId != eventId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Follow request has changed"
            )
        }

        if (approve) {
            val followDocument = tx.db.document(
                FollowFields.COLLECTION,
                FollowFields.documentId(followerId, followingId)
            )

            // Create the approved follow relationship.
            tx.set(
                followDocument,
                mapOf(
                    FollowFields.FOLLOWER_ID to followerId,
                    FollowFields.FOLLOWING_ID to followingId,
                    FollowFields.CREATED_AT to FieldValue.serverTimestamp()
                )
            )
        }

        // Remove the exact matching inbox notification in the same transaction.
        val notificationId =
            "${NotificationFields.followRequestId(followerId)}_event_$eventId"
        val notificationDocument = tx.db.document(
            NotificationFields.USERS,
            followingId,
            NotificationFields.COLLECTION,
            notificationId
        )

        // The recipient owns this inbox, so Firestore rules permit the delete.
        tx.delete(notificationDocument)

        // Remove the selected request atomically with the follow decision.
        tx.delete(requestDocument)

        // Return the identity of the processed request.
        return savedEventId!!
    }
}
