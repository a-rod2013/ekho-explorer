
package com.comp350sec001group2.ekhoexplorer.Business.Database.Batches

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.BatchScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreBatch
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequestFields
import com.google.firebase.firestore.FieldValue

// Approves a pending follow request by creating an approved follow.
class ApproveFollowRequestBatch(
    private val followerId: String,
    private val followingId: String
) : FirestoreBatch() {

    override fun stage(batch: BatchScope) {

        val activeUser = EhkoCache.activeUser

        // Only the account receiving the request may approve it.
        if (!activeUser.isSignedIn ||
            activeUser.userId != followingId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Only the account owner can approve follow requests"
            )
        }

        // Prevent invalid relationships and self-following.
        if (followerId.isBlank() ||
            followingId.isBlank() ||
            followerId == followingId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Need two different users"
            )
        }

        // Locate the pending follow request.
        val requestDocument = batch.db.document(
            FollowRequestFields.COLLECTION,
            FollowRequestFields.documentId(followerId, followingId)
        )

        // Locate the approved follow relationship.
        val followDocument = batch.db.document(
            FollowFields.COLLECTION,
            FollowFields.documentId(followerId, followingId)
        )

        // Create the approved follower relationship.
        batch.set(
            followDocument,
            mapOf(
                FollowFields.FOLLOWER_ID to followerId,
                FollowFields.FOLLOWING_ID to followingId,
                FollowFields.CREATED_AT to FieldValue.serverTimestamp()
            )
        )

        // Remove the pending request after approval.
        batch.delete(requestDocument)
    }
}
