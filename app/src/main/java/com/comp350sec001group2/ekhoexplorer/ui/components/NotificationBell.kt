
package com.comp350sec001group2.ekhoexplorer.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle

/** Bell with a count badge for unread notifications and pending requests. */
@Composable
fun NotificationBell(
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(onClick = onClick, modifier = modifier) {
        BadgedBox(
            badge = {
                NotificationCountBadge(unreadCount)
            },
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = if (unreadCount > 0)
                    "Notifications, $unreadCount unread or pending"
                else "Notifications",
                tint = AppStyle.colors.textPrimary,
            )
        }
    }
}

/** Shared styling for the bell and the follow requests entry. */
@Composable
fun NotificationCountBadge(count: Int) {
    if (count > 0) {
        Badge(containerColor = MaterialTheme.colorScheme.error) {
            Text(if (count > MAX_SHOWN) "$MAX_SHOWN+" else count.toString())
        }
    }
}

private const val MAX_SHOWN = 99
