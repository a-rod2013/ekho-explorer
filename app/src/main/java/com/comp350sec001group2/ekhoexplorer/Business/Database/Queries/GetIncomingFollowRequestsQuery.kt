
package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequest
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequestFields
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

// Retrieves pending follow requests received by a specific account.
class GetIncomingFollowRequestsQuery(
    private val userId: String
) : FirestoreQuery<List<FollowRequest>>() {

    override suspend fun run(db: FirestoreContext): List<FollowRequest> {

        // Only retrieve requests addressed to this user.
        val snapshot = db.collection(FollowRequestFields.COLLECTION)
            .whereEqualTo(FollowRequestFields.FOLLOWING_ID, userId)
            .limit(50)
            .get(Source.SERVER)
            .await()

        // Convert Firestore documents into FollowRequest objects.
        return snapshot.documents.mapNotNull { document ->
            val followerId = document.getString(
                FollowRequestFields.FOLLOWER_ID
            )

            val followingId = document.getString(
                FollowRequestFields.FOLLOWING_ID
            )

            if (followerId.isNullOrBlank() || followingId != userId) {
                null
            } else {
                FollowRequest(
                    followerId = followerId,
                    followingId = followingId,
                    eventId = document.getString(FollowRequestFields.EVENT_ID) ?: ""
                )
            }
        }
    }
}
