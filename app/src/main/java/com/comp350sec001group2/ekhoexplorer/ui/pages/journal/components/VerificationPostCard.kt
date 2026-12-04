package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollChoice
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRepository
import com.comp350sec001group2.ekhoexplorer.ui.components.PageDots
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberPollRepository
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.PollCardViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.pollCardViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import kotlinx.coroutines.CancellationException

@Composable
fun VerificationPostCard(
    post: Post,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PollCardViewModel = viewModel(key = "poll-${post.pollId}", factory = pollCardViewModelFactory(post.pollId)),
    polls: PollRepository = rememberPollRepository(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()
    val d = AppStyle.dimens
    val c = AppStyle.colors

    Column(modifier = modifier.fillMaxWidth().background(c.background).testTag("poll-card-${post.pollId}")) {
        header()
        if (post.caption.isNotBlank()) {
            Text(
                post.caption,
                style = AppStyle.type.caption,
                color = c.textPrimary,
                modifier = Modifier.padding(horizontal = d.lg, vertical = d.sm),
            )
        }
        val poll = state.poll
        when {
            poll == null -> Text(
                "This poll is no longer available.",
                style = AppStyle.type.caption,
                color = c.textSecondary,
                modifier = Modifier.padding(horizontal = d.lg, vertical = d.sm).testTag("poll-missing"),
            )
            state.isOpen && poll.photoCount > 0 -> PollPhotos(poll, polls)
        }
        if (poll != null) {
            Column(
                modifier = Modifier.padding(horizontal = d.lg, vertical = d.sm),
                verticalArrangement = Arrangement.spacedBy(d.sm),
            ) {
                if (state.isOpen) {
                    Text(state.timeLeft, style = AppStyle.type.captionAction, color = c.textSecondary, modifier = Modifier.testTag("poll-time"))
                    when {
                        state.ended -> Text(
                            "Voting has ended. The result will appear soon.",
                            style = AppStyle.type.caption, color = c.textSecondary, modifier = Modifier.testTag("poll-ended"),
                        )
                        state.isOwner -> Text(
                            "You started this poll, so you cannot vote on it.",
                            style = AppStyle.type.caption, color = c.textSecondary, modifier = Modifier.testTag("poll-owner"),
                        )
                        state.myVote != null -> Text(
                            "You voted ${if (state.myVote == PollChoice.YES) "yes" else "no"}.",
                            style = AppStyle.type.caption, color = c.textSecondary, modifier = Modifier.testTag("poll-voted"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(d.sm)) {
                        Button(
                            onClick = { viewModel.onVote(PollChoice.YES) },
                            enabled = state.canVote && activeUser.canInteract,
                            modifier = Modifier.testTag("poll-yes"),
                        ) { Text("Yes, it matches") }
                        OutlinedButton(
                            onClick = { viewModel.onVote(PollChoice.NO) },
                            enabled = state.canVote && activeUser.canInteract,
                            modifier = Modifier.testTag("poll-no"),
                        ) { Text("No") }
                    }
                } else {
                    state.resultLabel?.let { label ->
                        AssistChip(onClick = {}, label = { Text(label) }, modifier = Modifier.testTag("poll-result"))
                    }
                }
                if (state.showCounts) {
                    Text(
                        "${poll.totalVotes} votes: ${poll.yesCount} yes, ${poll.noCount} no",
                        style = AppStyle.type.caption, color = c.textSecondary, modifier = Modifier.testTag("poll-counts"),
                    )
                }
                state.message?.let {
                    Text(it, style = AppStyle.type.caption, color = c.accent, modifier = Modifier.testTag("poll-message"))
                }
            }
        }
        HorizontalDivider(color = c.divider)
    }
}

@Composable
private fun PollPhotos(poll: Poll, polls: PollRepository) {
    val pager = rememberPagerState(pageCount = { poll.photoCount })
    Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).background(AppStyle.colors.surface)) {
        HorizontalPager(state = pager, beyondViewportPageCount = 0, modifier = Modifier.fillMaxSize()) { page ->
            val bytes by produceState<ByteArray?>(null, polls, poll.id, page) {
                value = try {
                    polls.pollPhoto(poll.id, page)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
            }
            val data = bytes
            Box(Modifier.fillMaxSize().testTag("poll-photo-$page"), contentAlignment = Alignment.Center) {
                if (data == null) CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                else BytesImage(data, "poll:${poll.id}:$page", Modifier.fillMaxSize(), contentDescription = "Picture ${page + 1} of ${poll.photoCount}")
            }
        }
        if (poll.photoCount > 1) {
            PageDots(
                count = poll.photoCount,
                current = pager.currentPage,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = AppStyle.dimens.sm),
            )
        }
    }
}
