package com.comp350sec001group2.ekhoexplorer.Business.Feed

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import java.util.ArrayDeque

/** A page returned by one chronological post source. */
data class FeedPostPage<C>(
    val items: List<Post>,
    val nextCursor: C?,
)

/**
 * Emits active polls first, followed-author posts second, and remaining posts last.
 * The active-poll list must already be ordered by FeedRanking.
 */
class WeightedFeedPager<C>(
    private val activePollPosts: List<Post>,
    private val followingIds: Set<String>,
    followingLoaders: List<suspend (C?) -> FeedPostPage<C>>,
    generalLoader: suspend (C?) -> FeedPostPage<C>,
) {
    private val followingSources = followingLoaders.map { Source(it) }
    private val generalSource = Source(generalLoader)

    private val emittedIds = HashSet<String>()
    private val pending = mutableListOf<Post>()

    private var activeOffset = 0
    private var phase = 0

    /** True while a pending page or another source may contain posts. */
    val hasMore: Boolean
        get() = pending.isNotEmpty() || phase < 3

    private val chronological =
        compareByDescending<Post> { it.createdAtMillis }
            .thenBy { it.id }

    /**
     * Returns a pending page until acceptPage is called.
     * Progress is retained if a source read fails partway through a page.
     */
    suspend fun nextPage(
        pageSize: Int,
        isVisible: (Post) -> Boolean = { true },
    ): List<Post> {
        require(pageSize > 0)

        while (pending.size < pageSize) {
            val candidate = nextCandidate() ?: break

            if (!emittedIds.add(candidate.id)) continue

            // Followed authors have already been handled by their own sources.
            if (phase == 2 && candidate.userId in followingIds) continue

            if (isVisible(candidate)) {
                pending.add(candidate)
            }
        }

        return pending.toList()
    }

    /** Call only after the repository has successfully published this page. */
    fun acceptPage() {
        pending.clear()
    }

    /** Prevents a successfully deleted post from appearing from a buffered source. */
    fun exclude(postId: String) {
        emittedIds.add(postId)
        pending.removeAll { it.id == postId }
    }

    private suspend fun nextCandidate(): Post? {
        while (true) {
            when (phase) {
                0 -> {
                    if (activeOffset < activePollPosts.size) {
                        return activePollPosts[activeOffset++]
                    }
                    phase = 1
                }

                1 -> {
                    val candidate = nextFollowingPost()
                    if (candidate != null) return candidate
                    phase = 2
                }

                2 -> {
                    val candidate = generalSource.peek()
                    if (candidate != null) {
                        generalSource.removeFirst()
                        return candidate
                    }
                    phase = 3
                }

                else -> return null
            }
        }
    }

    /** Merges all followed-author query batches into one chronological stream. */
    private suspend fun nextFollowingPost(): Post? {
        var bestPost: Post? = null
        var bestSource: Source<C>? = null

        for (source in followingSources) {
            val candidate = source.peek() ?: continue
            val currentBest = bestPost

            if (currentBest == null ||
                chronological.compare(candidate, currentBest) < 0
            ) {
                bestPost = candidate
                bestSource = source
            }
        }

        bestSource?.removeFirst()
        return bestPost
    }

    private class Source<C>(
        private val loader: suspend (C?) -> FeedPostPage<C>,
    ) {
        private var cursor: C? = null
        private var exhausted = false
        private val buffer = ArrayDeque<Post>()

        suspend fun peek(): Post? {
            while (buffer.isEmpty() && !exhausted) {
                val page = loader(cursor)

                buffer.addAll(page.items)
                cursor = page.nextCursor
                exhausted = page.nextCursor == null
            }

            return buffer.peekFirst()
        }

        fun removeFirst() {
            buffer.removeFirst()
        }
    }
}
