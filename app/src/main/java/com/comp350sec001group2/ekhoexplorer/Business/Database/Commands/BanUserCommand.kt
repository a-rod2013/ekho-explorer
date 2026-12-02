package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.TransactionScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ModerationActionFields
import com.google.firebase.firestore.FieldValue

class BanUserCommand(
    private val adminId: String,
    private val targetUserId: String,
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

        require(user.permission != "admin") {
            "Cannot modify an administrator."
        }

        require(user.effectiveAccountStatus in listOf("active", "suspended")) {
            "Account must be active or suspended."
        }

        val historyRef = tx.db.collection(
            ModerationActionFields.COLLECTION
        ).document()

        tx.update(
            userRef,
            mapOf(
                UserProfileFields.ACCOUNT_STATUS to "banned",
                UserProfileFields.SUSPENDED_UNTIL to FieldValue.delete(),
                "lastStatusActionId" to historyRef.id
            )
        )

        tx.set(
            historyRef,
            mapOf(
                ModerationActionFields.ADMIN_ID to adminId,
                ModerationActionFields.TARGET_USER_ID to targetUserId,
                ModerationActionFields.ACTION to "ban",
                ModerationActionFields.REASON to reason.trim(),
                ModerationActionFields.CREATED_AT to
                    FieldValue.serverTimestamp()
            )
        )
    }
}
