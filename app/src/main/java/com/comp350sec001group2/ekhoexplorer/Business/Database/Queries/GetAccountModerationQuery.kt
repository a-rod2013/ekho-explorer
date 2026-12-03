package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.AccountModeration
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.AccountModerationFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.AccountModerationMapper

class GetAccountModerationQuery :
    FirestoreQuery<List<AccountModeration>>() {

    override suspend fun run(
        db: FirestoreContext
    ): List<AccountModeration> {
        return db.getDocuments(
            query = db.collection(AccountModerationFields.COLLECTION),
            limit = 1000,
            reader = AccountModerationMapper
        )
    }
}
