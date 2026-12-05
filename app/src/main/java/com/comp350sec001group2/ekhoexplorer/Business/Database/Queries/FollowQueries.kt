package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.FollowFields
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

data class FollowStats(
    val followers: Int,
    val following: Int
)

class IsFollowingQuery(
    private val followerId: String,
    private val followingId: String
) : FirestoreQuery<Boolean>() {

    override suspend fun run(db: FirestoreContext): Boolean {
        return db.document(
            FollowFields.COLLECTION,
            FollowFields.documentId(followerId, followingId)
        ).get(Source.SERVER).await().exists()
    }
}

class GetFollowStatsQuery(
    private val userId: String
) : FirestoreQuery<FollowStats>() {

    override suspend fun run(db: FirestoreContext): FollowStats {
        val collection = db.collection(FollowFields.COLLECTION)

        val followers = collection
            .whereEqualTo(FollowFields.FOLLOWING_ID, userId)
            .count()
            .get(AggregateSource.SERVER)
            .await().count.toInt()

        val following = collection
            .whereEqualTo(FollowFields.FOLLOWER_ID, userId)
            .count()
            .get(AggregateSource.SERVER)
            .await().count.toInt()

        return FollowStats(followers, following)
    }
}

class GetFollowingIdsQuery(
    private val followerId: String
) : FirestoreQuery<List<String>>() {

    override suspend fun run(db: FirestoreContext): List<String> {
        val snapshot = db.collection(FollowFields.COLLECTION)
            .whereEqualTo(FollowFields.FOLLOWER_ID, followerId)
            .get(Source.SERVER)
            .await()

        return snapshot.documents.mapNotNull {
            it.getString(FollowFields.FOLLOWING_ID)
        }
    }
}

// Returns the IDs of accounts that follow the specified user.
class GetFollowerIdsQuery(
    private val userId: String
) : FirestoreQuery<List<String>>() {

    override suspend fun run(db: FirestoreContext): List<String> {
        val snapshot = db.collection(FollowFields.COLLECTION)
            .whereEqualTo(FollowFields.FOLLOWING_ID, userId)
            .get(Source.SERVER)
            .await()

        return snapshot.documents.mapNotNull {
            it.getString(FollowFields.FOLLOWER_ID)
        }
    }
}
