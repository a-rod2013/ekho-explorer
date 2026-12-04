package com.comp350sec001group2.ekhoexplorer.Business.Database.Models

import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentData
import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader

data class AccountModeration(
    val userId: String,
    val isFlagged: Boolean = false
)

object AccountModerationFields {
    const val COLLECTION = "accountModeration"
    const val IS_FLAGGED = "isFlagged"
    const val LAST_MODERATION_ACTION_ID = "lastModerationActionId"
}

object AccountModerationMapper : DocumentReader<AccountModeration> {
    override fun read(doc: DocumentData) = AccountModeration(
        userId = doc.id,
        isFlagged = doc.booleanOrNull(
            AccountModerationFields.IS_FLAGGED
        ) ?: false
    )
}
