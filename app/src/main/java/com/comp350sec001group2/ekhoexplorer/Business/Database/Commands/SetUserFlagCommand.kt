package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.TransactionScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ModerationActionFields
import com.google.firebase.firestore.FieldValue
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.AccountModerationFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.AccountModerationMapper

class SetUserFlagCommand(
    private val adminId: String,
    private val targetUserId: String,
    private val isFlagged: Boolean,
    private val reason: String
) : FirestoreTransaction<Unit>() {

    override fun run(tx: TransactionScope) {
        require(reason.trim().length in 1..500) {
            "Reason must contain 1 to 500 characters."
        }

        val userRef = tx.db.document(
            UserProfileFields.COLLECTION,
            targetUserId
        )

        val user = tx.read(userRef, UserProfileMapper)
            ?: error("User not found.")

        val moderationRef = tx.db.document(
            AccountModerationFields.COLLECTION,
            targetUserId
        )

        val moderation = tx.read(
            moderationRef,
            AccountModerationMapper
        )

        require((moderation?.isFlagged ?: false) != isFlagged) {
            "Account flag is already in this state."
        }

        val historyRef = tx.db.collection(
            ModerationActionFields.COLLECTION
        ).document()

        tx.set(
            moderationRef,
            mapOf(
                AccountModerationFields.IS_FLAGGED to isFlagged,
                AccountModerationFields.LAST_MODERATION_ACTION_ID to historyRef.id
            )
        )

        tx.set(
            historyRef,
            mapOf(
                ModerationActionFields.ADMIN_ID to adminId,
                ModerationActionFields.TARGET_USER_ID to targetUserId,
                ModerationActionFields.ACTION to
                    if (isFlagged) "flag" else "unflag",
                ModerationActionFields.REASON to reason.trim(),
                ModerationActionFields.CREATED_AT to
                    FieldValue.serverTimestamp()
            )
        )
    }
}
