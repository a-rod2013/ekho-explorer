package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowFields
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

/** Missing preferences mean off; a missing relationship returns null. */
class GetFollowPostNotificationsQuery(
    private val followerId: String,
    private val followingId: String,
) : FirestoreQuery<Boolean?>() {

    override suspend fun run(db: FirestoreContext): Boolean? {
        require(followerId.isNotBlank())
        require(followingId.isNotBlank())

        val snapshot = db.document(
            FollowFields.COLLECTION,
            FollowFields.documentId(followerId, followingId),
        ).get(Source.SERVER).await()

        return if (snapshot.exists()) {
            snapshot.getBoolean("notifyPosts") ?: false
        } else {
            null
        }
    }
}
