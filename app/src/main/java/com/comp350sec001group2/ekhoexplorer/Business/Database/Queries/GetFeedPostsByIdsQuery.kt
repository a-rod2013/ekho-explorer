package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostMapper
import com.google.firebase.firestore.FieldPath

/** Retrieves the feed posts corresponding to a batch of active polls. */
class GetFeedPostsByIdsQuery(
    private val postIds: List<String>,
) : FirestoreQuery<List<Post>>() {

    override suspend fun run(db: FirestoreContext): List<Post> {
        require(postIds.size in 1..30)
        require(postIds.all { it.isNotBlank() })

        return db.getDocuments(
            query = db.collection(PostFields.COLLECTION)
                .whereIn(FieldPath.documentId(), postIds),
            limit = 30,
            reader = PostMapper,
        )
    }
}
