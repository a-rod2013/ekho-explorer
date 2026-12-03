package com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.views

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.*
import com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.viewmodels.*
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun AdminReportsScreen(
    vm: AdminModerationViewModel =
        viewModel(factory = adminModerationViewModelFactory)
) {
    val appeals by vm.pendingAppeals.collectAsStateWithLifecycle()
    val reports by vm.pendingReports.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Account Appeals")
                        PendingCountBadge(appeals)
                    }
                }
            )

            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Content Reports")
                        PendingCountBadge(reports)
                    }
                }
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> AdminAccountAppealsScreen()
                1 -> AdminContentReportsScreen()
            }
        }
    }
}

@Composable
fun AdminAccountAppealsScreen(
    vm: AdminModerationViewModel =
        viewModel(factory = adminModerationViewModelFactory)
) {
    var appeals by remember {
        mutableStateOf<List<BanAppealRequest>>(emptyList())
    }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableStateOf(0) }
    var selected by remember {
        mutableStateOf<BanAppealRequest?>(null)
    }
    var approved by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }

    var usernames by remember {
        mutableStateOf<Map<String, String>>(emptyMap())
    }

    var selectedFilter by remember { mutableStateOf("All") }
    var filterExpanded by remember { mutableStateOf(false) }

    val filters = listOf("All", "Pending", "Approved", "Rejected")

    val filteredAppeals = appeals.filter {
        selectedFilter == "All" ||
            it.status.name.equals(selectedFilter, ignoreCase = true)
    }

    val formatter = remember {
        java.time.format.DateTimeFormatter
            .ofPattern("MMM d, yyyy \u00B7 h:mm a")
            .withZone(java.time.ZoneId.systemDefault())
    }

    val scope = rememberCoroutineScope()

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            appeals = vm.getAppeals()

            try {
                usernames = vm.getUsernames()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w(
                    "AdminAppeals",
                    "Unable to load usernames",
                    e
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "Unable to load appeals."
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { filterExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Filter: $selectedFilter")
                }

                DropdownMenu(
                    expanded = filterExpanded,
                    onDismissRequest = { filterExpanded = false }
                ) {
                    filters.forEach { filter ->
                        DropdownMenuItem(
                            text = { Text(filter) },
                            onClick = {
                                selectedFilter = filter
                                filterExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { refresh++ },
                enabled = !busy && !loading
            ) {
                Text("Refresh")
            }
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        if (loading || busy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!loading && filteredAppeals.isEmpty()) {
            Text("No matching appeals.")
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredAppeals) { appeal ->
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text(
                                appeal.status.name.lowercase()
                                    .replaceFirstChar { it.uppercase() },
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall
                            )

                            Text(
                                appeal.createdAt?.let {
                                    formatter.format(it)
                                } ?: "Unknown",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        Text(
                            "User: ${usernames[appeal.userId] ?: appeal.userId}",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            "Explanation: ${appeal.reason}",
                            style = MaterialTheme.typography.bodySmall
                        )

                        appeal.adminNote?.let {
                            Text(
                                "Resolution: $it",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        if (appeal.status == SupportRequestStatus.PENDING) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    enabled = !busy && !loading,
                                    onClick = {
                                        approved = true
                                        reason = ""
                                        selected = appeal
                                    }
                                ) {
                                    Text("Approve")
                                }

                                OutlinedButton(
                                    enabled = !busy && !loading,
                                    onClick = {
                                        approved = false
                                        reason = ""
                                        selected = appeal
                                    }
                                ) {
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selected?.let { appeal ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = {
                Text(if (approved) "Approve Appeal" else "Reject Appeal")
            },
            text = {
                Column {
                    Text(
                        if (approved)
                            "This will restore account access."
                        else
                            "This account will remain banned."
                    )

                    OutlinedTextField(
                        value = reason,
                        onValueChange = {
                            if (it.length <= 300) reason = it
                        },
                        label = { Text("Resolution reason") },
                        supportingText = {
                            Text("${reason.length}/300")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )

                    Text(if (approved) "Internal admin note." else "This reason is visible to the user.")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = reason.isNotBlank() && !busy,
                    onClick = {
                        val decision = approved
                        val note = reason.trim()

                        busy = true
                        selected = null
                        error = null

                        scope.launch {
                            try {
                                vm.resolveAppeal(appeal, decision, note)
                                refresh++
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                android.util.Log.e("AdminAppeals", "Appeal resolution failed", e)
                                error = "Unable to resolve appeal. Refresh and try again."
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { selected = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AdminModerationHistoryScreen(
    vm: AdminModerationViewModel =
        viewModel(factory = adminModerationViewModelFactory)
) {
    var history by remember {
        mutableStateOf<List<ModerationAction>>(emptyList())
    }
    var usernames by remember {
        mutableStateOf<Map<String, String>>(emptyMap())
    }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableStateOf(0) }
    var selectedFilter by remember { mutableStateOf("All") }
    var filterExpanded by remember { mutableStateOf(false) }

    val filters = linkedMapOf(
        "All" to "All",
        "flag" to "Flag",
        "unflag" to "Unflag",
        "suspend" to "Suspend",
        "liftSuspension" to "Lift Suspension",
        "ban" to "Ban",
        "unban" to "Unban"
    )

    val filteredHistory = history.filter {
        selectedFilter == "All" || it.action == selectedFilter
    }

    val formatter = remember {
        java.time.format.DateTimeFormatter
            .ofPattern("MMM d, yyyy · h:mm a")
            .withZone(java.time.ZoneId.systemDefault())
    }

    LaunchedEffect(refresh) {
        loading = true
        error = null

        try {
            history = vm.getHistory()

            try {
                usernames = vm.getUsernames()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w(
                    "AdminHistory",
                    "Unable to load usernames",
                    e
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "Unable to load moderation history."
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { filterExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Filter: ${filters[selectedFilter]}")
                }

                DropdownMenu(
                    expanded = filterExpanded,
                    onDismissRequest = { filterExpanded = false }
                ) {
                    filters.forEach { (value, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                selectedFilter = value
                                filterExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { refresh++ },
                enabled = !loading
            ) {
                Text("Refresh")
            }
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!loading && filteredHistory.isEmpty()) {
            Text("No matching moderation records.")
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredHistory) { action ->
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text(
                                filters[action.action] ?: action.action,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall
                            )

                            Text(
                                action.createdAt?.let {
                                    formatter.format(it)
                                } ?: "Unknown",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        Text(
                            "User: ${usernames[action.targetUserId] ?: action.targetUserId}",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            "Admin: ${usernames[action.adminId] ?: action.adminId}",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            "Reason: ${action.reason}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}