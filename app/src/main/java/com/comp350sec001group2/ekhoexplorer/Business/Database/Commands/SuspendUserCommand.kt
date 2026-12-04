package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.TransactionScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ModerationActionFields
import com.google.firebase.firestore.FieldValue
import java.util.Date
import java.util.concurrent.TimeUnit

class SuspendUserCommand(
    private val adminId: String,
    private val targetUserId: String,
    private val suspensionDays: Int,
    private val reason: String
) : FirestoreTransaction<Unit>() {

    override fun run(tx: TransactionScope) {
        require(reason.trim().length in 1..500) {
            "Reason must contain 1 to 500 characters."
        }

        require(suspensionDays in listOf(1, 3, 7, 30)) {
            "Invalid suspension duration."
        }

        val userRef = tx.db.document(
            UserProfileFields.COLLECTION,
            targetUserId
        )

        val user = tx.read(userRef, UserProfileMapper)
            ?: error("User not found.")

        require(user.permission != "admin") {
            "Cannot suspend an administrator."
        }

        require(user.effectiveAccountStatus == "active") {
            "Account must be active."
        }

        val suspendedUntil = Date(
            System.currentTimeMillis() +
                TimeUnit.DAYS.toMillis(suspensionDays.toLong())
        )

        val historyRef = tx.db.collection(
            ModerationActionFields.COLLECTION
        ).document()

        tx.update(
            userRef,
            mapOf(
                UserProfileFields.ACCOUNT_STATUS to "suspended",
                UserProfileFields.SUSPENDED_UNTIL to suspendedUntil,
                "lastStatusActionId" to historyRef.id
            )
        )

        tx.set(
            historyRef,
            mapOf(
                ModerationActionFields.ADMIN_ID to adminId,
                ModerationActionFields.TARGET_USER_ID to targetUserId,
                ModerationActionFields.ACTION to "suspend",
                ModerationActionFields.REASON to reason.trim(),
                ModerationActionFields.CREATED_AT to
                    FieldValue.serverTimestamp()
            )
        )
    }
}
