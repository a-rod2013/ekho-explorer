package com.comp350sec001group2.ekhoexplorer.Business.Database.Models

enum class Vote{NONE, UP, DOWN}

data class Post(
    val id: String,
    val username: String,
    val avatarUrl: String?,
    val imageUrls: List<String>,
    val caption: String,
    val upCount: Int,
    val downCount: Int,
    val myVote: Vote = Vote.NONE,

    /** The author. Empty for sample posts. Remove once we have data :) */
    val userId: String = "",

    val commentCount: Int = 0,

    /** Photos stored in Firestore for this post. 0 for posts that use [imageUrls] instead. */
    val photoCount: Int = 0,

    val type: String = "",
    val pollId: String = "",
    val createdAtMillis: Long = 0L,
    val isPublic: Boolean = true,

    ) {
    val isVerification: Boolean get() = type == PostFields.TYPE_VERIFICATION && pollId.isNotBlank()
    /** Returns the post after the user taps [tapped], Tapping the active vote clears it. */
    fun withVote(tapped: Vote): Post {
        if(tapped == Vote.NONE) return this

        val next = if(tapped == myVote) Vote.NONE else tapped

        var up = upCount
        var down = downCount

        when(myVote) {
            Vote.UP -> up--
            Vote.DOWN -> down--
            Vote.NONE -> Unit
        }

        when(next) {
            Vote.UP -> up++
            Vote.DOWN -> down++
            Vote.NONE -> Unit
        }

        return copy(upCount = maxOf(up, 0), downCount = maxOf(down, 0), myVote = next)
    }
}
