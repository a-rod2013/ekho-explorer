package com.comp350sec001group2.ekhoexplorer.Business.Database.Streams

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreStream
import com.comp350sec001group2.ekhoexplorer.Business.Database.StreamUpdate
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfile
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileMapper
import kotlinx.coroutines.flow.Flow

class ObserveUserProfileStream(
    private val userId: String,
) : FirestoreStream<StreamUpdate<UserProfile?>>() {

    override fun observe(
        db: FirestoreContext
    ): Flow<StreamUpdate<UserProfile?>> =
        db.observeDocument(
            ref = db.document(
                UserProfileFields.COLLECTION,
                userId
            ),
            reader = UserProfileMapper,
            includeMetadataChanges = true,
        )
}
