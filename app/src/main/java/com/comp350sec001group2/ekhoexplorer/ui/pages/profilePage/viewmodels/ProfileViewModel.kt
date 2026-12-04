
package com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.AppContainer
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Vote
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoLoader
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProfileUiState(
    val displayName: String = "",
    val username: String = "",
    val avatarUrl: String? = null,
    val bio: String = "",
    val isEditingBio: Boolean = false,
    val bioDraft: String = bio,
    val joinDate: String = "",
    val observations: Int = 0,
    val followerCount: Int? = null,
    val followingCount: Int? = null,
    val isFollowing: Boolean? = null,
    val isFollowRequestPending: Boolean? = null,
    val pendingFollowRequestEventId: String? = null,
    val targetAccountPrivate: Boolean = false,
    val isUpdatingFollow: Boolean = false,
    val followErrorMessage: String? = null,
    val postNotificationsEnabled: Boolean? = null,
    val isSavingPostNotifications: Boolean = false,
    val postNotificationsErrorMessage: String? = null,
    val species: Int = 0,
    val verifiedSpecies: Int? = null,
    val journalPrivate: Boolean = false,
    val isPrivate: Boolean = false,
    val isSavingPrivacy: Boolean = false,
    val privacyErrorMessage: String? = null,
    val posts: List<Post> = emptyList(),
    val isLoading: Boolean = true,
    val isSavingBio: Boolean = false,
    val isLoadingPosts: Boolean = false,
    val postsErrorMessage: String? = null,
    val errorMessage: String? = null,
    val isUploadingAvatar: Boolean = false,
    val avatarErrorMessage: String? = null,
    val avatarUploadMessage: String? = null,
    val avatarBitmap: Bitmap? = null,
)

