
package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequestFields
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await
import java.util.UUID

// Creates a pending request to follow another user's private account.
class SendFollowRequestCommand(
    private val followerId: String,
    private val followingId: String
) : FirestoreCommand<String>() {

    override suspend fun run(db: FirestoreContext): String {

        // Ensure that the user is signed in and requesting on their own behalf.
        val activeUser = EhkoCache.activeUser

        if (!activeUser.isSignedIn || activeUser.userId != followerId) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Cannot send a follow request for another user"
            )
        }

        // Prevent users from sending follow requests to themselves.
        if (followerId.isBlank() ||
            followingId.isBlank() ||
            followerId == followingId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Need two different users"
            )
        }

        // Identifies this specific follow request lifecycle.
        val eventId = UUID.randomUUID().toString()

        // Find the document representing this follow request.
        val document = db.document(
            FollowRequestFields.COLLECTION,
            FollowRequestFields.documentId(followerId, followingId)
        )

        // Store the pending request with a server-generated timestamp.
        document.set(
            mapOf(
                FollowRequestFields.FOLLOWER_ID to followerId,
                FollowRequestFields.FOLLOWING_ID to followingId,
                FollowRequestFields.EVENT_ID to eventId,
                FollowRequestFields.CREATED_AT to FieldValue.serverTimestamp()
            )
        ).await()

        return eventId

    }
}
