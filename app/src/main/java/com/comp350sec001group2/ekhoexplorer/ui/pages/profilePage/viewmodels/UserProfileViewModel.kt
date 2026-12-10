
package com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.comp350sec001group2.ekhoexplorer.Business.AppContainer
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Vote
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class UserProfileViewModel(
    private val targetUserId: String,
    private val container: AppContainer
) : ViewModel() {

    val photos: PhotoLoader = container.photoRepository

    private val joinDateFormatter =
        SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    var uiState by mutableStateOf(ProfileUiState())
        private set

    var isBlocking by mutableStateOf(false)
        private set

    var blockErrorMessage by mutableStateOf<String?>(null)
        private set

    var isUnhiding by mutableStateOf(false)
        private set

    var unhideErrorMessage by mutableStateOf<String?>(null)
        private set

    val canFollow: Boolean
        get() = EhkoCache.activeUser.isSignedIn &&
            EhkoCache.activeUser.userId != targetUserId

    init {
        loadProfile()
    }

    private fun loadProfile() {
        if (targetUserId.isBlank()) {
            uiState = ProfileUiState(
                isLoading = false,
                errorMessage = "User not found."
            )
            return
        }

        uiState = ProfileUiState(isLoading = true)

        viewModelScope.launch {
            try {
                val profile = container.getUserProfile(targetUserId)

                if (profile == null) {
                    uiState = ProfileUiState(
                        isLoading = false,
                        errorMessage = "User profile not found."
                    )
                    return@launch
                }

                uiState = ProfileUiState(
                    displayName = profile.username,
                    username = profile.username,
                    bio = profile.bio,
                    targetAccountPrivate = profile.isPrivate,
                    joinDate = profile.createdAt?.let {
                        joinDateFormatter.format(it)
                    } ?: "",
                    isLoading = false
                )


                loadFollowInfo()
                loadAvatar()

                // Only load posts when the viewer has permission to see them.
                val viewer = EhkoCache.activeUser

                val isOwnProfile =
                    viewer.isSignedIn && viewer.userId == targetUserId

                val canViewPosts =
                    !profile.isPrivate ||
                        isOwnProfile ||
                        uiState.isFollowing == true

                if (canViewPosts) {
                    loadUserPosts()
                } else {
                    uiState = uiState.copy(
                        posts = emptyList(),
                        observations = 0,
                        isLoadingPosts = false,
                        postsErrorMessage = null
                    )
                }


                when (
                    val result =
                        com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.VisitorRules.loadVerifiedCount(
                            container.journalCardRepository,
                            targetUserId
                        )
                ) {
                    is com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.VerifiedCount.Count ->
                        uiState = uiState.copy(
                            verifiedSpecies = result.value
                        )

                    com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.VerifiedCount.Private ->
                        uiState = uiState.copy(
                            journalPrivate = true
                        )

                    com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.VerifiedCount.Unavailable ->
                        Unit
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "UserProfileViewModel",
                    "Could not load profile for $targetUserId",
                    e
                )

                uiState = ProfileUiState(
                    isLoading = false,
                    errorMessage = "Could not load profile."
                )
            }
        }
    }

    private suspend fun loadFollowInfo() {
        try {
            val following = if (canFollow) {
                container.followRepository.isFollowing(targetUserId)
            } else {
                null
            }

            val postNotificationsEnabled = if (following == true) {
                container.followRepository.getPostNotificationsEnabled(
                    targetUserId,
                )
            } else {
                false
            }

            // Retrieve the original event ID of the pending request.
            val pendingEventId = if (canFollow && following == false) {
                container.followRepository.getPendingFollowRequestEventId(
                    targetUserId
                )
            } else {
                null
            }

            // Preserve the identity of the currently displayed request.
            uiState = uiState.copy(
                isFollowing = following,
                isFollowRequestPending =
                    if (canFollow) pendingEventId != null else null,
                pendingFollowRequestEventId = pendingEventId,
                postNotificationsEnabled = postNotificationsEnabled,
                postNotificationsErrorMessage = null,
            )

            val stats = container.followRepository.getStats(targetUserId)

            uiState = uiState.copy(
                followerCount = stats.followers,
                followingCount = stats.following,
                followErrorMessage = null
            )

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(
                "UserProfileViewModel",
                "Could not load follow information",
                e
            )

            uiState = uiState.copy(
                followErrorMessage = "Could not load follow information."
            )
        }
    }

    // Blocks the account whose profile is currently being viewed.
    fun blockUser(onSuccess: () -> Unit) {
        val me = EhkoCache.activeUser

        if (
            !me.isSignedIn ||
            !me.canInteract ||
            targetUserId.isBlank() ||
            targetUserId == me.userId ||
            targetUserId in me.blockedUserIds ||
            isBlocking ||
            isUnhiding
        ) return

        isBlocking = true
        blockErrorMessage = null

        viewModelScope.launch {
            try {
                container.userRelationsRepository.block(targetUserId)

                if (EhkoCache.activeUser.userId == me.userId) {
                    onSuccess()
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.w(
                    "UserProfileViewModel",
                    "Could not block account",
                    e
                )

                blockErrorMessage = "Could not block this account."

            } finally {
                isBlocking = false
            }
        }
    }

    // Clears an error after it has been dismissed.
    fun clearBlockError() {
        blockErrorMessage = null
    }

    // Restores the target account's posts to the feed.
    fun unhideUserPosts() {
        val me = EhkoCache.activeUser

        if (
            !me.canInteract ||
            targetUserId.isBlank() ||
            targetUserId == me.userId ||
            targetUserId !in me.hiddenUserIds ||
            targetUserId in me.blockedUserIds ||
            isUnhiding ||
            isBlocking
        ) return

        isUnhiding = true
        unhideErrorMessage = null

        viewModelScope.launch {
            try {
                container.userRelationsRepository
                    .unhidePostsFrom(targetUserId)

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.w(
                    "UserProfileViewModel",
                    "Could not unhide account posts",
                    e
                )

                unhideErrorMessage =
                    "Could not unhide this account's posts."

            } finally {
                isUnhiding = false
            }
        }
    }

    // Clears an error after it has been dismissed.
    fun clearUnhideError() {
        unhideErrorMessage = null
    }

    fun toggleFollow() {
        if (!canFollow ||
            uiState.isUpdatingFollow ||
            uiState.isSavingPostNotifications ||
            uiState.isLoading
        ) return

        val currentlyFollowing = uiState.isFollowing ?: return
        val requestPending = uiState.isFollowRequestPending ?: return
        val accountPrivate = uiState.targetAccountPrivate

        if (
            !currentlyFollowing &&
            !requestPending &&
            !EhkoCache.activeUser.canInteract
        ) return

        uiState = uiState.copy(
            isUpdatingFollow = true,
            followErrorMessage = null
        )

        viewModelScope.launch {
            try {
                when {
                    // Existing followers can unfollow either account type.
                    currentlyFollowing -> {
                        container.followRepository.setFollowing(
                            targetUserId,
                            false
                        )

                        uiState = uiState.copy(
                            isFollowing = false,
                            isFollowRequestPending = false,
                            pendingFollowRequestEventId = null
                        )
                    }

                    // Cancel only the pending request currently displayed.
                    requestPending -> {
                        val eventId = uiState.pendingFollowRequestEventId
                            ?: error("Pending request has no event ID")

                        container.followRepository.cancelFollowRequest(
                            targetUserId = targetUserId,
                            eventId = eventId
                        )

                        uiState = uiState.copy(
                            isFollowRequestPending = false,
                            pendingFollowRequestEventId = null
                        )
                    }

                    // Private accounts require a follow request.
                    accountPrivate -> {
                        val eventId =
                            container.followRepository.sendFollowRequest(
                                targetUserId
                            )

                        uiState = uiState.copy(
                            isFollowRequestPending = true,
                            pendingFollowRequestEventId = eventId
                        )
                    }

                    // Public accounts can be followed immediately.
                    else -> {
                        container.followRepository.setFollowing(
                            targetUserId,
                            true
                        )

                        uiState = uiState.copy(
                            isFollowing = true,
                            isFollowRequestPending = false,
                            pendingFollowRequestEventId = null
                        )
                    }
                }

                // Refresh the relationship and follower counts.
                loadFollowInfo()


                // Refresh visible posts when the follow relationship changes.
                val viewer = EhkoCache.activeUser

                val canViewPosts =
                    !uiState.targetAccountPrivate ||
                        (viewer.isSignedIn && viewer.userId == targetUserId) ||
                        uiState.isFollowing == true

                if (canViewPosts) {
                    loadUserPosts()
                } else {
                    uiState = uiState.copy(
                        posts = emptyList(),
                        observations = 0,
                        isLoadingPosts = false
                    )
                }


            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "UserProfileViewModel",
                    "Could not update follow relationship",
                    e
                )

                uiState = uiState.copy(
                    followErrorMessage =
                        "Could not update follow status. Please try again."
                )
            } finally {
                uiState = uiState.copy(
                    isUpdatingFollow = false
                )
            }
        }
    }

    fun setPostNotificationsEnabled(enabled: Boolean) {
        if (!canFollow ||
            uiState.isFollowing != true ||
            uiState.isUpdatingFollow ||
            uiState.isSavingPostNotifications ||
            uiState.isLoading
        ) return

        val previous = uiState.postNotificationsEnabled ?: return
        if (enabled == previous) return

        val viewerId = EhkoCache.activeUser.userId

        uiState = uiState.copy(
            isSavingPostNotifications = true,
            postNotificationsErrorMessage = null,
        )

        viewModelScope.launch {
            try {
                if (EhkoCache.activeUser.userId != viewerId) {
                    return@launch
                }

                container.followRepository.setPostNotificationsEnabled(
                    targetUserId = targetUserId,
                    enabled = enabled,
                )

                if (EhkoCache.activeUser.userId == viewerId) {
                    uiState = uiState.copy(
                        postNotificationsEnabled = enabled,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "UserProfileViewModel",
                    "Could not update post notifications",
                    e,
                )

                if (EhkoCache.activeUser.userId == viewerId) {
                    uiState = uiState.copy(
                        postNotificationsErrorMessage =
                            "Could not save notification preference. Please try again.",
                    )
                }
            } finally {
                uiState = uiState.copy(
                    isSavingPostNotifications = false,
                )
            }
        }
    }

    fun onPostVote(postId: String, vote: Vote) {
        if (!EhkoCache.activeUser.canInteract) return
        val currentPosts = uiState.posts
        val targetPost = currentPosts.firstOrNull {
            it.id == postId
        } ?: return

        val oldVote = targetPost.myVote
        val newVote = if (oldVote == vote) Vote.NONE else vote

        var upDelta = 0
        var downDelta = 0

        if (oldVote == Vote.UP) upDelta -= 1
        if (oldVote == Vote.DOWN) downDelta -= 1

        if (newVote == Vote.UP) upDelta += 1
        if (newVote == Vote.DOWN) downDelta += 1

        val updatedPosts = currentPosts.map { post ->
            if (post.id == postId) {
                post.copy(
                    myVote = newVote,
                    upCount = (post.upCount + upDelta).coerceAtLeast(0),
                    downCount = (post.downCount + downDelta).coerceAtLeast(0)
                )
            } else {
                post
            }
        }

        uiState = uiState.copy(posts = updatedPosts)

        viewModelScope.launch {
            try {
                container.feedRepository.vote(postId, vote)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "UserProfileViewModel",
                    "Could not vote on post $postId",
                    e
                )
            }
        }
    }

    private suspend fun loadAvatar() {
        try {
            val avatar = container.getUserAvatar(targetUserId)

            val bitmap = avatar?.let {
                withContext(Dispatchers.Default) {
                    BitmapFactory.decodeByteArray(
                        it.bytes,
                        0,
                        it.bytes.size
                    )
                }
            }

            uiState = uiState.copy(
                avatarBitmap = bitmap
            )

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(
                "UserProfileViewModel",
                "Could not load avatar for $targetUserId",
                e
            )
        }
    }

    private suspend fun loadUserPosts() {
        uiState = uiState.copy(
            isLoadingPosts = true
        )

        try {
            val userPosts = container.getUserPosts(targetUserId)
            val activeUser = EhkoCache.activeUser

            val votes = if (activeUser.isSignedIn) {
                container.getUserPostVotes(
                    activeUser.userId,
                    userPosts.map { it.id }
                )
            } else {
                emptyMap()
            }

            val postsWithVotes = userPosts.map { post ->
                post.copy(
                    myVote = votes[post.id] ?: Vote.NONE
                )
            }.sortedWith(
                compareByDescending<Post> {
                    it.createdAtMillis
                }.thenByDescending {
                    it.id
                }
            )

            uiState = uiState.copy(
                posts = postsWithVotes,
                observations = postsWithVotes.size,
                isLoadingPosts = false
            )

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(
                "UserProfileViewModel",
                "Could not load posts for $targetUserId",
                e
            )

            uiState = uiState.copy(
                isLoadingPosts = false
            )
        }
    }
}

class UserProfileViewModelFactory(
    private val userId: String,
    private val container: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {
        return UserProfileViewModel(
            userId,
            container
        ) as T
    }
}
