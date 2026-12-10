package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestorePagedQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.PageCursor
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.Query

/** Reads posts from one batch of followed authors, newest first. */
class GetFollowingFeedPageQuery(
    private val authorIds: List<String>,
    pageSize: Int = 10,
    after: PageCursor? = null,
) : FirestorePagedQuery<Post>(pageSize, after) {

    override val reader: DocumentReader<Post> get() = PostMapper

    override fun baseQuery(db: FirestoreContext): Query {
        require(authorIds.size in 1..30)
        require(authorIds.all { it.isNotBlank() })

        return db.collection(PostFields.COLLECTION)
            .whereIn(PostFields.USER_ID, authorIds)
            .orderBy(PostFields.CREATED_AT, Query.Direction.DESCENDING)
            .orderBy(FieldPath.documentId())
    }
}
