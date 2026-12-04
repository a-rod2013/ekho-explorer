
package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestorePagedQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.PageCursor
import com.google.firebase.firestore.Query

/**
 * Retrieves private posts belonging to one approved followed account.
 *
 * Firestore security rules must independently verify that the
 * signed-in user owns or is approved to follow this account.
 */
class GetFollowedPrivatePostsQuery(
    private val authorId: String,
    pageSize: Int = 10,
    after: PageCursor? = null
) : FirestorePagedQuery<Post>(pageSize, after) {

    override val reader: DocumentReader<Post>
        get() = PostMapper

    override fun baseQuery(db: FirestoreContext): Query =
        db.collection(PostFields.COLLECTION)
            .whereEqualTo(PostFields.USER_ID, authorId)
            .whereEqualTo(PostFields.IS_PUBLIC, false)
            .orderBy(
                PostFields.CREATED_AT,
                Query.Direction.DESCENDING
            )
}
