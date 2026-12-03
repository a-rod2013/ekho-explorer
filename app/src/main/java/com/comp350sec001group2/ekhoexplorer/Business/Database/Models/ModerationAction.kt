package com.comp350sec001group2.ekhoexplorer.Business.Database.Models

import java.time.Instant
import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentData
import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader

data class ModerationAction(
    val actionId: String,
    val adminId: String,
    val targetUserId: String,
    val action: String,
    val reason: String,
    val createdAt: Instant? = null
)

object ModerationActionFields {
    const val COLLECTION = "moderationHistory"
    const val ADMIN_ID = "adminId"
    const val TARGET_USER_ID = "targetUserId"
    const val ACTION = "action"
    const val REASON = "reason"
    const val CREATED_AT = "createdAt"
}

object ModerationActionMapper : DocumentReader<ModerationAction> {
    override fun read(doc: DocumentData) = ModerationAction(
        actionId = doc.id,
        adminId = doc.string(ModerationActionFields.ADMIN_ID),
        targetUserId = doc.string(ModerationActionFields.TARGET_USER_ID),
        action = doc.string(ModerationActionFields.ACTION),
        reason = doc.string(ModerationActionFields.REASON),
        createdAt = doc.instantOrNull(ModerationActionFields.CREATED_AT)
    )
}
