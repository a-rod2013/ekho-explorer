package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.ui.components.EmptyState
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.CardFace
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberCardPhotos
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberJournalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.VisitorCardViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.VisitorJournalViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.visitorCardViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.visitorJournalViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle

@Composable
fun VisitorJournalScreen(
    ownerId: String,
    onOpenCard: (cardId: String) -> Unit,
    viewModel: VisitorJournalViewModel = viewModel(key = "visitor-$ownerId", factory = visitorJournalViewModelFactory(ownerId)),
    photoLoader: JournalPhotoLoader = rememberJournalPhotoLoader(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val d = AppStyle.dimens

    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.testTag("visitor-loading"))
        }
        state.isPrivate -> EmptyState(
            title = "This journal is private",
            message = "This journal is currently unavailable to visitors.",
            modifier = Modifier.fillMaxSize().testTag("visitor-private"),
        )
        state.error != null -> Column(
            Modifier.fillMaxSize().testTag("visitor-error"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            EmptyState(title = "Could not load the cards", message = state.error.orEmpty())
            OutlinedButton(onClick = viewModel::onRefresh, modifier = Modifier.testTag("visitor-retry")) { Text("Try again") }
        }
        state.cards.isEmpty() -> EmptyState(
            title = "No species cards yet",
            message = "Nothing to show here yet.",
            modifier = Modifier.fillMaxSize().testTag("visitor-empty"),
        )
        else -> LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(d.lg),
            horizontalArrangement = Arrangement.spacedBy(d.md),
            verticalArrangement = Arrangement.spacedBy(d.md),
            modifier = Modifier.fillMaxSize().testTag("visitor-grid"),
        ) {
            items(state.cards, key = { it.id }) { card ->
                val photos by rememberCardPhotos(photoLoader, ownerId, card)
                CardFace(card = card, photos = photos, ownerId = ownerId, onOpen = { onOpenCard(card.id) })
            }
        }
    }
}

@Composable
fun VisitorCardScreen(
    ownerId: String,
    cardId: String,
    viewModel: VisitorCardViewModel = viewModel(key = "visitor-$ownerId-$cardId", factory = visitorCardViewModelFactory(ownerId, cardId)),
    photoLoader: JournalPhotoLoader = rememberJournalPhotoLoader(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val d = AppStyle.dimens
    val c = AppStyle.colors
    val card = state.card

    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.isPrivate -> EmptyState(
            title = "This journal is private",
            message = "This journal is currently unavailable to visitors.",
            modifier = Modifier.fillMaxSize().testTag("visitor-private"),
        )
        state.error != null -> Column(
            Modifier.fillMaxSize().testTag("visitor-error"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            EmptyState(title = "Could not load the card", message = state.error.orEmpty())
            OutlinedButton(onClick = viewModel::onRefresh, modifier = Modifier.testTag("visitor-retry")) { Text("Try again") }
        }
        card == null -> EmptyState(
            title = "This card is not available",
            message = "It may have been removed.",
            modifier = Modifier.fillMaxSize().testTag("visitor-gone"),
        )
        else -> {
            val photos by rememberCardPhotos(photoLoader, ownerId, card)
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("visitor-card-detail"),
                contentPadding = PaddingValues(d.lg),
                verticalArrangement = Arrangement.spacedBy(d.md),
            ) {
                item { CardFace(card = card, photos = photos, ownerId = ownerId, onOpen = null) }
                if (card.verified) {
                    item { Text("Verified by the community", style = AppStyle.type.captionAction, color = c.accent, modifier = Modifier.testTag("visitor-verified")) }
                }
                if (card.description.isNotBlank()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(d.xs)) {
                            Text(card.description, style = AppStyle.type.caption, color = c.textPrimary, modifier = Modifier.fillMaxWidth().testTag("visitor-description"))
                            if (card.descriptionSource.isNotBlank()) {
                                Text("Source: ${card.descriptionSource}", style = AppStyle.type.count, color = c.textSecondary, modifier = Modifier.testTag("visitor-source"))
                            }
                        }
                    }
                }
            }
        }
    }
}
