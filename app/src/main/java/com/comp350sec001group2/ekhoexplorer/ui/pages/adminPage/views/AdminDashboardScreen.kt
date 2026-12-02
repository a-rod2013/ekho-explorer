package com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.views

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AdminDashboardScreen(
    onUserManagement: () -> Unit,
    onReports: () -> Unit,
    onContentModeration: () -> Unit,
    onModerationHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        AdminDashboardCard(
            title = "User Management",
            description = "Manage accounts, roles and restrictions",
            onClick = onUserManagement
        )

        AdminDashboardCard(
            title = "Reports",
            description = "Review and resolve submitted reports",
            onClick = onReports
        )

        AdminDashboardCard(
            title = "Content Moderation",
            description = "Review and moderate user content",
            onClick = onContentModeration
        )

        AdminDashboardCard(
            title = "Moderation History",
            description = "Review and reverse administrative actions",
            onClick = onModerationHistory
        )
    }
}

@Composable
private fun AdminDashboardCard(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
