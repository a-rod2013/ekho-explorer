
package com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.AppNotification
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationInboxStateTest {

    private fun notification(type: NotificationType, read: Boolean) = AppNotification(
        id = type.name,
        type = type,
        actorId = "actor",
        actorName = "actor",
        actorAvatarUrl = null,
        postId = "",
        commentId = null,
        preview = "",
        isRead = read,
        createdAtMillis = 0L,
    )

    @Test
    fun unreadFollowRequestCountsTowardsBothBadges() {
        val state = NotificationInboxState(
            notificationsEnabled = true,
            notifications = listOf(
                notification(NotificationType.FOLLOW_REQUEST, false),
            ),
        )

        assertEquals(1, state.badgeCount)
        assertEquals(1, state.unreadFollowRequestCount)
    }

    @Test
    fun regularNotificationsOnlyCountTowardsBellBadge() {
        val state = NotificationInboxState(
            notificationsEnabled = true,
            notifications = listOf(
                notification(NotificationType.POST_LIKE, false),
                notification(NotificationType.POST_COMMENT, false),
            ),
        )

        assertEquals(2, state.badgeCount)
        assertEquals(0, state.unreadFollowRequestCount)
    }

    @Test
    fun mixedNotificationsAreCountedCorrectly() {
        val state = NotificationInboxState(
            notificationsEnabled = true,
            notifications = listOf(
                notification(NotificationType.FOLLOW_REQUEST, false),
                notification(NotificationType.FOLLOW_REQUEST, true),
                notification(NotificationType.POST_LIKE, false),
                notification(NotificationType.POST_COMMENT, false),
            ),
        )

        assertEquals(3, state.badgeCount)
        assertEquals(1, state.unreadFollowRequestCount)
    }

    @Test
    fun markingAllAsReadClearsBothBadges() {
        val state = NotificationInboxState(
            notificationsEnabled = true,
            notifications = listOf(
                notification(NotificationType.FOLLOW_REQUEST, false),
                notification(NotificationType.POST_LIKE, false),
            ),
        )

        val readState = state.copy(
            notifications = state.notifications.map {
                it.copy(isRead = true)
            }
        )

        assertEquals(0, readState.badgeCount)
        assertEquals(0, readState.unreadFollowRequestCount)
        assertEquals(2, readState.notifications.size)
    }

    @Test
    fun disabledNotificationsHideBothBadges() {
        val state = NotificationInboxState(
            notificationsEnabled = false,
            notifications = listOf(
                notification(NotificationType.FOLLOW_REQUEST, false),
                notification(NotificationType.POST_LIKE, false),
            ),
        )

        assertEquals(0, state.badgeCount)
        assertEquals(0, state.unreadFollowRequestCount)
    }

    @Test
    fun emptyInboxHasNoBadges() {
        val state = NotificationInboxState(
            notificationsEnabled = true,
        )

        assertEquals(0, state.badgeCount)
        assertEquals(0, state.unreadFollowRequestCount)
    }
}
