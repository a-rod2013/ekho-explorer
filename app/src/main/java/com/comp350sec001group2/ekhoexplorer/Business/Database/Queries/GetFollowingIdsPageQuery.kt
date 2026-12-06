package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentData
import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestorePagedQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.PageCursor
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.Query

/** Reads existing /follows relationships one page at a time. */
class GetFollowingIdsPageQuery(
    private val followerId: String,
    pageSize: Int = 100,
    after: PageCursor? = null,
) : FirestorePagedQuery<String>(pageSize, after) {

    override val reader: DocumentReader<String> =
        object : DocumentReader<String> {
            override fun read(doc: DocumentData): String =
                doc.string(FollowFields.FOLLOWING_ID)
        }

    override fun baseQuery(db: FirestoreContext): Query {
        require(followerId.isNotBlank())

        return db.collection(FollowFields.COLLECTION)
            .whereEqualTo(FollowFields.FOLLOWER_ID, followerId)
            .orderBy(FieldPath.documentId())
    }
}
