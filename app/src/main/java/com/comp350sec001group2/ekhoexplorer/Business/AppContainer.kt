package com.comp350sec001group2.ekhoexplorer.Business

import android.content.Context
import android.util.Log

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Vote
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetFeedVotesQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions.VoteOnFeedPostTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetPostQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetUserPostsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.UpdateUserAvatarCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetUserAvatarQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserAvatar
import com.comp350sec001group2.ekhoexplorer.Business.Photos.EncodedPhoto
import com.comp350sec001group2.ekhoexplorer.Business.Auth.AuthRepository
import com.comp350sec001group2.ekhoexplorer.Business.Auth.FirebaseAuthBackend
import com.comp350sec001group2.ekhoexplorer.Business.Auth.FirebaseAuthRepository
import com.comp350sec001group2.ekhoexplorer.Business.Auth.FirestoreProfileStore
import com.comp350sec001group2.ekhoexplorer.Business.Auth.FirestoreSupportRepository
import com.comp350sec001group2.ekhoexplorer.Business.Auth.SupportRepository
import com.comp350sec001group2.ekhoexplorer.Business.Auth.SessionHooks
import com.comp350sec001group2.ekhoexplorer.Business.Cache.ActiveUser
import com.comp350sec001group2.ekhoexplorer.Business.Cache.AccountStatusStore
import com.comp350sec001group2.ekhoexplorer.Business.Cache.ByteCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FirestoreJournalCardRepository
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCardRepository
import com.comp350sec001group2.ekhoexplorer.Business.Photos.AndroidPhotoEncoder
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoLimits
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Cache.NoByteCache
import com.comp350sec001group2.ekhoexplorer.Business.Cache.PendingCacheClear
import com.comp350sec001group2.ekhoexplorer.Business.Cache.SharedPrefsFlagStore
import com.comp350sec001group2.ekhoexplorer.Business.Cache.TtlTextCache
import com.comp350sec001group2.ekhoexplorer.Business.Species.SpeciesApiService
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins.PinRepository
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FirestorePollRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FirestorePinRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Batches.SeedFeedPostsBatch
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.CommentRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FeedRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FirestoreCommentRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetTrailAccessQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FirestoreFeedRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FirestoreTrailRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FirestoreNotificationRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FirestoreUserRelationsRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.NotificationRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.UserRelationsRepository
import com.comp350sec001group2.ekhoexplorer.Business.Notifications.NotificationService
import com.comp350sec001group2.ekhoexplorer.Business.Photos.CachedPhotoRepository
import com.comp350sec001group2.ekhoexplorer.Business.Photos.FirestorePhotoStore
import com.comp350sec001group2.ekhoexplorer.Business.Photos.NoPhotoCache
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoCache
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoPreparer
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoRepository
import com.comp350sec001group2.ekhoexplorer.Business.Settings.SettingsRepository
import com.comp350sec001group2.ekhoexplorer.Business.Trails.FileWalkStore
import com.comp350sec001group2.ekhoexplorer.Business.Trails.TrailRepository
import com.comp350sec001group2.ekhoexplorer.Business.Trails.WalkSession
import com.comp350sec001group2.ekhoexplorer.Business.Settings.SharedPrefsSettingsRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetUserProfileQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetModerationActionQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfile
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.UpdateUserBioCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.UpdateAccountPrivacyCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.GamificationRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FollowRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.AdminRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FirestoreAdminRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Streams.ObserveUserProfileStream
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect

