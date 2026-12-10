package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestorePagedQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.PageCursor
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostMapper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import java.util.Date

/** Finds recent verification posts through the same audience rules as the feed. */
class GetRecentVerificationPostsPageQuery(
    private val earliestMillis: Long,
    private val authorIds: List<String> = emptyList(),
    after: PageCursor? = null,
) : FirestorePagedQuery<Post>(100, after) {
    override val reader: DocumentReader<Post> get() = PostMapper

    override fun baseQuery(db: FirestoreContext): Query {
        val posts = db.collection(PostFields.COLLECTION)
        val audience = if (authorIds.isEmpty()) posts.whereEqualTo(PostFields.IS_PUBLIC, true)
            else posts.whereIn(PostFields.USER_ID, authorIds)
        return audience.whereEqualTo(PostFields.TYPE, PostFields.TYPE_VERIFICATION)
            .whereGreaterThanOrEqualTo(PostFields.CREATED_AT, Timestamp(Date(earliestMillis)))
            .orderBy(PostFields.CREATED_AT, Query.Direction.DESCENDING)
    }
}
