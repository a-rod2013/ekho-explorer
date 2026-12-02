package com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.views

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.viewmodels.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AdminDashboardScreen(
    onUserManagement: () -> Unit,
    onReports: () -> Unit,
    onModerationHistory: () -> Unit,
    vm: AdminModerationViewModel =
        viewModel(factory = adminModerationViewModelFactory)
) {
    val appeals by vm.pendingAppeals.collectAsStateWithLifecycle()
    val reports by vm.pendingReports.collectAsStateWithLifecycle()

    val total = if (appeals != null && reports != null) {
        (appeals ?: 0) + (reports ?: 0)
    } else null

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
            description = "Review account appeals and reported content",
            onClick = onReports,
            pendingCount = total,
            showPendingCount = true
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
    onClick: () -> Unit,
    pendingCount: Int? = null,
    showPendingCount: Boolean = false
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )

                if (showPendingCount) {
                    PendingCountBadge(pendingCount, showLabel = true)
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
internal fun PendingCountBadge(
    count: Int?,
    showLabel: Boolean = false
) {
    if (count == null) {
        Text(
            text = "-",
            style = MaterialTheme.typography.labelSmall
        )
    } else if (count > 0) {
        val label = if (count >= 1000) "999+" else count.toString()

        Badge(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        ) {
            Text(if (showLabel) "$label pending" else label)
        }
    }
}
