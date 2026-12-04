package com.comp350sec001group2.ekhoexplorer.Business.Feed

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRules

/** Earlier entries have higher feed priority. */
enum class FeedPriority {
    FOLLOWED_ACTIVE_POLL,
    OTHER_ACTIVE_POLL,
    FOLLOWED_POST,
    OTHER_POST,
}

object FeedRanking {

    fun priority(
        post: Post,
        followingIds: Set<String>,
        pollsById: Map<String, Poll>,
        nowMillis: Long,
    ): FeedPriority {
        val followed = post.userId in followingIds
        val poll = if (post.isVerification) {
            pollsById[post.pollId]
        } else {
            null
        }

        val active = poll != null &&
            PollRules.isVotingOpen(poll, nowMillis)

        return when {
            active && followed -> FeedPriority.FOLLOWED_ACTIVE_POLL
            active -> FeedPriority.OTHER_ACTIVE_POLL
            followed -> FeedPriority.FOLLOWED_POST
            else -> FeedPriority.OTHER_POST
        }
    }

    /** Priority first, newest first within a group, then a stable ID tie-breaker. */
    fun comparator(
        followingIds: Set<String>,
        pollsById: Map<String, Poll>,
        nowMillis: Long,
    ): Comparator<Post> =
        compareBy<Post> {
            priority(it, followingIds, pollsById, nowMillis).ordinal
        }
            .thenByDescending { it.createdAtMillis }
            .thenBy { it.id }
}
