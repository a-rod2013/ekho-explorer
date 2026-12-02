package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowRequestFields
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

// Checks whether a pending follow request exists between two users.
class IsFollowRequestPendingQuery(
    private val followerId: String,
    private val followingId: String
) : FirestoreQuery<Boolean>() {

    override suspend fun run(db: FirestoreContext): Boolean {
        return db.document(
            FollowRequestFields.COLLECTION,
            FollowRequestFields.documentId(followerId, followingId)
        )
            .get(Source.SERVER)
            .await()
            .exists()
    }
}
