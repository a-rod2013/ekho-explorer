package com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories


import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowingIdsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowedPrivatePostsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetUserProfileQuery
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.Batches.AddFeedPostWithPhotosBatch
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.AddFeedPostCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.DeleteFeedPostCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreIds
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationType
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Vote
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.PageCursor
import com.comp350sec001group2.ekhoexplorer.Business.Database.Pager
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetRecentVerificationPostsPageQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetPollQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFeedPageQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFeedVotesQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowingFeedPageQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFollowingIdsPageQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetPostQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions.VoteOnFeedPostTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Feed.FeedPostPage
import com.comp350sec001group2.ekhoexplorer.Business.Feed.FeedRanking
import com.comp350sec001group2.ekhoexplorer.Business.Feed.WeightedFeedPager
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRules
import com.comp350sec001group2.ekhoexplorer.Business.Notifications.NotificationService
import com.comp350sec001group2.ekhoexplorer.Business.Photos.EncodedPhoto
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The signed-in user comes from [EhkoCache.activeUser]. */
class FirestoreFeedRepository(
    private val service: FirestoreService,
    private val notifications: NotificationService,
    private val photos: PhotoRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    ) : FeedRepository {

    private data class FeedSnapshot(
        val userId: String = "",
        val posts: List<Post> = emptyList(),
        val hasMore: Boolean = false,
    )

    private data class FeedSession(
        val userId: String,
        val pollsById: Map<String, Poll>,
        val pager: WeightedFeedPager<PageCursor>,
    ) {
        fun hasExpiredPoll(nowMillis: Long): Boolean =
            pollsById.values.any { it.endsAtMillis <= nowMillis }
    }


    private val state = MutableStateFlow(FeedSnapshot())
    private val pagingMutex = Mutex()
    private var session: FeedSession? = null

    // Filtering lives here (not in the loaded list) so blocking someone hides their posts instantly.
    override val posts: Flow<List<Post>> =
        combine(state, EhkoCache.activeUserFlow) { snapshot, user ->
            if (!user.isSignedIn || snapshot.userId != user.userId) {
                emptyList()
            } else {
                snapshot.posts.filterNot { user.hidesPostsFrom(it.userId) }
            }
        }
    override val hasMore: Flow<Boolean> =
        state.map { it.hasMore }

    override suspend fun loadMore() {
        pagingMutex.withLock {
            val user = EhkoCache.activeUser

            if (!user.isSignedIn) {
                clearLocked()
                return@withLock
            }

            val current = session

            if (current == null ||
                current.userId != user.userId ||
                current.hasExpiredPoll(clock())
            ) {
                refreshLocked()
                return@withLock
            }

            val candidates = current.pager.nextPage(PAGE_SIZE) {
                !user.hidesPostsFrom(it.userId)
            }

            if (candidates.isEmpty()) {
                current.pager.acceptPage()

                state.update { snapshot ->
                    if (snapshot.userId == user.userId) {
                        snapshot.copy(hasMore = current.pager.hasMore)
                    } else {
                        snapshot
                    }
                }

                return@withLock
            }

            // Keep the page pending until this read succeeds.
            val fresh = withMyVotes(candidates, user.userId)

            if (EhkoCache.activeUser.userId != user.userId) {
                return@withLock
            }

            current.pager.acceptPage()

            state.update { snapshot ->
                if (snapshot.userId != user.userId) {
                    snapshot
                } else {
                    val known = snapshot.posts.mapTo(HashSet()) { it.id }

                    snapshot.copy(
                        posts = snapshot.posts +
                            fresh.filter { it.id !in known },
                        hasMore = current.pager.hasMore,
                    )
                }
            }
        }
    }

    /** Keeps the old feed visible until the replacement first page is ready. */
    override suspend fun refresh() {
        pagingMutex.withLock {
            refreshLocked()
        }
    }

    private suspend fun refreshLocked() {
        val user = EhkoCache.activeUser

        if (!user.isSignedIn) {
            clearLocked()
            return
        }

        val replacement = createSession(user.userId)

        val candidates = replacement.pager.nextPage(PAGE_SIZE) {
            !user.hidesPostsFrom(it.userId)
        }

        val fresh = withMyVotes(candidates, user.userId)

        if (EhkoCache.activeUser.userId != user.userId) return

        replacement.pager.acceptPage()
        session = replacement

        state.value = FeedSnapshot(
            userId = user.userId,
            posts = fresh,
            hasMore = replacement.pager.hasMore,
        )
    }

    /** Builds a new ranking session without changing the currently displayed feed. */
    private suspend fun createSession(userId: String): FeedSession {
        val followingPager = Pager { cursor ->
            service.execute(
                GetFollowingIdsPageQuery(
                    followerId = userId,
                    after = cursor,
                ),
            )
        }

        val followingIds = HashSet<String>()

        while (followingPager.hasMore) {
            followingIds.addAll(followingPager.loadNext())
        }

        val queryTime = clock()

        val candidatePosts = mutableListOf<Post>()
        val audiences = listOf(emptyList<String>()) + (followingIds + userId).sorted().chunked(FOLLOWING_AUTHOR_BATCH_SIZE)
        for (authors in audiences) {
            val pager = Pager { cursor ->
                service.execute(
                    GetRecentVerificationPostsPageQuery(queryTime - PollRules.DURATION_MILLIS, authors, cursor),
                )
            }
            try {
                while (pager.hasMore) candidatePosts.addAll(pager.loadNext())
            } catch (e: FirestoreException) {
                if (e.kind != FirestoreErrorKind.PERMISSION_DENIED || authors.isEmpty()) throw e
            }
        }

        val candidatePolls = mutableListOf<Poll>()
        for (pollId in candidatePosts.filter { it.isVerification }.map { it.pollId }.distinct()) {
            try {
                service.execute(GetPollQuery(pollId))?.let(candidatePolls::add)
            } catch (e: FirestoreException) {
                if (e.kind != FirestoreErrorKind.PERMISSION_DENIED) throw e
            }
        }

        // Some polls may have expired while the data was being loaded.
        val rankedAt = clock()

        val pollsById = candidatePolls
            .filter { PollRules.isVotingOpen(it, rankedAt) }
            .associateBy { it.id }

        val activePosts = candidatePosts
            .filter { it.isVerification && it.pollId in pollsById }
            .distinctBy { it.id }
            .sortedWith(
                FeedRanking.comparator(
                    followingIds = followingIds,
                    pollsById = pollsById,
                    nowMillis = rankedAt,
                ),
            )

        val followingLoaders:
            List<suspend (PageCursor?) -> FeedPostPage<PageCursor>> =
            followingIds.sorted().chunked(FOLLOWING_AUTHOR_BATCH_SIZE).map { authorIds ->

                val loader: suspend (PageCursor?) -> FeedPostPage<PageCursor> =
                    { cursor ->
                        val page = service.execute(
                            GetFollowingFeedPageQuery(
                                authorIds = authorIds,
                                pageSize = PAGE_SIZE,
                                after = cursor,
                            ),
                        )

                        FeedPostPage<PageCursor>(
                            items = page.items,
                            nextCursor = page.nextCursor,
                        )
                    }

                loader
            }

        val pager = WeightedFeedPager<PageCursor>(
            activePollPosts = activePosts,
            followingIds = followingIds,
            followingLoaders = followingLoaders,
            generalLoader = { cursor ->
                val page = service.execute(
                    GetFeedPageQuery(
                        pageSize = PAGE_SIZE,
                        after = cursor,
                        viewerId = userId,
                    ),
                )

                FeedPostPage(
                    items = page.items,
                    nextCursor = page.nextCursor,
                )
            },
        )

        return FeedSession(
            userId = userId,
            pollsById = pollsById,
            pager = pager,
        )
    }

    // Voting uses the existing transaction and notification behavior.
    override suspend fun vote(postId: String, tapped: Vote) {
        val actorId = EhkoCache.activeUser.userId

        val original = state.value.posts.firstOrNull { it.id == postId }
            ?: service.execute(GetPostQuery(postId))
            ?: return

        replace(original.withVote(tapped), actorId)

        val result = try {
            service.execute(
                VoteOnFeedPostTransaction(postId, actorId, tapped),
            )
        } catch (e: FirestoreException) {
            replace(original, actorId)
            throw e
        }

        val previousType = when (result.previousVote) {
            Vote.UP -> NotificationType.POST_LIKE
            Vote.DOWN -> NotificationType.POST_DISLIKE
            Vote.NONE -> null
        }

        if (previousType != null && result.previousVote != result.vote) {
            notifications.retract(
                type = previousType,
                postId = postId,
                recipientId = original.userId,
                eventId = result.previousEventId,
            )
        }

        val nextType = when (result.vote) {
            Vote.UP -> NotificationType.POST_LIKE
            Vote.DOWN -> NotificationType.POST_DISLIKE
            Vote.NONE -> null
        }

        if (nextType != null) {
            notifications.send(
                type = nextType,
                postId = postId,
                preview = original.caption,
                recipientId = original.userId,
                eventId = result.eventId,
            )
        }
    }

    override suspend fun addPost(
        caption: String,
        imageUrls: List<String>,
        photos: List<EncodedPhoto>,
    ) {
        val user = EhkoCache.activeUser

        require(user.isSignedIn)

        val profile = service.execute(
            GetUserProfileQuery(user.userId),
        ) ?: throw FirestoreException(
            FirestoreErrorKind.INVALID_ARGUMENT,
            "User profile not found",
        )

        val isPublic = !profile.isPrivate

        val postId = if (photos.isEmpty()) {
            service.execute(
                AddFeedPostCommand(
                    userId = user.userId,
                    username = user.userName,
                    avatarUrl = user.avatarUrl,
                    imageUrls = imageUrls,
                    caption = caption,
                    isPublic = isPublic,
                ),
            )
        } else {
            if (imageUrls.isNotEmpty()) {
                throw FirestoreException(
                    FirestoreErrorKind.INVALID_ARGUMENT,
                    "A post uses image URLs or stored photos, not both",
                )
            }

            val newPostId = FirestoreIds.newId()

            service.execute(
                AddFeedPostWithPhotosBatch(
                    postId = FirestoreIds.newId(),
                    userId = user.userId,
                    username = user.userName,
                    avatarUrl = user.avatarUrl,
                    caption = caption,
                    photos = photos,
                    isPublic = isPublic,
                ),
            )

            newPostId
        }

        notifications.notifyFollowersOfPost(
            postId = postId,
            authorId = user.userId,
        )

        refresh()
    }
    override suspend fun deletePost(postId: String) {
        val userId = EhkoCache.activeUser.userId

        service.execute(DeleteFeedPostCommand(postId, userId))

        pagingMutex.withLock {
            if (session?.userId == userId) {
                session?.pager?.exclude(postId)
            }

            state.update { snapshot ->
                if (snapshot.userId != userId) {
                    snapshot
                } else {
                    snapshot.copy(
                        posts = snapshot.posts.filterNot { it.id == postId },
                    )
                }
            }
        }

        photos.forget(postId)
    }

    override suspend fun clear() {
        pagingMutex.withLock {
            clearLocked()
        }
    }

    private fun clearLocked() {
        session = null
        state.value = FeedSnapshot()
    }

    override fun onCommentAdded(postId: String) {
        val userId = EhkoCache.activeUser.userId

        state.update { snapshot ->
            if (snapshot.userId != userId) {
                snapshot
            } else {
                snapshot.copy(
                    posts = snapshot.posts.map { post ->
                        if (post.id == postId) {
                            post.copy(commentCount = post.commentCount + 1)
                        } else {
                            post
                        }
                    },
                )
            }
        }
    }

    private suspend fun withMyVotes(
        page: List<Post>,
        userId: String,
    ): List<Post> {
        if (page.isEmpty()) return page

        val votes = service.execute(
            GetFeedVotesQuery(userId, page.map { it.id }),
        )

        return page.map { post ->
            post.copy(myVote = votes[post.id] ?: Vote.NONE)
        }
    }

    private fun replace(post: Post, userId: String) {
        state.update { snapshot ->
            if (snapshot.userId != userId) {
                snapshot
            } else {
                snapshot.copy(
                    posts = snapshot.posts.map {
                        if (it.id == post.id) post else it
                    },
                )
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 10
        const val FOLLOWING_AUTHOR_BATCH_SIZE = 5
    }
}
