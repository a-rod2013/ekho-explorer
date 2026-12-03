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
import com.comp350sec001group2.ekhoexplorer.Business.Database.Pager
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFeedPageQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFeedVotesQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetPostQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions.VoteOnFeedPostTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Notifications.NotificationService
import com.comp350sec001group2.ekhoexplorer.Business.Photos.EncodedPhoto
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

/** The signed-in user comes from [EhkoCache.activeUser]. */
class FirestoreFeedRepository(
    private val service: FirestoreService,
    private val notifications: NotificationService,
    private val photos: PhotoRepository,
) : FeedRepository {

    private val state = MutableStateFlow<List<Post>>(emptyList())

    // Filtering lives here (not in the loaded list) so blocking someone hides their posts instantly.
    override val posts: Flow<List<Post>> = combine(state, EhkoCache.activeUserFlow) { list, user ->
        list.filterNot { user.hidesPostsFrom(it.userId) }
    }

    private val pager = Pager { cursor -> service.execute(GetFeedPageQuery(PAGE_SIZE, cursor)) }

    // Each followed private account has its own paging cursor.
    private val privatePagers = mutableMapOf<String, Pager<Post>>()
    private var feedSourcesReady = false

    private suspend fun prepareFeedSources() {
        if (feedSourcesReady) return

        val user = EhkoCache.activeUser
        if (!user.isSignedIn) return

        val followingIds = service.execute(
            GetFollowingIdsQuery(user.userId)
        )

        // Include the current user's private posts as well.
        val privateAuthors = (followingIds + user.userId).distinct()

        privatePagers.clear()

        for (authorId in privateAuthors) {
            privatePagers[authorId] = Pager { cursor ->
                service.execute(
                    GetFollowedPrivatePostsQuery(
                        authorId = authorId,
                        pageSize = PAGE_SIZE,
                        after = cursor
                    )
                )
            }
        }
        feedSourcesReady = true
    }

    // Get posts: load the next page, then mark which ones I have voted on.
    override suspend fun loadMore() {
        loadNextPage()
        keepLoadingWhileFeedLooksEmpty()
    }

    private suspend fun loadNextPage() {
        prepareFeedSources()

        val newPosts = mutableListOf<Post>()

        // Load the next public page.
        if (pager.hasMore) {
            newPosts += pager.loadNext()
        }

        // Load the next page from each approved followed account.
        for (privatePager in privatePagers.values) {
            if (privatePager.hasMore) {
                newPosts += privatePager.loadNext()
            }
        }

        if (newPosts.isEmpty()) return

        val fresh = withMyVotes(newPosts.distinctBy { it.id })

        state.update { current ->
            (current + fresh)
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<Post> { it.createdAtMillis }
                        .thenByDescending { it.id }
                )
        }
    }

    override suspend fun refresh() {
        pager.reset()
        privatePagers.clear()
        feedSourcesReady = false

        // Prepare new results before replacing the visible feed.
        prepareFeedSources()

        val newPosts = mutableListOf<Post>()

        if (pager.hasMore) {
            newPosts += pager.loadNext()
        }

        for (privatePager in privatePagers.values) {
            if (privatePager.hasMore) {
                newPosts += privatePager.loadNext()
            }
        }

        state.value = withMyVotes(
            newPosts
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<Post> { it.createdAtMillis }
                        .thenByDescending { it.id }
                )
        )

        keepLoadingWhileFeedLooksEmpty()
    }


    // If every loaded post is from a hidden or blocked account, look further before the screen
    // says there are no posts. Gives up after a few pages.
    private suspend fun keepLoadingWhileFeedLooksEmpty() {
        var extraPages = 0
        while (
            (pager.hasMore || privatePagers.values.any { it.hasMore }) &&
            extraPages < MAX_EXTRA_PAGES &&
            isVisibleFeedEmpty()
        ) {
            loadNextPage()
            extraPages++
        }
    }

    private fun isVisibleFeedEmpty(): Boolean {
        val user = EhkoCache.activeUser
        return state.value.none { !user.hidesPostsFrom(it.userId) }
    }

    // Like or dislike: update the screen immediately, then confirm with the database.
    override suspend fun vote(postId: String, tapped: Vote) {
        val original = state.value.firstOrNull { it.id == postId }?: service.execute(GetPostQuery(postId))?: return
        replace(original.withVote(tapped))
        val result = try {
            service.execute(VoteOnFeedPostTransaction(postId, EhkoCache.activeUser.userId, tapped))
        } catch (e: FirestoreException) {
            replace(original)          // undo just this post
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


    // Add a post using the current account's privacy setting.
    override suspend fun addPost(
        caption: String,
        imageUrls: List<String>,
        photos: List<EncodedPhoto>
    ) {
        val user = EhkoCache.activeUser

        require(user.isSignedIn)

        // Retrieve the latest account privacy setting from Firestore.
        val profile = service.execute(
            GetUserProfileQuery(user.userId)
        ) ?: throw FirestoreException(
            FirestoreErrorKind.INVALID_ARGUMENT,
            "User profile not found"
        )

        // Posts from private accounts are not public.
        val isPublic = !profile.isPrivate

        if (photos.isEmpty()) {
            service.execute(
                AddFeedPostCommand(
                    userId = user.userId,
                    username = user.userName,
                    avatarUrl = user.avatarUrl,
                    imageUrls = imageUrls,
                    caption = caption,
                    isPublic = isPublic
                )
            )
        } else {
            if (imageUrls.isNotEmpty()) {
                throw FirestoreException(
                    FirestoreErrorKind.INVALID_ARGUMENT,
                    "A post uses image URLs or stored photos, not both"
                )
            }

            service.execute(
                AddFeedPostWithPhotosBatch(
                    postId = FirestoreIds.newId(),
                    userId = user.userId,
                    username = user.userName,
                    avatarUrl = user.avatarUrl,
                    caption = caption,
                    photos = photos,
                    isPublic = isPublic
                )
            )
        }

        // Reload the feed after publishing.
        refresh()
    }


    // Delete in the database first, then drop it from the screen.
    override suspend fun deletePost(postId: String) {
        service.execute(DeleteFeedPostCommand(postId, EhkoCache.activeUser.userId))
        photos.forget(postId)
        state.update { list -> list.filterNot { it.id == postId } }
    }

    override suspend fun clear() {
        pager.reset()
        privatePagers.clear()
        feedSourcesReady = false
        state.value = emptyList()
    }

    override fun onCommentAdded(postId: String) {
        state.update { list -> list.map { if (it.id == postId) it.copy(commentCount = it.commentCount + 1) else it } }
    }

    private suspend fun withMyVotes(page: List<Post>): List<Post> {
        if (page.isEmpty()) return page
        val votes = service.execute(GetFeedVotesQuery(EhkoCache.activeUser.userId, page.map { it.id }))
        return page.map { it.copy(myVote = votes[it.id] ?: Vote.NONE) }
    }

    private fun replace(post: Post) =
        state.update { list -> list.map { if (it.id == post.id) post else it } }

    private companion object {
        const val PAGE_SIZE = 10
        const val MAX_EXTRA_PAGES = 5
    }
}
