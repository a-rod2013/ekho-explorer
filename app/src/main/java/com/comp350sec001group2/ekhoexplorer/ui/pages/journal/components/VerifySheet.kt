package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollPhotoPick
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRules
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.VerifyViewModel
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifySheet(
    viewModel: VerifyViewModel,
    photoLoader: JournalPhotoLoader,
    onStarted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val d = AppStyle.dimens
    val c = AppStyle.colors

    LaunchedEffect(state.startedPollId) { if (state.startedPollId != null) onStarted() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = d.lg).padding(bottom = d.xl).testTag("verify-sheet"),
            verticalArrangement = Arrangement.spacedBy(d.md),
        ) {
            val name = state.card?.let { it.commonName.ifBlank { it.scientificName } } ?: "this species"
            Text("Verify $name", style = AppStyle.type.username, color = c.textPrimary)
            Text(
                "People vote for 24 hours. It needs ${PollRules.MIN_VOTES} votes, and two thirds must say yes.",
                style = AppStyle.type.caption,
                color = c.textSecondary,
            )
            Text(
                "Chosen pictures are public while the poll runs, even from private observations.",
                style = AppStyle.type.caption,
                color = c.accent,
                modifier = Modifier.testTag("verify-warning"),
            )
            Text(
                "Choose up to ${PollRules.MAX_PHOTOS} pictures (${state.selected.size} chosen)",
                style = AppStyle.type.captionAction,
                color = c.textPrimary,
                modifier = Modifier.testTag("verify-count"),
            )
            if (state.options.isEmpty()) {
                Text("This card has no pictures to choose from.", style = AppStyle.type.caption, color = c.textSecondary)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(d.sm)) {
                    items(state.options, key = { "${it.observationId}-${it.index}" }) { pick ->
                        PickThumbnail(pick, selected = pick in state.selected, loader = photoLoader, onClick = { viewModel.onToggle(pick) })
                    }
                }
            }
            state.message?.let { Text(it, style = AppStyle.type.caption, color = c.accent, modifier = Modifier.testTag("verify-message")) }
            Button(
                onClick = viewModel::onStart,
                enabled = state.canStart,
                modifier = Modifier.fillMaxWidth().testTag("verify-start"),
            ) {
                if (state.busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = c.onAccent)
                else Text("Start 24 hour poll")
            }
        }
    }
}

@Composable
private fun PickThumbnail(pick: PollPhotoPick, selected: Boolean, loader: JournalPhotoLoader, onClick: () -> Unit) {
    val c = AppStyle.colors
    val bytes by produceState<ByteArray?>(null, loader, pick) {
        value = try {
            loader.observationPhoto(pick.observationId, pick.index)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
    Box(
        modifier = Modifier
            .size(96.dp)
            .border(BorderStroke(if (selected) 3.dp else 1.dp, if (selected) c.accent else c.divider))
            .clickable(onClick = onClick)
            .testTag("verify-option-${pick.observationId}-${pick.index}"),
        contentAlignment = Alignment.Center,
    ) {
        val data = bytes
        if (data == null) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        else BytesImage(data, "verify:${pick.observationId}:${pick.index}", Modifier.size(96.dp), contentDescription = if (selected) "Chosen picture" else "Picture")
    }
}
