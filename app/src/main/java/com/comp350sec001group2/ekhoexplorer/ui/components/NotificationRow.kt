package com.comp350sec001group2.ekhoexplorer.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.AppNotification
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.NotificationType
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle

@Composable
fun NotificationRow(notification: AppNotification, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val d = AppStyle.dimens
    val isModeration = notification.type == NotificationType.POST_REMOVED ||
        notification.type == NotificationType.PHOTO_REMOVED

    val context = LocalContext.current
    val app = context.applicationContext as? EkhoApp

    val avatarBitmap by produceState<Bitmap?>(
        initialValue = null,
        notification.actorId
    ) {
        value = null

        if (!isModeration && app != null && notification.actorId.isNotBlank()) {
            value = try {
                val avatar = app.container.getUserAvatar(
                    notification.actorId
                )

                avatar?.let {
                    withContext(Dispatchers.Default) {
                        BitmapFactory.decodeByteArray(
                            it.bytes,
                            0,
                            it.bytes.size
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "NotificationRow",
                    "Could not load notification sender avatar",
                    e
                )
                null
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (notification.isRead) AppStyle.colors.background else AppStyle.colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = d.lg, vertical = d.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d.md),
    ) {
        if (isModeration) {
            Box(
                modifier = Modifier.size(d.avatar),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Administrative notice",
                    tint = Color(0xFFB7791F),
                    modifier = Modifier.size(d.xl)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(d.avatar)
                    .clip(CircleShape)
                    .background(AppStyle.colors.surface),
                contentAlignment = Alignment.Center
            ) {
                when {
                    avatarBitmap != null -> {
                        Image(
                            bitmap = avatarBitmap!!.asImageBitmap(),
                            contentDescription =
                                "Profile picture of ${notification.actorName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    !notification.actorAvatarUrl.isNullOrBlank() -> {
                        AsyncImage(
                            model = notification.actorAvatarUrl,
                            contentDescription =
                                "Profile picture of ${notification.actorName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    else -> {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Default profile picture",
                            modifier = Modifier.fillMaxSize(),
                            tint = AppStyle.colors.textSecondary
                        )
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            if (isModeration) {
                Text(
                    text = "ADMIN NOTICE",
                    style = AppStyle.type.caption,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB7791F)
                )
            }
            Text(
                text = "${notification.actorName} ${notification.type.message()}",
                style = AppStyle.type.caption,
                fontWeight = if (isModeration) FontWeight.Bold else null,
                color = AppStyle.colors.textPrimary,
            )
            if (notification.preview.isNotBlank()) {
                Text(
                    text = if (isModeration) "Reason: ${notification.preview}" else notification.preview,
                    style = AppStyle.type.caption,
                    color = AppStyle.colors.textSecondary,
                    maxLines = if (isModeration) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = timeAgo(notification.createdAtMillis),
                style = AppStyle.type.captionAction,
                color = AppStyle.colors.textSecondary,
            )
            if (notification.type == NotificationType.PHOTO_REMOVED) {
                Text(
                    text = "View post",
                    style = AppStyle.type.captionAction,
                    color = AppStyle.colors.accent,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (!notification.isRead) {
            Box(
                Modifier
                    .size(d.dot)
                    .clip(CircleShape)
                    .background(AppStyle.colors.accent),
            )
        }
    }
}

private fun NotificationType.message(): String = when (this) {
    NotificationType.POST_LIKE -> "liked your post"
    NotificationType.POST_DISLIKE -> "disliked your post"
    NotificationType.COMMENT_LIKE -> "liked your comment"
    NotificationType.COMMENT_DISLIKE -> "disliked your comment"
    NotificationType.POST_COMMENT -> "commented on your post"
    NotificationType.COMMENT_REPLY -> "replied to your comment"
    NotificationType.POST_REMOVED -> "removed your post"
    NotificationType.PHOTO_REMOVED -> "removed a photo from your post"
    NotificationType.FOLLOW -> "started following you"
    NotificationType.FOLLOWED_POST -> "published a feed post"
    NotificationType.FOLLOW_REQUEST -> "requested to follow you"
    NotificationType.FOLLOW_REQUEST_ACCEPTED -> "accepted your follow request"
}


internal fun timeAgo(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (epochMillis <= 0L) return "now"
    val minutes = ((nowMillis - epochMillis) / MINUTE_MILLIS).coerceAtLeast(0)
    return when {
        minutes < 1 -> "now"
        minutes < 60 -> "${minutes}m"
        minutes < 60 * 24 -> "${minutes / 60}h"
        minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)}d"
        else -> "${minutes / (60 * 24 * 7)}w"
    }
}

private const val MINUTE_MILLIS = 60_000L
