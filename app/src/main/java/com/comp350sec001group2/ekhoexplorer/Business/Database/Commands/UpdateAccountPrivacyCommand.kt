
package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileFields
import kotlinx.coroutines.tasks.await

// Updates the signed-in user's account privacy preference.
class UpdateAccountPrivacyCommand(
    private val userId: String,
    private val isPrivate: Boolean
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        val currentUser = EhkoCache.activeUser

        // Only the account owner can change their privacy setting.
        if (!currentUser.isSignedIn ||
            currentUser.userId != userId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Cannot modify another user's account privacy"
            )
        }

        // Save the account privacy setting to Firestore.
        db.document(UserProfileFields.COLLECTION, userId)
            .update(
                UserProfileFields.IS_PRIVATE,
                isPrivate
            )
            .await()
    }
}
