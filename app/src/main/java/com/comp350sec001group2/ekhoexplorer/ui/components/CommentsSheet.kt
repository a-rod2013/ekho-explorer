package com.comp350sec001group2.ekhoexplorer.ui.components

import android.util.Log
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Comment
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.CommentFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Vote
import com.comp350sec001group2.ekhoexplorer.ui.components.VoteBar
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels.CommentsUIState
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels.CommentsViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels.commentsViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache

/** Bottom sheet listing a post's comments, with votes and a box to add one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(postId: String, onDismiss: () -> Unit, onUserClick: ((String) -> Unit)? = null) {
    val viewModel: CommentsViewModel = viewModel(
        key = "comments_$postId",
        factory = commentsViewModelFactory(postId),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppStyle.colors.background,
    ) {
        CommentsContent(
            uiState = uiState,
            onVote = viewModel::onVote,
            onSend = viewModel::onSend,
            onLoadMore = viewModel::loadMore,
            onReply = viewModel::onReply,
            onCancelReply = viewModel::onCancelReply,
            onDraftChanged = viewModel::onDraftChanged,
            onUserClick = onUserClick,
            modifier = Modifier.fillMaxHeight(SHEET_HEIGHT_FRACTION),
        )
    }
}

private const val SHEET_HEIGHT_FRACTION = 0.7f

@Composable
fun CommentsContent(
    uiState: CommentsUIState,
    onVote: (commentId: String, vote: Vote) -> Unit,
    onSend: (String) -> Unit,
    onLoadMore: () -> Unit,
    onReply: (Comment) -> Unit,
    onCancelReply: () -> Unit,
    onDraftChanged: (String)  -> Unit,
    modifier: Modifier = Modifier,
    onUserClick: ((String) -> Unit)? = null,
    headerContent: (@Composable () -> Unit)? = null,
) {
    val d = AppStyle.dimens

    val orderedComments = remember(uiState.comments) {
        orderCommentThreads(uiState.comments)
    }

    val commentsById = remember(uiState.comments) {
        uiState.comments.associateBy { it.id }
    }

    Column(modifier = modifier.fillMaxWidth().imePadding()) {
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            headerContent?.let { header ->
                item(key = "original_post") {
                    header()
                }
            }

            item(key = "comments_heading") {
                Text(
                    text = "Comments",
                    style = AppStyle.type.username,
                    color = AppStyle.colors.textPrimary,
                    modifier = Modifier.padding(
                        horizontal = d.lg,
                        vertical = d.sm,
                    ),
                )
                HorizontalDivider(color = AppStyle.colors.divider)
            }
            if (uiState.comments.isEmpty() && !uiState.isLoading) {
                item {
                    Text(
                        text = "No comments yet. Be the first.",
                        style = AppStyle.type.caption,
                        color = AppStyle.colors.textSecondary,
                        modifier = Modifier.padding(d.lg),
                    )
                }
            }
            items(items = orderedComments, key = { it.id }) { comment ->
                val parent = commentsById[comment.parentCommentId]

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (comment.parentCommentId != null) {
                                Modifier.padding(start = d.lg)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    if (comment.parentCommentId != null) {
                        Text(
                            text = if (parent != null) {
                                "Reply to ${parent.username}"
                            } else {
                                "Reply to an earlier comment"
                            },
                            style = AppStyle.type.caption,
                            color = AppStyle.colors.textSecondary,
                            modifier = Modifier.padding(
                                start = d.lg,
                                top = d.sm,
                            ),
                        )
                    }
                    CommentRow(
                        comment = comment,
                        onVote = { vote -> onVote(comment.id, vote) },
                        onReply = { onReply(comment) },
                        replyEnabled = !uiState.isSending,
                        onUserClick = onUserClick,
                    )
                }
            }
            if (uiState.hasMore && !uiState.isLoading) {
                item {
                    TextButton(onClick = onLoadMore, modifier = Modifier.padding(horizontal = d.sm)) {
                        Text("Load more comments")
                    }
                }
            }
            if (uiState.error != null) {
                item {
                    Text(
                        text = "Something went wrong. Please try again.",
                        style = AppStyle.type.caption,
                        color = AppStyle.colors.textSecondary,
                        modifier = Modifier.padding(d.lg),
                    )
                }
            }
        }

        HorizontalDivider(color = AppStyle.colors.divider)

        uiState.replyingTo?.let { parent ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = d.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Replying to ${parent.username}",
                    style = AppStyle.type.caption,
                    color = AppStyle.colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )

                TextButton(
                    onClick = onCancelReply,
                    enabled = !uiState.isSending,
                ) {
                    Text("Cancel")
                }
            }
        }
        CommentInput(
            text = uiState.draftText,
            onTextChanged = onDraftChanged,
            onSend = onSend,
            isSending = uiState.isSending,
            isReply = uiState.replyingTo != null,
        )
    }
}

private fun orderCommentThreads(comments: List<Comment>): List<Comment> {
    val knownIds = comments.mapTo(HashSet()) { it.id }
    val children = comments.groupBy { it.parentCommentId }
    val visited = HashSet<String>()
    val ordered = mutableListOf<Comment>()

    fun appendThread(root: Comment) {
        val pending = java.util.ArrayDeque<Comment>()
        pending.addLast(root)

        while (pending.isNotEmpty()) {
            val comment = pending.removeLast()
            if (!visited.add(comment.id)) continue

            ordered.add(comment)

            children[comment.id].orEmpty().asReversed().forEach {
                pending.addLast(it)
            }
        }
    }

    comments.filter {
        it.parentCommentId == null || it.parentCommentId !in knownIds
    }.forEach {
        appendThread(it)
    }

    comments.forEach {
        if (it.id !in visited) appendThread(it)
    }

    return ordered
}
@Composable
private fun CommentRow(comment: Comment,
                       onVote: (Vote) -> Unit,
                       onReply: () -> Unit,
                       replyEnabled: Boolean,
                       onUserClick: ((String) -> Unit)?,
                       modifier: Modifier = Modifier
) {

    val context = LocalContext.current
    val app = context.applicationContext as EkhoApp

    val avatarBitmap by produceState<Bitmap?>(
        initialValue = null,
        comment.userId
    ) {
        value = try {
            val avatar = app.container.getUserAvatar(comment.userId)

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
            Log.e(
                "CommentAvatar",
                "Failed to load avatar for comment author",
                e
            )
            null
        }
    }

    val d = AppStyle.dimens
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = d.lg, vertical = d.sm),
        horizontalArrangement = Arrangement.spacedBy(d.md),
    ) {

        Box(
            modifier = Modifier
                .size(d.avatar)
                .clip(CircleShape)
                .background(AppStyle.colors.surface)
                .clickable(
                    enabled = onUserClick != null && comment.userId.isNotBlank(),
                    onClickLabel = "Open ${comment.username}'s profile",
                    onClick = {
                        onUserClick?.invoke(comment.userId)
                    },
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                avatarBitmap != null -> {
                    Image(
                        bitmap = avatarBitmap!!.asImageBitmap(),
                        contentDescription = "Profile picture of ${comment.username}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                !comment.avatarUrl.isNullOrBlank() -> {
                    AsyncImage(
                        model = comment.avatarUrl,
                        contentDescription = "Profile picture of ${comment.username}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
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

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = comment.username,
                style = AppStyle.type.username,
                color = AppStyle.colors.textPrimary,
                modifier = Modifier.clickable(
                    enabled = onUserClick != null && comment.userId.isNotBlank(),
                    onClickLabel = "Open ${comment.username}'s profile",
                    onClick = {
                        onUserClick?.invoke(comment.userId)
                    },
                ),
            )
            Text(text = comment.text, style = AppStyle.type.caption, color = AppStyle.colors.textPrimary)
            VoteBar(
                upCount = comment.upCount,
                downCount = comment.downCount,
                myVote = comment.myVote,
                onVote = onVote,
            )
            TextButton(
                onClick = onReply,
                enabled = replyEnabled,
            ) {
                Text(
                    text = "Reply",
                    style = AppStyle.type.caption,
                    color = AppStyle.colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun CommentInput(
    text: String,
    onTextChanged: (String) -> Unit,
    onSend: (String) -> Unit,
    isSending: Boolean,
    isReply: Boolean,
    modifier: Modifier = Modifier
) {
    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()
    val d = AppStyle.dimens

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = d.lg, vertical = d.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d.sm),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChanged,
            enabled = activeUser.canInteract && !isSending,
            placeholder = {
                Text(
                    text = when {
                        activeUser.isSuspended -> "Commenting is temporarily restricted"
                        isReply -> "Write a reply"
                        else -> "Add a comment"
                    },
                    style = AppStyle.type.searchHint
                )
            },
            textStyle = AppStyle.type.searchText,
            maxLines = 4,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            enabled = activeUser.canInteract && text.isNotBlank() && !isSending,
            onClick = {
                onSend(text)
            },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = when {
                    isSending -> "Sending"
                    isReply -> "Post Reply"
                    else -> "Post comment"
                },
                tint = if (activeUser.canInteract && text.isNotBlank() && !isSending) {
                    AppStyle.colors.accent
                } else {
                    AppStyle.colors.textSecondary
                },
            )
        }
    }
}
