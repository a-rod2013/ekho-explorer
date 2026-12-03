package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequestFields
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

// Retrieves the event ID associated with an existing follow request.
class GetFollowRequestEventIdQuery(
    private val followerId: String,
    private val followingId: String
) : FirestoreQuery<String?>() {

    override suspend fun run(db: FirestoreContext): String? {

        // Find the existing pending request.
        val document = db.document(
            FollowRequestFields.COLLECTION,
            FollowRequestFields.documentId(followerId, followingId)
        )

        // Read from Firestore rather than the local cache.
        val snapshot = document.get(Source.SERVER).await()

        if (!snapshot.exists()) {
            return null
        }

        // Verify that the document represents the expected relationship.
        if (snapshot.getString(FollowRequestFields.FOLLOWER_ID) != followerId ||
            snapshot.getString(FollowRequestFields.FOLLOWING_ID) != followingId
        ) {
            return null
        }

        // Return the identifier used by the original notification.
        return snapshot.getString(FollowRequestFields.EVENT_ID)
    }
}
