package com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.views

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.viewmodels.AdminUserManagementViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.viewmodels.adminUserManagementViewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfile
import androidx.compose.ui.Alignment

@Composable
fun AdminUserManagementScreen(
    viewModel: AdminUserManagementViewModel = viewModel(
        factory = adminUserManagementViewModelFactory
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var statusFilter by remember { mutableStateOf("All") }
    var roleExpanded by remember { mutableStateOf(false) }
    var statusExpanded by remember { mutableStateOf(false) }

    val filteredUsers = state.filteredUsers.filter {
        statusFilter == "All" ||
            it.effectiveAccountStatus.equals(statusFilter, ignoreCase = true)
    }

    var selectedUser by remember { mutableStateOf<UserProfile?>(null) }
    var showFlagDialog by remember { mutableStateOf(false) }
    var flagReason by remember { mutableStateOf("") }

    var showBanDialog by remember { mutableStateOf(false) }
    var banReason by remember { mutableStateOf("") }

    var showLiftDialog by remember { mutableStateOf(false) }
    var liftReason by remember { mutableStateOf("") }

    var showSuspendDialog by remember { mutableStateOf(false) }
    var suspensionReason by remember { mutableStateOf("") }
    var suspensionDays by remember { mutableStateOf(1) }

    selectedUser?.let { user ->
        if (showBanDialog) {
            val isBanned = user.effectiveAccountStatus == "banned"
            val action = if (isBanned) "Unban Account" else "Ban Account"

            AlertDialog(
                onDismissRequest = { showBanDialog = false },
                title = { Text(action) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (isBanned)
                                "Restore this user's account access."
                            else
                                "Block this user's account access until an administrator removes the ban."
                        )

                        if (isBanned) {
                            OutlinedTextField(
                                value = banReason,
                                onValueChange = {
                                    if (it.length <= 500) {
                                        banReason = it
                                    }
                                },
                                label = { Text("Reason") },
                                supportingText = {
                                    Text("${banReason.length}/500")
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text("Select a reason")

                            listOf(
                                "Inappropriate content",
                                "Harassment or bullying",
                                "Spam or misleading content",
                                "Misuse of application features",
                                "Repeated community guideline violations"
                            ).forEach { reason ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = banReason == reason,
                                        onClick = { banReason = reason }
                                    )
                                    Text(reason)
                                }
                            }

                            Text(
                                "The selected reason will be visible to the user.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.setUserBan(user, banReason)
                            showBanDialog = false
                            selectedUser = null
                        },
                        enabled = banReason.isNotBlank()
                            && !state.isSubmitting
                    ) {
                        Text(action)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showBanDialog = false }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        } else if (showLiftDialog) {
            AlertDialog(
                onDismissRequest = { showLiftDialog = false },
                title = { Text("Lift Suspension") },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Restore this user's account permissions.")

                        OutlinedTextField(
                            value = liftReason,
                            onValueChange = {
                                if (it.length <= 500) {
                                    liftReason = it
                                }
                            },
                            label = { Text("Reason") },
                            supportingText = {
                                Text("${liftReason.length}/500")
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.liftSuspension(user, liftReason)
                            showLiftDialog = false
                            selectedUser = null
                        },
                        enabled = liftReason.isNotBlank()
                            && !state.isSubmitting
                    ) {
                        Text("Lift Suspension")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showLiftDialog = false }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        } else if (showSuspendDialog) {
            AlertDialog(
                onDismissRequest = {
                    showSuspendDialog = false
                },
                title = {
                    Text("Suspend Account")
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Select suspension duration")

                        listOf(1, 3, 7, 30).forEach { days ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = suspensionDays == days,
                                    onClick = { suspensionDays = days }
                                )

                                Text(
                                    if (days == 1) "24 hours"
                                    else "$days days"
                                )
                            }
                        }

                        OutlinedTextField(
                            value = suspensionReason,
                            onValueChange = {
                                if (it.length <= 500) {
                                    suspensionReason = it
                                }
                            },
                            label = { Text("Reason") },
                            supportingText = {
                                Text("${suspensionReason.length}/500")
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.suspendUser(
                                user = user,
                                suspensionDays = suspensionDays,
                                reason = suspensionReason
                            )

                            showSuspendDialog = false
                            selectedUser = null
                        },
                        enabled = suspensionReason.isNotBlank()
                            && !state.isSubmitting
                    ) {
                        Text("Suspend")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showSuspendDialog = false }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        } else if (showFlagDialog) {
            AlertDialog(
                onDismissRequest = { showFlagDialog = false },
                title = {
                    Text(
                        if (user.isFlagged)
                            "Remove Flag"
                        else
                            "Flag Account"
                    )
                },
                text = {
                    OutlinedTextField(
                        value = flagReason,
                        onValueChange = {
                            if (it.length <= 500) {
                                flagReason = it
                            }
                        },
                        label = { Text("Reason") },
                        supportingText = {
                            Text("${flagReason.length}/500")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.setUserFlag(user, flagReason)
                            showFlagDialog = false
                            selectedUser = null
                        },
                        enabled = flagReason.isNotBlank() &&
                            !state.isSubmitting
                    ) {
                        Text("Confirm")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showFlagDialog = false }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { selectedUser = null },
                title = { Text(user.username) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (user.permission == "admin")
                                "Administrator"
                            else
                                "General User"
                        )
                        Text(
                            "Status: ${user.effectiveAccountStatus.replaceFirstChar { it.uppercase() }}"
                        )

                        if (user.effectiveAccountStatus == "suspended") {
                            user.suspendedUntil?.let { expiration ->
                                Text("Suspended until: $expiration")
                            }
                        }

                        if (user.isFlagged) {
                            Text(
                                text = "Flagged for review",
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                flagReason = ""
                                showFlagDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (user.isFlagged)
                                    "Remove Flag"
                                else
                                    "Flag Account"
                            )
                        }
                        if (user.permission != "admin") {
                            OutlinedButton(
                                onClick = {
                                    banReason = ""
                                    showBanDialog = true
                                },
                                enabled = !state.isSubmitting,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (user.effectiveAccountStatus == "banned")
                                        "Unban Account"
                                    else
                                        "Ban Account"
                                )
                            }
                        }

                        if (user.permission != "admin" && user.effectiveAccountStatus == "suspended") {
                            OutlinedButton(
                                onClick = {
                                    liftReason = ""
                                    showLiftDialog = true
                                },
                                enabled = !state.isSubmitting,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Lift Suspension")
                            }
                        }

                        if (user.permission != "admin" && user.effectiveAccountStatus == "active") {
                            OutlinedButton(
                                onClick = {
                                    suspensionReason = ""
                                    suspensionDays = 1
                                    showSuspendDialog = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Suspend Account")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { selectedUser = null }
                    ) {
                        Text("Close")
                    }
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::onSearchQueryChange,
            label = { Text("Search users") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { roleExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Role: ${state.roleFilter}")
                }

                DropdownMenu(
                    expanded = roleExpanded,
                    onDismissRequest = { roleExpanded = false }
                ) {
                    listOf("All", "Admin", "General").forEach { role ->
                        DropdownMenuItem(
                            text = { Text(role) },
                            onClick = {
                                viewModel.onRoleFilterChange(role)
                                roleExpanded = false
                            }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { statusExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Status: $statusFilter")
                }

                DropdownMenu(
                    expanded = statusExpanded,
                    onDismissRequest = { statusExpanded = false }
                ) {
                    listOf("All", "Active", "Banned", "Suspended").forEach { status ->
                        DropdownMenuItem(
                            text = { Text(status) },
                            onClick = {
                                statusFilter = status
                                statusExpanded = false
                            }
                        )
                    }
                }
            }
        }

        if (state.isSubmitting) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.actionError?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        when {
            state.isLoading -> {
                CircularProgressIndicator()
            }

            state.errorMessage != null -> {
                Text(state.errorMessage.orEmpty())

                Button(onClick = viewModel::loadUsers) {
                    Text("Retry")
                }
            }

            filteredUsers.isEmpty() -> {
                Text("No matching users.")
            }

            else -> {
                val count = filteredUsers.size
                Text("$count ${if (count == 1) "user" else "users"}")

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = filteredUsers,
                        key = { it.userId }
                    ) { user ->
                        OutlinedCard(
                            onClick = { selectedUser = user },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = user.username,
                                    style = MaterialTheme.typography.titleSmall
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Status: ${user.effectiveAccountStatus.replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (user.effectiveAccountStatus == "active")
                                            MaterialTheme.colorScheme.onSurface
                                        else
                                            MaterialTheme.colorScheme.error
                                    )

                                    Spacer(modifier = Modifier.weight(1f))

                                    Text(
                                        text = if (user.permission == "admin")
                                            "Administrator"
                                        else
                                            "General User",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                if (user.isFlagged) {
                                    Text(
                                        text = "Flagged for review",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
