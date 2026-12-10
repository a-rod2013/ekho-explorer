package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostMapper
import com.google.firebase.firestore.Source

class GetReportedPostQuery(
    private val postId: String
) : FirestoreQuery<Post?>() {

    override suspend fun run(db: FirestoreContext): Post? {
        require(postId.isNotBlank())

        return db.getDocument(
            db.document(PostFields.COLLECTION, postId),
            PostMapper,
            Source.SERVER
        )
    }
}