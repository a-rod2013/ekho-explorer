package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserRelation
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserRelationFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserRelationMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.readSafely
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

/** Every block / hide entry [ownerId] has created. */
class GetUserRelationsQuery(
    private val ownerId: String
) : FirestoreQuery<List<UserRelation>>() {

    override suspend fun run(
        db: FirestoreContext
    ): List<UserRelation> {

        val query = db.collection(UserRelationFields.COLLECTION)
            .whereEqualTo(UserRelationFields.OWNER_ID, ownerId)
            .orderBy(FieldPath.documentId())

        val relations = mutableListOf<UserRelation>()

        val pageSize = FirestoreContext.MAX_READ_LIMIT

        var lastDocument: DocumentSnapshot? = null

        while (true) {
            val pageQuery = lastDocument?.let {
                query.startAfter(it)
            } ?: query

            val snapshot = pageQuery
                .limit(pageSize.toLong())
                .get(Source.DEFAULT)
                .await()

            if (snapshot.isEmpty) break

            relations.addAll(
                snapshot.documents.map {
                    UserRelationMapper.readSafely(it)
                }
            )

            if (snapshot.size() < pageSize) break

            lastDocument = snapshot.documents.last()
        }

        return relations
    }
}
