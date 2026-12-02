package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostMapper

/** Loads one post without requiring it to be present in the feed. */
class GetPostQuery(
    private val postId: String,
) : FirestoreQuery<Post?>() {

    override suspend fun run(db: FirestoreContext): Post? {
        require(postId.isNotBlank())

        return db.getDocument(
            ref = db.document(PostFields.COLLECTION, postId),
            reader = PostMapper,
        )
    }
}
