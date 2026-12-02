package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationFields
import kotlinx.coroutines.tasks.await

// Removes a handled follow-request notification from the recipient's inbox.
class DeleteReceivedFollowRequestNotificationCommand(
    private val recipientId: String,
    private val requesterId: String,
    private val eventId: String
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {

        val activeUser = EhkoCache.activeUser

        // Only the notification recipient may remove it through this command.
        if (!activeUser.isSignedIn ||
            activeUser.userId != recipientId
        ) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Cannot remove another user's received notification"
            )
        }

        // Require the original request identity.
        if (requesterId.isBlank() || eventId.isBlank()) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Missing follow-request notification identity"
            )
        }

        // Reconstruct the ID used when the notification was created.
        val notificationId =
            "${NotificationFields.followRequestId(requesterId)}_event_$eventId"

        // Find the notification in the recipient's inbox.
        val notificationDocument = db.document(
            NotificationFields.USERS,
            recipientId,
            NotificationFields.COLLECTION,
            notificationId
        )

        // Delete the notification if it exists.
        notificationDocument.delete().await()
    }
}
