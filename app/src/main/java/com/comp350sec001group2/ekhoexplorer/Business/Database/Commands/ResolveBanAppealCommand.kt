package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.TransactionScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.*
import com.google.firebase.firestore.FieldValue

class ResolveBanAppealCommand(
    private val adminId: String,
    private val userId: String,
    private val banActionId: String,
    private val approved: Boolean,
    private val reason: String
) : FirestoreTransaction<Unit>() {

    override fun run(tx: TransactionScope) {
        require(reason.trim().length in 1..300)

        val appealRef = tx.db.document(
            SupportRequestFields.COLLECTION,
            SupportRequestFields.banAppealId(userId, banActionId)
        )

        val userRef = tx.db.document(
            UserProfileFields.COLLECTION,
            userId
        )

        val appeal = tx.read(appealRef, BanAppealRequestMapper)
            ?: error("Appeal not found.")

        val user = tx.read(userRef, UserProfileMapper)
            ?: error("User not found.")

        require(appeal.status == SupportRequestStatus.PENDING)
        require(appeal.userId == userId)
        require(appeal.banActionId == banActionId)
        require(user.permission != "admin")
        require(user.effectiveAccountStatus == "banned")
        require(user.lastStatusActionId == banActionId)

        if (approved) {
            val historyRef = tx.db.collection(
                ModerationActionFields.COLLECTION
            ).document()

            tx.update(
                userRef,
                mapOf(
                    UserProfileFields.ACCOUNT_STATUS to "active",
                    UserProfileFields.SUSPENDED_UNTIL to FieldValue.delete(),
                    "lastStatusActionId" to historyRef.id
                )
            )

            tx.set(
                historyRef,
                mapOf(
                    ModerationActionFields.ADMIN_ID to adminId,
                    ModerationActionFields.TARGET_USER_ID to userId,
                    ModerationActionFields.ACTION to "unban",
                    ModerationActionFields.REASON to reason.trim(),
                    ModerationActionFields.CREATED_AT to FieldValue.serverTimestamp()
                )
            )
        }

        tx.update(
            appealRef,
            mapOf(
                SupportRequestFields.STATUS to
                    if (approved) "approved" else "rejected",
                SupportRequestFields.ADMIN_NOTE to reason.trim(),
                SupportRequestFields.RESOLVED_BY to adminId,
                SupportRequestFields.RESOLVED_AT to FieldValue.serverTimestamp()
            )
        )
    }
}