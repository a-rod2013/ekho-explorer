package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfile
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileMapper

class GetUsersQuery : FirestoreQuery<List<UserProfile>>() {

    override suspend fun run(db: FirestoreContext): List<UserProfile> {
        val query = db.collection(UserProfileFields.COLLECTION)
            .orderBy(UserProfileFields.USERNAME_LOWER)

        return db.getDocuments(
            query = query,
            limit = 1000,
            reader = UserProfileMapper
        )
    }
}
