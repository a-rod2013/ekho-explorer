package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.RelationType
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserRelationFields
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

/** Records that [ownerId] blocked / hid [targetId]. */
class SetUserRelationCommand(
    private val ownerId: String,
    private val targetId: String,
    private val type: RelationType,
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        if (
            ownerId.isBlank() ||
            targetId.isBlank() ||
            ownerId == targetId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Need two different users"
            )
        }

        val relationDocument = db.document(
            UserRelationFields.COLLECTION,
            UserRelationFields.documentId(
                ownerId,
                targetId,
                type
            )
        )

        val relationData = mapOf(
            UserRelationFields.OWNER_ID to ownerId,
            UserRelationFields.TARGET_ID to targetId,
            UserRelationFields.TYPE to type.name,
            UserRelationFields.CREATED_AT to FieldValue.serverTimestamp()
        )

        if (type == RelationType.BLOCKED) {

            val followDocument = db.document(
                FollowFields.COLLECTION,
                FollowFields.documentId(
                    ownerId,
                    targetId
                )
            )

            // Atomically block and unfollow the target account.
            db.firestore.runTransaction { transaction ->

                val followSnapshot =
                    transaction.get(followDocument)

                transaction.set(
                    relationDocument,
                    relationData
                )

                if (followSnapshot.exists()) {
                    transaction.delete(followDocument)
                }

                Unit
            }.await()

        } else {
            // Hiding posts does not affect follow relationships.
            relationDocument.set(relationData).await()
        }
    }
}