class AppContainer(
    context: Context,
    photoCache: PhotoCache = NoPhotoCache,
    val byteCache: ByteCache = NoByteCache,
) {
    private val appContext = context.applicationContext
    private val accountStatusStore = AccountStatusStore(context)

    private val service = FirestoreService(Firebase.firestore)
    suspend fun getUserProfile(userId: String): UserProfile? {
        return service.execute(GetUserProfileQuery(userId))
    }

    suspend fun getBanReason(actionId: String): String? {
        return service.execute(GetModerationActionQuery(actionId))
            ?.takeIf { it.action == "ban" }
            ?.reason
    }

    suspend fun updateUserBio(userId: String, bio: String) {
        service.execute(UpdateUserBioCommand(userId, bio))
    }

    suspend fun updateAccountPrivacy(userId: String, isPrivate: Boolean) {
        service.execute(UpdateAccountPrivacyCommand(userId, isPrivate))
    }

    suspend fun getUserPosts(userId: String): List<Post> {
        return service.execute(GetUserPostsQuery(userId))
    }

    /** Loads a notification's post, including the active user's vote. */
    suspend fun getPost(postId: String): Post? {
        val post = service.execute(GetPostQuery(postId)) ?: return null
        val user = EhkoCache.activeUser

        if (user.hidesPostsFrom(post.userId)) return null

        val votes = getUserPostVotes(user.userId, listOf(postId))
        return post.copy(myVote = votes[postId] ?: Vote.NONE)
    }

    suspend fun getUserPostVotes(
        userId: String,
        postIds: List<String>
    ): Map<String, Vote> {
        return postIds.chunked(30).fold(emptyMap()) { votes, chunk ->
            votes + service.execute(GetFeedVotesQuery(userId, chunk))
        }
    }

    suspend fun voteOnProfilePost(
        postId: String,
        userId: String,
        vote: Vote
    ): Vote {
        return service.execute(
            VoteOnFeedPostTransaction(postId, userId, vote)
        ).vote
    }

    suspend fun getUserAvatar(userId: String): UserAvatar? {
        return service.execute(GetUserAvatarQuery(userId))
    }

    suspend fun updateUserAvatar(userId: String, photo: EncodedPhoto) {
        service.execute(UpdateUserAvatarCommand(userId, photo))
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var userProfileJob: Job? = null
    private var suspensionExpiryJob: Job? = null

    val settingsRepository: SettingsRepository = SharedPrefsSettingsRepository(context)

    val adminRepository: AdminRepository = FirestoreAdminRepository(service)

    /** See NotificationService. */
    val notificationService = NotificationService(service)

    val notificationRepository: NotificationRepository = FirestoreNotificationRepository(service, appScope)

    val photoRepository: PhotoRepository = CachedPhotoRepository(FirestorePhotoStore(service), photoCache)

    val photoPreparer = PhotoPreparer()

    val speciesApi = SpeciesApiService(TtlTextCache(byteCache))

    val feedRepository: FeedRepository = FirestoreFeedRepository(service, notificationService, photoRepository)

    private val thumbnailLimits = PhotoLimits(maxEdgePx = 480, targetBytes = 30_000, hardCapBytes = 60_000)
    val journalCardRepository: JournalCardRepository = FirestoreJournalCardRepository(
        service = service,
        photoPreparer = photoPreparer,
        thumbnailPreparer = PhotoPreparer(AndroidPhotoEncoder(thumbnailLimits), thumbnailLimits),
        byteCache = byteCache,
    )

    val gamificationRepository = GamificationRepository(service)

    val pollRepository: PollRepository = FirestorePollRepository(
        service = service,
        notifications = notificationService,
    )

    val pinRepository: PinRepository = FirestorePinRepository(service)

    val devDataTools: com.comp350sec001group2.ekhoexplorer.Business.Dev.DevDataTools by lazy {
        com.comp350sec001group2.ekhoexplorer.Business.Dev.DevDataTools(
            clearData = {
                service.execute(com.comp350sec001group2.ekhoexplorer.Business.Dev.ClearUserDataCommand(EhkoCache.activeUser.userId))
            },
            seeder = com.comp350sec001group2.ekhoexplorer.Business.Dev.DevSeeder(
                repository = journalCardRepository,
                species = com.comp350sec001group2.ekhoexplorer.Business.Dev.INaturalistSeedSource(),
                photos = com.comp350sec001group2.ekhoexplorer.Business.Dev.HttpSeedPhotoFetcher(),
                posts = com.comp350sec001group2.ekhoexplorer.Business.Dev.FirestoreSeedPostWriter(service, photoPreparer) {
                    EhkoCache.activeUser.let { Triple(it.userId, it.userName, it.avatarUrl) }
                },
                location = com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.AndroidObservationLocationSource(appContext),
            ),
            afterChange = {
                journalCardRepository.clear()
                withContext(Dispatchers.IO) { byteCache.clear() }
                try {
                    feedRepository.refresh()
                } catch (e: FirestoreException) {
                    Log.w("AppContainer", "Could not reload the feed: ${e.kind}", e)
                }
            },
        )
    }

    val userRelationsRepository: UserRelationsRepository = FirestoreUserRelationsRepository(service)

    val followRepository = FollowRepository(
        service = service,
        notifications = notificationService
    )

    val trailRepository: TrailRepository = FirestoreTrailRepository(service, byteCache)

    val walkSession = WalkSession(FileWalkStore(java.io.File(context.filesDir, "trail_walk.csv")))

    /** Comments are per post, so each post screen asks for its own repository. */
    fun commentRepositoryFor(postId: String): CommentRepository =
        FirestoreCommentRepository(
            service,
            postId,
            notificationService,
            onCommentAdded = { feedRepository.onCommentAdded(postId) },
        )

    val supportRepository: SupportRepository = FirestoreSupportRepository(service)

    val authRepository: AuthRepository = FirebaseAuthRepository(
        backend = FirebaseAuthBackend(),
        profiles = FirestoreProfileStore(service),
        hooks = object : SessionHooks {
            override suspend fun onSignedIn(user: ActiveUser) {
                EhkoCache.setActiveUser(accountStatusStore.restore(user))
                settingsRepository.load()
                // The blocked list fills in a moment later; the feed re-filters when it arrives.
                appScope.launch {
                    try {
                        userRelationsRepository.load()
                    } catch (e: FirestoreException) {
                        Log.w("AppContainer", "Could not load blocked users: ${e.kind}", e)
                    }
                }

                userProfileJob?.cancel()
                suspensionExpiryJob?.cancel()

                userProfileJob = appScope.launch {
                    try {
                        service.stream(ObserveUserProfileStream(user.userId))
                            .collect { update ->
                                val profile = update.value
                                suspensionExpiryJob?.cancel()

                                if (profile == null ||
                                    update.fromCache ||
                                    update.hasPendingWrites
                                ) {
                                    EhkoCache.updateActiveUser { current ->
                                        if (current.userId == user.userId) {
                                            current.copy(
                                                accountStatusVerified = false,
                                                isAdmin = false
                                            )
                                        } else {
                                            current
                                        }
                                    }
                                    return@collect
                                }

                                if (profile != null &&
                                    !update.fromCache &&
                                    !update.hasPendingWrites
                                ) {
                                    EhkoCache.updateActiveUser { current ->
                                        if (current.userId == user.userId) {
                                            current.copy(
                                                userName = profile.username,
                                                isAdmin = profile.permission == "admin",
                                                accountStatus = profile.effectiveAccountStatus,
                                                suspendedUntil = profile.suspendedUntil?.time,
                                                    lastStatusActionId = profile.lastStatusActionId,
                                                accountStatusVerified = true
                                            )
                                        } else {
                                            current
                                        }
                                    }
                                    val expiration = profile.suspendedUntil?.time

                                    accountStatusStore.save(
                                        user.userId,
                                        profile.accountStatus,
                                        expiration
                                    )

                                    if (profile.accountStatus == "suspended" &&
                                        expiration != null
                                    ) {
                                        suspensionExpiryJob = appScope.launch {
                                            while (System.currentTimeMillis() < expiration) {
                                                delay(
                                                    (expiration - System.currentTimeMillis())
                                                        .coerceIn(1L, 60_000L)
                                                )
                                            }

                                            EhkoCache.updateActiveUser { current ->
                                                if (current.userId == user.userId &&
                                                    current.accountStatusVerified &&
                                                    current.accountStatus == "suspended" &&
                                                    current.suspendedUntil == expiration
                                                ) {
                                                    current.copy(accountStatus = "active")
                                                } else {
                                                    current
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                    } catch (e: FirestoreException) {
                        suspensionExpiryJob?.cancel()
                        EhkoCache.updateActiveUser { current ->
                            if (current.userId == user.userId) {
                                current.copy(
                                    accountStatusVerified = false,
                                    isAdmin = false
                                )
                            } else {
                                current
                            }
                        }

                        Log.w("AppContainer", "Could not observe user profile: ${e.kind}", e)
                    }
                }

                appScope.launch {
                    try {
                        val access = service.execute(GetTrailAccessQuery(user.userId))
                        EhkoCache.updateActiveUser { current ->
                            if (current.userId == user.userId) {
                                current.copy(following = access.following)
                            } else {
                                current
                            }
                        }
                    } catch (e: FirestoreException) {
                        Log.w("AppContainer", "Could not load trail access: ${e.kind}", e)
                    }
                }
            }

            override suspend fun onSignedOut() {
                userProfileJob?.cancel()
                userProfileJob = null
                suspensionExpiryJob?.cancel()
                suspensionExpiryJob = null

                feedRepository.clear()
                trailRepository.clear()
                journalCardRepository.clear()
                withContext(Dispatchers.IO) { byteCache.clear() }
                PendingCacheClear(SharedPrefsFlagStore(appContext)).request()
                EhkoCache.clear()
            }
        },
        scope = appScope,
    )

    /** DEV ONLY - writes sample posts to db */
    fun seedSamplePosts() {
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                service.execute(SeedFeedPostsBatch(userId = TEST_USER_ID))
                Log.i("Seed", "Sample posts written. Set SEED_SAMPLE_POSTS to false and relaunch.")
            } catch(e: FirestoreException) {
                Log.w("Seed", "Seeding failed: ${e.kind}", e)
            }
        }
    }

    private companion object{
        const val TEST_USER_ID = "test-user"
    }
}
