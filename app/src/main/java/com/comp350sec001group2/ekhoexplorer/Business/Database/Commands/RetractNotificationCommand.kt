package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationFields
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

/** Removes a notification from the recipient's inbox. Does nothing if it is already gone. */
class RetractNotificationCommand(
    private val recipientId: String,
    private val notificationId: String,
    private val actorId: String,
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        val notificationRef = db.document(
            NotificationFields.USERS,
            recipientId,
            NotificationFields.COLLECTION,
            notificationId,
        )

        val receiptRef = db.document(
            NotificationFields.USERS,
            actorId,
            NotificationFields.EVENTS_COLLECTION,
            NotificationFields.eventReceiptId(recipientId, notificationId),
        )

        db.firestore.runTransaction<Unit> { tx ->
            val receipt = tx.get(receiptRef)
            val notification = tx.get(notificationRef)

            // Record the event even if retraction arrives before delivery.
            if (!receipt.exists()) {
                tx.set(
                    receiptRef,
                    mapOf(
                        "recipientId" to recipientId,
                        "notificationId" to notificationId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            if (notification.exists()) {
                tx.delete(notificationRef)
            }

            Unit
        }.await()
    }
}
