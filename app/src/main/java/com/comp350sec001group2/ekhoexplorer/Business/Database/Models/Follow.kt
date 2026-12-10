package com.comp350sec001group2.ekhoexplorer.Business.Database.Models

data class Follow(
    val followerId: String,
    val followingId: String
)

object FollowFields {
    const val COLLECTION = "follows"
    const val FOLLOWER_ID = "followerId"
    const val FOLLOWING_ID = "followingId"
    const val CREATED_AT = "createdAt"

    fun documentId(followerId: String, followingId: String) =
        "${followerId}_${followingId}"
}