class ProfileViewModel(
    private val container: AppContainer
) : ViewModel() {

    val photos: PhotoLoader = container.photoRepository

    private val joinDateFormatter =
        SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    var uiState by mutableStateOf(ProfileUiState())

    private var loadedUserId: String? = null
        private set

    private suspend fun loadFollowStats(userId: String) {
        try {
            val stats = container.followRepository.getStats(userId)

            if (loadedUserId == userId &&
                EhkoCache.activeUser.userId == userId
            ) {
                uiState = uiState.copy(
                    followerCount = stats.followers,
                    followingCount = stats.following,
                    followErrorMessage = null
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ProfileViewModel", "Could not load follow counts", e)

            if (loadedUserId == userId &&
                EhkoCache.activeUser.userId == userId
            ) {
                uiState = uiState.copy(
                    followErrorMessage = "Could not load follow counts."
                )
            }
        }
    }

    fun uploadAvatar(uri: Uri, contentResolver: ContentResolver) {
        if (uiState.isUploadingAvatar || uiState.isLoading) return

        val userId = loadedUserId ?: return
        val activeUser = EhkoCache.activeUser

        if (!activeUser.isSignedIn || activeUser.userId != userId) {
            return
        }

        uiState = uiState.copy(
            isUploadingAvatar = true,
            avatarErrorMessage = null,
            avatarUploadMessage = null
        )

        viewModelScope.launch {
            try {
                // Read and compress the image.
                val photos = container.photoPreparer.prepare(
                    listOf {
                        contentResolver.openInputStream(uri)
                            ?: throw IOException("Could not open selected image")
                    }
                )

                val photo = photos.single()

                container.updateUserAvatar(userId, photo)

                val savedBitmap = withContext(Dispatchers.Default) {
                    BitmapFactory.decodeByteArray(
                        photo.bytes,
                        0,
                        photo.bytes.size
                    )
                }

                if (loadedUserId == userId &&
                    EhkoCache.activeUser.isSignedIn &&
                    EhkoCache.activeUser.userId == userId
                ) {
                    uiState = uiState.copy(
                        avatarBitmap = savedBitmap,
                        isUploadingAvatar = false,
                        avatarUploadMessage = "Profile picture saved!",
                        avatarErrorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ProfileViewModel", "Could not upload avatar", e)

                if (loadedUserId == userId &&
                    EhkoCache.activeUser.isSignedIn &&
                    EhkoCache.activeUser.userId == userId
                ) {
                    uiState = uiState.copy(
                        isUploadingAvatar = false,
                        avatarErrorMessage =
                            "Could not save profile picture. Please try again."
                    )
                }
            }
        }
    }

    private suspend fun loadAvatar(userId: String) {
        try {
            val avatar = container.getUserAvatar(userId)

            val bitmap = avatar?.let {
                withContext(Dispatchers.Default) {
                    BitmapFactory.decodeByteArray(
                        it.bytes,
                        0,
                        it.bytes.size
                    )
                }
            }

            if (loadedUserId == userId &&
                EhkoCache.activeUser.isSignedIn &&
                EhkoCache.activeUser.userId == userId
            ) {
                uiState = uiState.copy(
                    avatarBitmap = bitmap
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ProfileViewModel", "Could not load avatar", e)
        }
    }

    private suspend fun loadUserPosts(userId: String) {
        uiState = uiState.copy(
            isLoadingPosts = true,
            postsErrorMessage = null
        )

        try {
            val userPosts = container.getUserPosts(userId)

            val existingVotes = container.getUserPostVotes(
                userId,
                userPosts.map { it.id }
            )

            val postsWithVotes = userPosts.map { post ->
                post.copy(
                    myVote = existingVotes[post.id] ?: Vote.NONE
                )
            }.sortedWith(
                compareByDescending<Post> { it.createdAtMillis }
                    .thenByDescending { it.id }
            )

            if (loadedUserId == userId &&
                EhkoCache.activeUser.isSignedIn &&
                EhkoCache.activeUser.userId == userId
            ) {
                uiState = uiState.copy(
                    posts = postsWithVotes,
                    isLoadingPosts = false,
                    postsErrorMessage = null
                )
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ProfileViewModel", "Could not load user posts", e)

            if (loadedUserId == userId &&
                EhkoCache.activeUser.isSignedIn &&
                EhkoCache.activeUser.userId == userId
            ) {
                uiState = uiState.copy(
                    posts = emptyList(),
                    isLoadingPosts = false,
                    postsErrorMessage = "Could not load posts."
                )
            }
        }
    }

    init {
        viewModelScope.launch {
            EhkoCache.activeUserFlow.collectLatest { activeUser ->
                if (activeUser.isSignedIn && !activeUser.isBanned) {
                    try {
                        container.journalCardRepository.observeCards().collect { update ->
                            uiState = uiState.copy(
                                observations = update.value.sumOf { it.observationCount },
                                verifiedSpecies = update.value.count { it.verified },
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("ProfileViewModel", "Could not load journal cards", e)
                    }
                } else {
                    uiState = uiState.copy(
                        observations = 0,
                        verifiedSpecies = null
                    )
                }
            }
        }

        viewModelScope.launch {
            EhkoCache.activeUserFlow.collectLatest { activeUser ->
                loadedUserId = null

                if (!activeUser.isSignedIn) {
                    uiState = ProfileUiState(isLoading = false)
                    return@collectLatest
                }

                // Show the signed-in user's cached information immediately.
                uiState = ProfileUiState(
                    displayName = activeUser.userName,
                    username = activeUser.userName,
                    avatarUrl = activeUser.avatarUrl,
                    isLoading = true
                )

                try {
                    val profile = container.getUserProfile(activeUser.userId)

                    if (profile == null) {
                        uiState = uiState.copy(
                            isLoading = false,
                            errorMessage = "User profile not found."
                        )
                    } else {
                        loadedUserId = activeUser.userId

                        uiState = uiState.copy(
                            displayName = profile.username,
                            username = profile.username,
                            bio = profile.bio,
                            bioDraft = profile.bio,
                            isPrivate = profile.isPrivate,
                            joinDate = profile.createdAt?.let { date ->
                                joinDateFormatter.format(date)
                            } ?: "",
                            isLoading = false,
                            errorMessage = null
                        )

                        loadFollowStats(activeUser.userId)
                        loadAvatar(activeUser.userId)
                        loadUserPosts(activeUser.userId)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("ProfileViewModel", "Could not load profile", e)

                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = "Could not load profile."
                    )
                }
            }
        }
    }

    fun updateBio(newBio: String) {
        uiState = uiState.copy(bio = newBio)
    }

    fun saveBio() {
        if (uiState.isSavingBio ||
            uiState.isLoading ||
            !uiState.isEditingBio
        ) {
            return
        }

        val userId = loadedUserId ?: return
        val activeUser = EhkoCache.activeUser

        if (!activeUser.isSignedIn || activeUser.userId != userId) {
            return
        }

        val newBio = uiState.bioDraft

        if (newBio.length > 160) {
            uiState = uiState.copy(
                errorMessage = "Bio must be 160 characters or fewer."
            )
            return
        }

        uiState = uiState.copy(
            isSavingBio = true,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                container.updateUserBio(userId, newBio)

                if (loadedUserId == userId &&
                    EhkoCache.activeUser.userId == userId
                ) {
                    uiState = uiState.copy(
                        bio = newBio,
                        bioDraft = newBio,
                        isEditingBio = false,
                        isSavingBio = false,
                        errorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ProfileViewModel", "Could not save bio", e)

                if (loadedUserId == userId &&
                    EhkoCache.activeUser.userId == userId
                ) {
                    uiState = uiState.copy(
                        isSavingBio = false,
                        errorMessage =
                            "Could not save bio. Please try again."
                    )
                }
            }
        }
    }

    fun setAccountPrivacy(isPrivate: Boolean) {
        if (uiState.isLoading || uiState.isSavingPrivacy) return

        val userId = loadedUserId ?: return
        val activeUser = EhkoCache.activeUser

        if (!activeUser.isSignedIn || activeUser.userId != userId) {
            return
        }

        if (uiState.isPrivate == isPrivate) return

        uiState = uiState.copy(
            isSavingPrivacy = true,
            privacyErrorMessage = null
        )

        viewModelScope.launch {
            try {
                container.updateAccountPrivacy(userId, isPrivate)

                if (loadedUserId == userId &&
                    EhkoCache.activeUser.isSignedIn &&
                    EhkoCache.activeUser.userId == userId
                ) {
                    uiState = uiState.copy(
                        isPrivate = isPrivate,
                        isSavingPrivacy = false,
                        privacyErrorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "ProfileViewModel",
                    "Could not update account privacy",
                    e
                )

                Log.e(
                    "PrivacyDebug",
                    "Privacy update failed: ${e.message}",
                    e
                )

                if (loadedUserId == userId &&
                    EhkoCache.activeUser.isSignedIn &&
                    EhkoCache.activeUser.userId == userId
                ) {
                    uiState = uiState.copy(
                        isSavingPrivacy = false,

                        privacyErrorMessage = buildString {
                            append("Privacy update failed: ")
                            append(e.message ?: e.javaClass.simpleName)

                            var cause = e.cause
                            while (cause != null) {
                                append(" | Caused by: ")
                                append(cause.message ?: cause.javaClass.simpleName)
                                cause = cause.cause
                            }
                        }

                    )
                }
            }
        }
    }

    fun startEditingBio() {
        Log.d(
            "ProfileViewModel",
            "Edit clicker: isLoading =${uiState.isLoading}, loadedUserId=${loadedUserId != null}"
        )

        if (uiState.isLoading || loadedUserId == null) return

        uiState = uiState.copy(
            isEditingBio = true,
            bioDraft = uiState.bio,
            errorMessage = null
        )

        Log.d(
            "ProfileViewModel",
            "Editing started: ${uiState.isEditingBio}"
        )
    }

    fun updateBioDraft(newBio: String) {
        if (uiState.isSavingBio) return

        uiState = uiState.copy(
            bioDraft = newBio,
            errorMessage = null
        )
    }

    fun cancelEditingBio() {
        if (uiState.isSavingBio) return

        uiState = uiState.copy(
            isEditingBio = false,
            bioDraft = uiState.bio,
            errorMessage = null
        )
    }

    fun clearAvatarMessage() {
        uiState = uiState.copy(
            avatarUploadMessage = null,
            avatarErrorMessage = null
        )
    }

    fun onPostVote(postId: String, tapped: Vote) {
        val userId = loadedUserId ?: return

        if (!EhkoCache.activeUser.isSignedIn ||
            EhkoCache.activeUser.userId != userId
        ) {
            return
        }

        if (uiState.posts.none { it.id == postId }) return

        viewModelScope.launch {
            try {
                container.feedRepository.vote(postId, tapped)

                // Reload authoritative counts and current vote
                // after the Firestore transaction succeeds.
                loadUserPosts(userId)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ProfileViewModel", "Could not vote on post", e)
            }
        }
    }

    fun refreshUserPosts() {
        val userId = loadedUserId ?: return

        if (!EhkoCache.activeUser.isSignedIn ||
            EhkoCache.activeUser.userId != userId
        ) {
            return
        }

        viewModelScope.launch {
            loadUserPosts(userId)
        }
    }

    fun onDeletePost(postId: String, onDeleted: () -> Unit) {
        val userId = loadedUserId ?: return

        if (!EhkoCache.activeUser.isSignedIn ||
            EhkoCache.activeUser.userId != userId ||
            uiState.posts.none {
                it.id == postId && it.userId == userId
            }
        ) {
            return
        }

        viewModelScope.launch {
            try {
                container.feedRepository.deletePost(postId)

                if (loadedUserId == userId &&
                    EhkoCache.activeUser.userId == userId
                ) {
                    uiState = uiState.copy(
                        posts = uiState.posts.filterNot {
                            it.id == postId
                        },
                        postsErrorMessage = null
                    )

                    onDeleted()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ProfileViewModel", "Could not delete post", e)

                if (loadedUserId == userId) {
                    uiState = uiState.copy(
                        postsErrorMessage = "Could not delete post."
                    )
                }
            }
        }
    }
}

// Creates the ViewModel using the existing application container.
val profileViewModelFactory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        ProfileViewModel(app.container)
    }
}
