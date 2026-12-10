package com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.views

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.ui.components.LocalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.ui.components.PhotoCarousel
import com.comp350sec001group2.ekhoexplorer.ui.components.ImageCarousel
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ContentReport
import com.comp350sec001group2.ekhoexplorer.ui.pages.adminPage.viewmodels.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AdminContentReportsScreen(
    vm: AdminModerationViewModel =
        viewModel(factory = adminModerationViewModelFactory)
) {
    val scope = rememberCoroutineScope()

    var reports by remember {
        mutableStateOf<List<ContentReport>>(emptyList())
    }
    var usernames by remember {
        mutableStateOf<Map<String, String>>(emptyMap())
    }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var selectedFilter by remember { mutableStateOf("All") }
    var filterExpanded by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<ContentReport?>(null) }
    var resolution by remember { mutableStateOf("") }
    var previewReport by remember {
        mutableStateOf<ContentReport?>(null)
    }

    val formatter = remember {
        DateTimeFormatter.ofPattern("MMM d, yyyy \u00B7 h:mm a")
            .withZone(ZoneId.systemDefault())
    }

    LaunchedEffect(refresh) {
        loading = true
        error = null

        try {
            reports = vm.getContentReports()

            try {
                usernames = vm.getUsernames()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                usernames = emptyMap()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "Unable to load content reports."
        } finally {
            loading = false
        }
    }

    val filteredReports = reports.filter {
        selectedFilter == "All" ||
            it.status.replace("_", " ").equals(selectedFilter, ignoreCase = true)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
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
                    listOf("All", "Pending", "Dismissed", "Photo Removed", "Post Removed").forEach { filter ->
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
                enabled = !loading && !busy
            ) {
                Text("Refresh")
            }
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        } else if (filteredReports.isEmpty()) {
            Text("No content reports.")
        } else {
            Text(
                "${filteredReports.size} reports",
                style = MaterialTheme.typography.bodySmall
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredReports, key = { it.id }) { report ->
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    report.status.replace("_", " ").replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelMedium
                                )

                                Text(
                                    report.createdAt?.let {
                                        formatter.format(it)
                                    }.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Text(
                                report.reason,
                                style = MaterialTheme.typography.titleSmall
                            )

                            Text(
                                "Reported user: " +
                                    (usernames[report.authorId] ?: report.authorId),
                                style = MaterialTheme.typography.bodySmall
                            )

                            Text(
                                "Reported by: " +
                                    (usernames[report.reporterId] ?: report.reporterId),
                                style = MaterialTheme.typography.bodySmall
                            )

                            if (report.details.isNotBlank()) {
                                Text(
                                    "Details: ${report.details}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Text(
                                "Post ID: ${report.postId}",
                                style = MaterialTheme.typography.bodySmall
                            )

                            report.resolution?.let {
                                Text(
                                    "Resolution: $it",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            report.resolvedBy?.let {
                                Text(
                                    "Resolved by: " + (usernames[it] ?: it),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { previewReport = report },
                                    enabled = !busy
                                ) {
                                    Text("View Post")
                                }

                                if (report.status == "pending") {
                                    TextButton(
                                        enabled = !busy,
                                        onClick = {
                                            resolution = ""
                                            selected = report
                                        }
                                    ) {
                                        Text("Dismiss Report")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewReport?.let { report ->
        ReportedPostPreview(
            report = report,
            vm = vm,
            onDismiss = { previewReport = null },
            onResolved = {
                previewReport = null
                refresh++
            }
        )
    }

    selected?.let { report ->
        AlertDialog(
            onDismissRequest = {
                if (!busy) selected = null
            },
            title = { Text("Dismiss Report") },
            text = {
                OutlinedTextField(
                    value = resolution,
                    onValueChange = {
                        if (it.length <= 300) resolution = it
                    },
                    label = { Text("Resolution reason") },
                    supportingText = {
                        Text("${resolution.length}/300")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    minLines = 2
                )
            },
            confirmButton = {
                TextButton(
                    enabled = resolution.isNotBlank() && !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            try {
                                vm.dismissReport(report, resolution)
                                selected = null
                                refresh++
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                selected = null
                                error = "Unable to dismiss report."
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(if (busy) "Saving..." else "Confirm")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !busy,
                    onClick = { selected = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ReportedPostPreview(
    report: ContentReport,
    vm: AdminModerationViewModel,
    onDismiss: () -> Unit,
    onResolved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedIndex by remember { mutableIntStateOf(0) }
    var selectedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var removalIndex by remember { mutableIntStateOf(0) }
    var removalBytes by remember { mutableStateOf<ByteArray?>(null) }
    var showRemoval by remember { mutableStateOf(false) }
    var removeEntirePost by remember { mutableStateOf(false) }
    var resolution by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var removalError by remember { mutableStateOf<String?>(null) }

    var post by remember(report.postId) {
        mutableStateOf<Post?>(null)
    }
    var loading by remember(report.postId) {
        mutableStateOf(true)
    }
    var failed by remember(report.postId) {
        mutableStateOf(false)
    }

    LaunchedEffect(report.postId) {
        try {
            post = vm.getReportedPost(report.postId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy && !showRemoval) onDismiss() },
        title = { Text("Reported Post") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    loading -> CircularProgressIndicator()
                    failed -> Text("Unable to load the post.")
                    post == null -> Text("This post is no longer available.")
                    else -> post?.let { item ->
                        Text(
                            item.username,
                            style = MaterialTheme.typography.titleSmall
                        )

                        when {
                            item.photoCount > 0 -> {
                                CompositionLocalProvider(
                                    LocalPhotoLoader provides vm.photos
                                ) {
                                    PhotoCarousel(
                                        postId = item.id,
                                        count = item.photoCount,
                                        onPhotoSelected = { index, bytes ->
                                            selectedIndex = index
                                            selectedBytes = bytes
                                        }
                                    )
                                }
                            }

                            item.imageUrls.isNotEmpty() ->
                                ImageCarousel(imageUrls = item.imageUrls)
                        }

                        if (
                            report.status == "pending" &&
                            !item.isVerification &&
                            item.photoCount > 0
                        ) {
                            Text(
                                "Photo ${selectedIndex + 1} of ${item.photoCount}",
                                style = MaterialTheme.typography.bodySmall
                            )

                            OutlinedButton(
                                enabled = selectedBytes != null && !busy,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    removeEntirePost = false
                                    removalIndex = selectedIndex
                                    removalBytes = selectedBytes
                                    resolution = ""
                                    removalError = null
                                    showRemoval = true
                                }
                            ) {
                                Text(
                                    "Remove Photo",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        if (item.caption.isNotBlank()) {
                            Text(item.caption)
                        }

                        if (report.status == "pending" && !item.isVerification) {
                            OutlinedButton(
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    removeEntirePost = true
                                    resolution = ""
                                    removalError = null
                                    showRemoval = true
                                }
                            ) {
                                Text(
                                    "Remove Post",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        if (item.isVerification) {
                            Text("Species verification post")
                        }

                        HorizontalDivider()

                        Text("Report reason: ${report.reason}")

                        if (report.details.isNotBlank()) {
                            Text("Details: ${report.details}")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && !showRemoval, onClick = onDismiss) {
                Text("Close")
            }
        }
    )

    if (showRemoval) {
        AlertDialog(
            onDismissRequest = {
                if (!busy) showRemoval = false
            },
            title = { Text(if (removeEntirePost) "Remove Post" else "Remove Photo") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (removeEntirePost) {
                            "Permanently remove this post, including its photos, " +
                                "comments and votes? This cannot be undone."
                        } else {
                            "Permanently remove photo ${removalIndex + 1}? " +
                                "The remaining post content will be preserved."
                        }
                    )

                    OutlinedTextField(
                        value = resolution,
                        onValueChange = {
                            if (it.length <= 300) resolution = it
                        },
                        label = { Text("Removal reason") },
                        supportingText = {
                            Text("${resolution.length}/300")
                        },
                        enabled = !busy,
                        minLines = 2
                    )

                    removalError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy &&
                        resolution.isNotBlank() &&
                        (removeEntirePost || removalBytes != null),
                    onClick = {
                        val item = post
                        val bytes = removalBytes

                        if (item != null && (removeEntirePost || bytes != null)) {
                            busy = true
                            removalError = null

                            scope.launch {
                                try {
                                    if (removeEntirePost) {
                                        vm.removeReportedPost(report, resolution)
                                    } else {
                                        vm.removeReportedPhoto(
                                            report,
                                            removalIndex,
                                            item.photoCount,
                                            requireNotNull(bytes),
                                            resolution
                                        )
                                    }

                                    showRemoval = false
                                    onResolved()
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    removalError =
                                        "Unable to complete removal. Reopen the post and try again."
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        if (busy) "Removing..." else "Remove",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !busy,
                    onClick = { showRemoval = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}