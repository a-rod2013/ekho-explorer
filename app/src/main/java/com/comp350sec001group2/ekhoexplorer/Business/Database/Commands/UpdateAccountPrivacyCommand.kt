package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileFields
import kotlinx.coroutines.tasks.await

class UpdateAccountPrivacyCommand(
    private val userId: String,
    private val isPrivate: Boolean
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        val currentUser = EhkoCache.activeUser

        if (!currentUser.isSignedIn || currentUser.userId != userId) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Cannot modify another user's account privacy"
            )
        }

        val posts = db.collection(PostFields.COLLECTION)
            .whereEqualTo(PostFields.USER_ID, userId)
            .get()
            .await()

        // One batch supports a maximum of 500 writes.
        // Reserve one write for the user profile.
        val postsToUpdate = posts.documents.filter { post ->
            post.getBoolean("isPublic") != !isPrivate
        }

        if (postsToUpdate.size > 499) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Too many posts for a single privacy update"
            )
        }

        val batch = db.firestore.batch()

        batch.update(
            db.document(UserProfileFields.COLLECTION, userId),
            UserProfileFields.IS_PRIVATE,
            isPrivate
        )

        for (post in postsToUpdate) {
            batch.update(post.reference, "isPublic", !isPrivate)
        }

        batch.commit().await()
    }
}
