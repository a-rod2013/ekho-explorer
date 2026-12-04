
package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestorePagedQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.PageCursor
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.Filter
import com.google.firebase.firestore.Query

// Retrieves public posts for the activity feed.
class GetFeedPageQuery(
    pageSize: Int = 10,
    after: PageCursor? = null,
    private val viewerId: String = EhkoCache.activeUser.userId,
    ) : FirestorePagedQuery<Post>(pageSize, after) {

    override val reader: DocumentReader<Post>
        get() = PostMapper

    override fun baseQuery(db: FirestoreContext): Query {
        require(viewerId.isNotBlank())

        return db.collection(PostFields.COLLECTION)
            .where(
                Filter.or(
                    Filter.equalTo(PostFields.IS_PUBLIC, true),
                    Filter.equalTo(PostFields.USER_ID, viewerId),
                ),
            )
            .orderBy(PostFields.CREATED_AT, Query.Direction.DESCENDING)
            .orderBy(FieldPath.documentId())
    }
}
