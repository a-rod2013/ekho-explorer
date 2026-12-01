package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.CardFilter
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCategory
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.ui.components.EmptyState
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.CardFace
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.categoryLabel
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberCardPhotos
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberJournalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.JournalOverviewViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.journalOverviewViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle

@Composable
fun JournalScreen(
    onOpenCard: (String) -> Unit,
    onNewObservation: () -> Unit,
    onOpenSpecies: (() -> Unit)? = null,
    viewModel: JournalOverviewViewModel = viewModel(factory = journalOverviewViewModelFactory),
    photoLoader: JournalPhotoLoader = rememberJournalPhotoLoader(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val d = AppStyle.dimens
    val c = AppStyle.colors

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            JournalHeader(
                query = state.query,
                onQueryChange = viewModel::onQueryChange,
                filter = state.filter,
                onFilterChange = viewModel::onFilterChange,
                shown = state.cards.size,
                total = state.totalCards,
                onOpenSpecies = onOpenSpecies,
            )

            if (state.isOffline) {
                Text(
                    "Showing saved data",
                    style = AppStyle.type.caption,
                    color = c.textSecondary,
                    modifier = Modifier.padding(horizontal = d.lg).testTag("journal-offline"),
                )
            }
            state.error?.let {
                Text(it, style = AppStyle.type.caption, color = c.textSecondary, modifier = Modifier.padding(horizontal = d.lg).testTag("journal-error"))
                state.errorDetail?.let { detail -> Text(detail, style = AppStyle.type.count, color = c.textSecondary, modifier = Modifier.padding(horizontal = d.lg).testTag("journal-error-detail")) }
            }
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.testTag("journal-loading"))
                }
                !state.hasAnyCards -> EmptyState(
                    title = "No cards yet",
                    message = "Tap the camera to record your first observation.",
                    modifier = Modifier.fillMaxSize().testTag("journal-empty"),
                )
                state.cards.isEmpty() -> EmptyState(
                    title = "Nothing matches",
                    message = "Try a different search or clear the filters.",
                    modifier = Modifier.fillMaxSize().testTag("journal-no-match"),
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = d.lg, end = d.lg, top = d.sm, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(d.md),
                    verticalArrangement = Arrangement.spacedBy(d.md),
                    modifier = Modifier.fillMaxSize().testTag("journal-grid"),
                ) {
                    if (state.suggestions.isNotEmpty() && state.query.isNotBlank()) {
                        item(span = { GridItemSpan(2) }) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(d.sm)) {
                                items(state.suggestions) { s ->
                                    FilterChip(selected = false, onClick = { viewModel.onQueryChange(s) }, label = { Text(s) })
                                }
                            }
                        }
                    }
                    items(state.cards, key = { it.id }) { card ->
                        val photos by rememberCardPhotos(photoLoader, state.ownerId, card)
                        CardFace(
                            card = card,
                            photos = photos,
                            ownerId = state.ownerId,
                            onOpen = { onOpenCard(card.id) },
                            waitingToSync = state.hasPendingWrites,
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onNewObservation,
            containerColor = c.accent,
            contentColor = c.onAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(d.lg).testTag("journal-fab"),
        ) {
            Icon(Icons.Filled.PhotoCamera, contentDescription = "New observation")
        }
    }
}

@Composable
private fun JournalHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    filter: CardFilter,
    onFilterChange: (change: (CardFilter) -> CardFilter) -> Unit,
    shown: Int,
    total: Int,
    onOpenSpecies: (() -> Unit)?,
) {
    val d = AppStyle.dimens
    val c = AppStyle.colors
    val filtering = query.isNotBlank() || filter != CardFilter()
    Column(modifier = Modifier.fillMaxWidth().padding(top = d.sm), verticalArrangement = Arrangement.spacedBy(d.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = d.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d.sm),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search your cards") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.testTag("journal-search-clear")) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.weight(1f).testTag("journal-search"),
            )
            if (onOpenSpecies != null) {
                FilledTonalButton(
                    onClick = onOpenSpecies,
                    contentPadding = PaddingValues(horizontal = d.md, vertical = d.sm),
                    modifier = Modifier.testTag("journal-species"),
                ) {
                    Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(d.xs))
                    Text("Species")
                }
            }
        }
        FilterRow(filter, onFilterChange)
        if (total > 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = d.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = countText(shown, total),
                    style = AppStyle.type.count,
                    color = c.textSecondary,
                    modifier = Modifier.weight(1f).testTag("journal-count"),
                )
                if (filtering) {
                    TextButton(
                        onClick = { onQueryChange(""); onFilterChange { CardFilter() } },
                        modifier = Modifier.testTag("journal-clear-filters"),
                    ) { Text("Clear") }
                }
            }
        }
    }
}

internal fun countText(shown: Int, total: Int): String {
    val noun = if (total == 1) "card" else "cards"
    return if (shown == total) "$total $noun" else "$shown of $total $noun"
}

@Composable
private fun FilterRow(filter: CardFilter, onChange: (change: (CardFilter) -> CardFilter) -> Unit) {
    val d = AppStyle.dimens
    LazyRow(
        contentPadding = PaddingValues(horizontal = d.lg),
        horizontalArrangement = Arrangement.spacedBy(d.sm),
    ) {
        items(JournalCategory.entries.toList()) { category ->
            FilterChip(
                selected = category in filter.categories,
                onClick = {
                    onChange { f ->
                        f.copy(categories = if (category in f.categories) f.categories - category else f.categories + category)
                    }
                },
                label = { Text(categoryLabel(category) + if (category == JournalCategory.FUNGI) "" else "s") },
                modifier = Modifier.testTag("filter-${category.name.lowercase()}"),
            )
        }
        item {
            FilterChip(selected = filter.verifiedOnly, onClick = { onChange { it.copy(verifiedOnly = !it.verifiedOnly) } }, label = { Text("Verified") }, modifier = Modifier.testTag("filter-verified"))
        }
        item {
            FilterChip(selected = filter.pinnedOnly, onClick = { onChange { it.copy(pinnedOnly = !it.pinnedOnly) } }, label = { Text("Pinned") }, modifier = Modifier.testTag("filter-pinned"))
        }
        item {
            FilterChip(selected = filter.unknownOnly, onClick = { onChange { it.copy(unknownOnly = !it.unknownOnly) } }, label = { Text("Unidentified") }, modifier = Modifier.testTag("filter-unidentified"))
        }
    }
}
