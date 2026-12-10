
package com.comp350sec001group2.ekhoexplorer.Business.Database.Models

// Represents a pending request to follow a private account.
data class FollowRequest(
    val followerId: String,
    val followingId: String,
    val eventId: String = ""
)

// Firestore field names and document identifiers for follow requests.
object FollowRequestFields {
    const val COLLECTION = "followRequests"
    const val FOLLOWER_ID = "followerId"
    const val FOLLOWING_ID = "followingId"
    const val CREATED_AT = "createdAt"
    const val EVENT_ID = "eventId"

    fun documentId(followerId: String, followingId: String): String {
        return "${followerId}_${followingId}"
    }
}
