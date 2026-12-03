package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.views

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalNote
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalObservation
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCategory
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesChoice
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.journalCategory
import com.comp350sec001group2.ekhoexplorer.ui.components.EmptyState
import androidx.compose.foundation.lazy.itemsIndexed
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.PlaceNames
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SPECIES_DESCRIPTION_SOURCE
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesDetails
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.cardDescription
import com.comp350sec001group2.ekhoexplorer.Business.Species.SpeciesApiResult
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.CardActionBar
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.CardActions
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.CardCarousel
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.ObservationTimelineRow
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.ownerPages
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.seenText
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberPlaceNames
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberSpeciesDetails
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.SpeciesPickerSheet
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.VerifySheet
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.verifyViewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRules
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.SpeciesSearch
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.categoryLabel
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.formatDate
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberCardPhotos
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberJournalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberSpeciesSearch
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.CardDetailViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.cardDetailViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import kotlinx.coroutines.CancellationException
import java.nio.ByteBuffer
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache

internal const val MAX_NOTE_LENGTH = 500

internal fun shareCaption(card: JournalCard): String {
    val times = if (card.observationCount == 1) "1 time" else "${card.observationCount} times"
    val name = card.commonName.ifBlank { card.scientificName }
    val scientific = if (card.scientificName.isNotBlank() && card.scientificName != name) " (${card.scientificName})" else ""
    return "I spotted a $name$scientific! I have seen it $times so far."
}

