
package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequestFields
import kotlinx.coroutines.tasks.await

// Deletes a pending follow request through rejection or cancellation.
class DeleteFollowRequestCommand(
    private val followerId: String,
    private val followingId: String
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {

        val activeUser = EhkoCache.activeUser

        // Ensure that the current user is signed in.
        if (!activeUser.isSignedIn) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "User must be signed in"
            )
        }

        // Ensure both user IDs represent different accounts.
        if (followerId.isBlank() ||
            followingId.isBlank() ||
            followerId == followingId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Need two different users"
            )
        }

        // Only the requester or recipient can delete the request.
        if (activeUser.userId != followerId &&
            activeUser.userId != followingId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Not authorized to delete this follow request"
            )
        }

        // Locate the pending request.
        val document = db.document(
            FollowRequestFields.COLLECTION,
            FollowRequestFields.documentId(followerId, followingId)
        )

        // Remove the pending request.
        document.delete().await()
    }
}
