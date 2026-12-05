package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.RelationType
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserRelationFields
import kotlinx.coroutines.tasks.await

/** Removes an existing block or hide relationship. */
class DeleteUserRelationCommand(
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

        db.document(
            UserRelationFields.COLLECTION,
            UserRelationFields.documentId(
                ownerId,
                targetId,
                type
            )
        ).delete().await()
    }
}