@Composable
fun CardDetailScreen(
    cardId: String,
    onBack: () -> Unit,
    onShare: (caption: String) -> Unit,
    onShowOnMap: (cardId: String) -> Unit = {},
    viewModel: CardDetailViewModel = viewModel(key = "card-$cardId", factory = cardDetailViewModelFactory(cardId)),
    photoLoader: JournalPhotoLoader = rememberJournalPhotoLoader(),
    search: SpeciesSearch = rememberSpeciesSearch(),
    speciesDetails: SpeciesDetails = rememberSpeciesDetails(),
    placeNames: PlaceNames = rememberPlaceNames(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()
    val d = AppStyle.dimens
    val c = AppStyle.colors

    LaunchedEffect(state.cardDeleted) { if (state.cardDeleted) onBack() }
    LaunchedEffect(state.message) {
        // The message is shown inline below; clear it after a moment so it does not stick.
        if (state.message != null) {
            kotlinx.coroutines.delay(10_000)
            viewModel.onMessageShown()
        }
    }

    var deleteTarget by remember { mutableStateOf<JournalObservation?>(null) }
    var showVerify by remember { mutableStateOf(false) }
    var startedNote by remember { mutableStateOf<String?>(null) }
    var identifyTarget by remember { mutableStateOf<String?>(null) }
    var pendingSpecies by remember { mutableStateOf<Pair<String, SpeciesChoice>?>(null) }

    val card = state.card
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        card == null -> Column(Modifier.fillMaxSize().testTag("card-gone"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            EmptyState(title = "This card is no longer available.", message = "It may have been deleted.")
            TextButton(onClick = onBack) { Text("Back") }
        }
        else -> {
            val fetched by produceState<SpeciesApiResult?>(null, card.id, card.taxonId, card.description.isBlank(), card.referencePhotoUrl) {
                val id = card.taxonId
                value = if (id != null && (card.description.isBlank() || card.referencePhotoUrl == null)) {
                    try {
                        speciesDetails.details(id)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        null
                    }
                } else null
            }
            val description = card.description.ifBlank { cardDescription(fetched?.description) }
            val descriptionSource = when {
                card.description.isNotBlank() -> card.descriptionSource
                description.isNotBlank() -> SPECIES_DESCRIPTION_SOURCE
                else -> ""
            }
            val referenceUrl = card.referencePhotoUrl ?: fetched?.imageUrl
            val pages = remember(referenceUrl, state.observations) { ownerPages(referenceUrl, state.observations) }
            val check = PollRules.canStart(card, System.currentTimeMillis())
            val observations = remember(state.observations) { state.observations.sortedByDescending { it.observedAt } }
            val canShowOnMap = !card.isUnknown && state.observations.any { it.hasPin }
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("card-detail"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = d.xl),
                verticalArrangement = Arrangement.spacedBy(d.md),
            ) {
                item { CardCarousel(pages, "card:${state.ownerId}:${card.id}", photoLoader, card.isUnknown) }
                item {
                    CardActionBar(
                        CardActions(
                            pinned = card.pinned,
                            onTogglePin = viewModel::onTogglePinned,
                            verified = check == PollRules.StartCheck.AlreadyVerified,
                            verifyEnabled = activeUser.canInteract &&
                                check == PollRules.StartCheck.Allowed,
                            shareEnabled = activeUser.canInteract,
                            onShare = if (card.isUnknown) null
                            else ({ onShare(shareCaption(card)) }),
                            onVerify = if (card.isUnknown) null
                            else ({ showVerify = true }),
                            onShowOnMap = if (canShowOnMap)
                                ({ onShowOnMap(card.id) })
                            else null,
                        ),
                    )
                }

                item {
                    Column(modifier = Modifier.padding(horizontal = d.lg), verticalArrangement = Arrangement.spacedBy(d.xs)) {
                        Text(
                            if (card.isUnknown) "Unidentified" else card.commonName.ifBlank { card.scientificName },
                            style = AppStyle.type.username,
                            color = c.textPrimary,
                            modifier = Modifier.testTag("card-title"),
                        )
                        if (card.scientificName.isNotBlank() && !card.isUnknown) {
                            Text(card.scientificName, style = AppStyle.type.caption, fontStyle = FontStyle.Italic, color = c.textSecondary)
                        }
                        Text(
                            "${categoryLabel(card.category)}, ${seenText(card.observationCount).replaceFirstChar { it.lowercase() }}",
                            style = AppStyle.type.count,
                            color = c.textSecondary,
                        )
                        Text(
                            "First seen ${formatDate(card.firstObservedAt)}, last seen ${formatDate(card.lastObservedAt)}",
                            style = AppStyle.type.count,
                            color = c.textSecondary,
                        )
                        if (state.hasPendingWrites) Text("Waiting to sync", style = AppStyle.type.count, color = c.accent, modifier = Modifier.testTag("card-waiting-${card.id}"))
                        if (state.isOffline) Text("Showing saved data", style = AppStyle.type.count, color = c.textSecondary)
                    }
                }
                state.message?.let { msg ->
                    item {
                        Column(modifier = Modifier.padding(horizontal = d.lg), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(msg, style = AppStyle.type.caption, color = c.accent, modifier = Modifier.testTag("card-message"))
                            state.messageDetail?.let { Text(it, style = AppStyle.type.count, color = c.textSecondary, modifier = Modifier.testTag("card-message-detail")) }
                        }
                    }
                }
                if (description.isNotBlank()) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = d.lg), verticalArrangement = Arrangement.spacedBy(d.xs)) {
                            Text(description, style = AppStyle.type.caption, color = c.textPrimary, modifier = Modifier.testTag("card-description"))
                            if (descriptionSource.isNotBlank()) {
                                Text("Source: $descriptionSource", style = AppStyle.type.count, color = c.textSecondary, modifier = Modifier.testTag("card-description-source"))
                            }
                        }
                    }
                }

                if (!card.isUnknown) {
                    val reason = if (check == PollRules.StartCheck.Allowed || check == PollRules.StartCheck.AlreadyVerified) "" else PollRules.reasonText(check)
                    if (reason.isNotBlank()) {
                        item { Text(reason, style = AppStyle.type.count, color = c.textSecondary, modifier = Modifier.padding(horizontal = d.lg).testTag("verify-reason")) }
                    }
                    startedNote?.let { note ->
                        item { Text(note, style = AppStyle.type.count, color = c.accent, modifier = Modifier.padding(horizontal = d.lg).testTag("verify-started")) }
                    }
                }

                item { HorizontalDivider(color = c.divider) }
                item { Text("Observations", style = AppStyle.type.username, color = c.textPrimary, modifier = Modifier.padding(horizontal = d.lg)) }
                itemsIndexed(observations, key = { _, obs -> "obs-${obs.id}" }) { index, obs ->
                    ObservationTimelineRow(
                        observation = obs,
                        placeNames = placeNames,
                        isFirst = index == 0,
                        isLast = index == observations.lastIndex,
                        canIdentify = card.isUnknown,
                        onDelete = { deleteTarget = obs },
                        onIdentify = { identifyTarget = obs.id },
                        modifier = Modifier.padding(horizontal = d.lg),
                        gapBelow = d.md,
                    )
                }

                item { HorizontalDivider(color = c.divider) }
                item { Text("Notes", style = AppStyle.type.username, color = c.textPrimary, modifier = Modifier.padding(horizontal = d.lg)) }
                item { Box(Modifier.padding(horizontal = d.lg)) { NoteEditor(onSave = { text -> viewModel.onSaveNote(null, text) }) } }
                items(state.notes, key = { "note-${it.id}" }) { note ->
                    Box(Modifier.padding(horizontal = d.lg)) {
                        NoteRow(note = note, onSave = { text -> viewModel.onSaveNote(note.id, text) }, onDelete = { viewModel.onDeleteNote(note.id) })
                    }
                }
            }
        }
    }

    deleteTarget?.let { obs ->
        val isLast = (state.card?.observationCount ?: 0) <= 1
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete this observation?") },
            text = {
                Text(
                    "This removes the observation, its pictures and its map pin." +
                        if (isLast) " This is the last observation of this species, so the card and its notes will be deleted too." else ""
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.onDeleteObservation(obs.id); deleteTarget = null }, modifier = Modifier.testTag("confirm-delete-observation")) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }

    if (showVerify && activeUser.canInteract) {
        VerifySheet(
            viewModel = viewModel(key = "verify-$cardId", factory = verifyViewModelFactory(cardId)),
            photoLoader = photoLoader,
            onStarted = {
                showVerify = false
                startedNote = "Your poll is live in the feed. It runs for 24 hours."
            },
            onDismiss = { showVerify = false },
        )
    }

    identifyTarget?.let { obsId ->
        SpeciesPickerSheet(
            search = search,
            allowUnknown = false,
            onDismiss = { identifyTarget = null },
            onChosen = { choice ->
                identifyTarget = null
                val species = (choice as? SpeciesChoice.Species)?.result
                if (species != null && species.journalCategory() == null) pendingSpecies = obsId to choice
                else viewModel.onIdentify(obsId, choice, null)
            },
        )
    }

    pendingSpecies?.let { (obsId, choice) ->
        AlertDialog(
            onDismissRequest = { pendingSpecies = null },
            title = { Text("What kind is it?") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(d.sm)) {
                    JournalCategory.entries.forEach { category ->
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.onIdentify(obsId, choice, category); pendingSpecies = null },
                            label = { Text(categoryLabel(category)) },
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pendingSpecies = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun NoteEditor(onSave: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(AppStyle.dimens.xs)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Add a note") },
            supportingText = { Text("${text.length} / $MAX_NOTE_LENGTH") },
            modifier = Modifier.fillMaxWidth().testTag("note-input"),
        )
        TextButton(onClick = { onSave(text); if (text.isNotBlank() && text.trim().length <= MAX_NOTE_LENGTH) text = "" }, modifier = Modifier.testTag("note-save")) { Text("Save note") }
    }
}

@Composable
private fun NoteRow(note: JournalNote, onSave: (String) -> Unit, onDelete: () -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var text by remember(note.id, note.text) { mutableStateOf(note.text) }
    Column(modifier = Modifier.fillMaxWidth().testTag("note-${note.id}"), verticalArrangement = Arrangement.spacedBy(AppStyle.dimens.xs)) {
        if (editing) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                supportingText = { Text("${text.length} / $MAX_NOTE_LENGTH") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row {
                TextButton(onClick = { onSave(text); editing = false }) { Text("Save") }
                TextButton(onClick = { text = note.text; editing = false }) { Text("Cancel") }
            }
        } else {
            Text(note.text, style = AppStyle.type.caption, color = AppStyle.colors.textPrimary)
            Text(formatDate(note.updatedAtMillis), style = AppStyle.type.count, color = AppStyle.colors.textSecondary, fontStyle = FontStyle.Italic)
            Row {
                TextButton(onClick = { editing = true }) { Text("Edit") }
                TextButton(onClick = onDelete, modifier = Modifier.testTag("delete-note-${note.id}")) { Text("Delete") }
            }
        }
    }
}
