package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowFields
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

class SetFollowCommand(
    private val followerId: String,
    private val followingId: String,
    private val follow: Boolean
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        if (followerId.isBlank() || followingId.isBlank() ||
            followerId == followingId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Need two different users"
            )
        }

        val document = db.document(
            FollowFields.COLLECTION,
            FollowFields.documentId(followerId, followingId)
        )

        if (follow) {
            document.set(
                mapOf(
                    FollowFields.FOLLOWER_ID to followerId,
                    FollowFields.FOLLOWING_ID to followingId,
                    FollowFields.CREATED_AT to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            document.delete().await()
        }
    }
}
