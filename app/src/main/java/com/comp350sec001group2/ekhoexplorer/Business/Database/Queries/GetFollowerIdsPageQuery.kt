package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentData
import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestorePagedQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.PageCursor
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.Query

/** Reads approved followers without limiting delivery to the first page. */
class GetFollowerIdsPageQuery(
    private val authorId: String,
    pageSize: Int = 100,
    after: PageCursor? = null,
) : FirestorePagedQuery<String>(pageSize, after) {

    override val reader: DocumentReader<String> =
        object : DocumentReader<String> {
            override fun read(doc: DocumentData): String =
                doc.string(FollowFields.FOLLOWER_ID)
        }

    override fun baseQuery(db: FirestoreContext): Query {
        require(authorId.isNotBlank())

        return db.collection(FollowFields.COLLECTION)
            .whereEqualTo(FollowFields.FOLLOWING_ID, authorId)
            .whereEqualTo("notifyPosts", true)
            .orderBy(FieldPath.documentId())
    }
}
