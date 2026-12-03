
package com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories

import android.util.Log
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.Batches.MarkNotificationsReadBatch
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.AppNotification
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationType
import com.comp350sec001group2.ekhoexplorer.Business.Database.Streams.ObserveNotificationsStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn

/** The active user's notification inbox. */
interface NotificationRepository {
    /** Newest first. Empty when signed out or notifications are disabled. */
    val notifications: Flow<List<AppNotification>>

    /** All unread notifications, including follow requests. */
    val unreadCount: Flow<Int>

    /** Unread follow request notifications. */
    val unreadFollowRequestCount: Flow<Int>

    /** Total unread count displayed on the notification bell. */
    val badgeCount: Flow<Int>

    suspend fun markRead(notificationId: String)
    suspend fun markAllRead()
}

class FirestoreNotificationRepository(
    private val service: FirestoreService,
    scope: CoroutineScope,
) : NotificationRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    private val inboxState: Flow<NotificationInboxState> =
        EhkoCache.activeUserFlow
            .map { it.userId to it.settings.notificationsEnabled }
            .distinctUntilChanged()
            .flatMapLatest { (userId, enabled) ->
                if (userId.isEmpty() || !enabled) {
                    flowOf(
                        NotificationInboxState(
                            userId = userId,
                            notificationsEnabled = enabled,
                        )
                    )
                } else {
                    service.stream(ObserveNotificationsStream(userId))
                        .map {
                            NotificationInboxState(
                                userId = userId,
                                notificationsEnabled = enabled,
                                notifications = it.value,
                            )
                        }
                        .catch { e ->
                            Log.w(
                                "NotificationRepository",
                                "Inbox stream failed",
                                e
                            )
                            emit(NotificationInboxState(userId, enabled))
                        }
                        .onStart {
                            emit(NotificationInboxState(userId, enabled))
                        }
                }
            }
            .shareIn(
                scope,
                SharingStarted.WhileSubscribed(
                    STOP_DELAY_MILLIS,
                    replayExpirationMillis = 0
                ),
                replay = 1,
            )

    override val notifications: Flow<List<AppNotification>> =
        inboxState.map { it.notifications }.distinctUntilChanged()

    override val unreadCount: Flow<Int> =
        inboxState.map { it.badgeCount }.distinctUntilChanged()

    override val unreadFollowRequestCount: Flow<Int> =
        inboxState.map { it.unreadFollowRequestCount }.distinctUntilChanged()

    override val badgeCount: Flow<Int> = unreadCount

    override suspend fun markRead(notificationId: String) {
        val userId = EhkoCache.activeUser.userId
        if (userId.isEmpty()) return
        service.execute(
            MarkNotificationsReadBatch(userId, listOf(notificationId))
        )
    }

    override suspend fun markAllRead() {
        val userId = EhkoCache.activeUser.userId
        if (userId.isEmpty()) return

        val state = inboxState.first()
        if (state.userId != userId ||
            EhkoCache.activeUser.userId != userId
        ) return

        val unread = state.notifications
            .filter { !it.isRead }
            .map { it.id }

        if (unread.isEmpty()) return

        service.execute(MarkNotificationsReadBatch(userId, unread))
    }

    private companion object {
        const val STOP_DELAY_MILLIS = 5_000L
    }
}

/** Notification counts derived from the active user's inbox. */
internal data class NotificationInboxState(
    val userId: String = "",
    val notificationsEnabled: Boolean = false,
    val notifications: List<AppNotification> = emptyList(),
) {
    val unreadFollowRequestCount: Int
        get() = if (notificationsEnabled) {
            notifications.count {
                !it.isRead && it.type == NotificationType.FOLLOW_REQUEST
            }
        } else {
            0
        }

    val badgeCount: Int
        get() = if (notificationsEnabled) {
            notifications.count { !it.isRead }
        } else {
            0
        }
}
