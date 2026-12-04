package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowFields
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

/** Changes notifications on an existing approved follow relationship. */
class SetFollowPostNotificationsCommand(
    private val followerId: String,
    private val followingId: String,
    private val enabled: Boolean,
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        require(followerId.isNotBlank())
        require(followingId.isNotBlank())
        require(followerId != followingId)

        db.document(
            FollowFields.COLLECTION,
            FollowFields.documentId(followerId, followingId),
        ).update(
            mapOf<String, Any>(
                "notifyPosts" to enabled,
                "notifyPostsSince" to if (enabled) {
                    FieldValue.serverTimestamp()
                } else {
                    FieldValue.delete()
                },
            ),
        ).await()
    }
}
