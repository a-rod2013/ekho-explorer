package com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.TransactionScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequestFields
import com.google.firebase.firestore.FieldValue
import java.util.UUID

// Atomically creates a follow request without overwriting an existing request.
class CreateFollowRequestTransaction(
    private val followerId: String,
    private val followingId: String
) : FirestoreTransaction<String>() {

    override fun run(tx: TransactionScope): String {

        // Ensure that the current user is the requester.
        val activeUser = EhkoCache.activeUser

        if (!activeUser.isSignedIn || activeUser.userId != followerId) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Cannot request to follow on behalf of another user"
            )
        }

        // Prevent invalid requests and self-following.
        if (followerId.isBlank() ||
            followingId.isBlank() ||
            followerId == followingId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Need two different users"
            )
        }

        val requestDocument = tx.db.document(
            FollowRequestFields.COLLECTION,
            FollowRequestFields.documentId(followerId, followingId)
        )

        // Read the current request before attempting any writes.
        val existingRequest = tx.read(requestDocument)

        if (existingRequest.exists()) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "A follow request is already pending"
            )
        }

        // Create a unique identifier for this request lifecycle.
        val eventId = UUID.randomUUID().toString()

        tx.set(
            requestDocument,
            mapOf(
                FollowRequestFields.FOLLOWER_ID to followerId,
                FollowRequestFields.FOLLOWING_ID to followingId,
                FollowRequestFields.EVENT_ID to eventId,
                FollowRequestFields.CREATED_AT to FieldValue.serverTimestamp()
            )
        )

        // Return the ID associated with the newly created request.
        return eventId
    }
}
