package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCategory
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesChoice
import com.comp350sec001group2.ekhoexplorer.Business.Species.SpeciesApiResult
import com.comp350sec001group2.ekhoexplorer.Business.Species.SpeciesApiService
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

fun interface SpeciesSearch {
    suspend fun search(query: String): List<SpeciesApiResult>
}

class SpeciesApiSearch(private val service: SpeciesApiService) : SpeciesSearch {
    override suspend fun search(query: String): List<SpeciesApiResult> = service.searchSpecies(query)
}

internal fun categoryLabel(category: JournalCategory): String = when (category) {
    JournalCategory.PLANT -> "Plant"
    JournalCategory.ANIMAL -> "Animal"
    JournalCategory.INSECT -> "Insect"
    JournalCategory.FUNGI -> "Fungi"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeciesPickerSheet(
    search: SpeciesSearch,
    onChosen: (SpeciesChoice) -> Unit,
    onDismiss: () -> Unit,
    allowUnknown: Boolean = true,
) {
    val d = AppStyle.dimens
    val c = AppStyle.colors
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SpeciesApiResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }

    // Wait for the typing to pause, and for at least two letters, before asking the server.
    LaunchedEffect(query) {
        val q = query.trim()
        failed = false
        if (q.length < 2) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        delay(400)
        loading = true
        try {
            results = search.search(q)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            results = emptyList()
            failed = true
        }
        loading = false
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = d.lg).padding(bottom = d.xl),
            verticalArrangement = Arrangement.spacedBy(d.sm),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search by name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("species-search"),
            )
            if (allowUnknown) {
                Text(
                    text = "Not sure what it is",
                    style = AppStyle.type.captionAction,
                    color = c.accent,
                    modifier = Modifier.fillMaxWidth().clickable { showCategories = !showCategories }.padding(vertical = d.sm).testTag("species-unknown"),
                )
                if (showCategories) {
                    Row(horizontalArrangement = Arrangement.spacedBy(d.sm)) {
                        JournalCategory.entries.forEach { category ->
                            FilterChip(
                                selected = false,
                                onClick = { onChosen(SpeciesChoice.Unknown(category)) },
                                label = { Text(categoryLabel(category)) },
                                modifier = Modifier.testTag("species-unknown-${category.name}"),
                            )
                        }
                    }
                }
            }
            if (loading) CircularProgressIndicator(modifier = Modifier.size(24.dp).testTag("species-loading"), strokeWidth = 2.dp)
            if (failed) {
                Text(
                    text = if (allowUnknown) "Species search is unavailable. You can pick Not sure and identify it later."
                    else "Species search is unavailable. Try again later.",
                    style = AppStyle.type.caption,
                    color = c.textSecondary,
                    modifier = Modifier.testTag("species-error"),
                )
            } else if (!loading && query.trim().length >= 2 && results.isEmpty()) {
                Text("No species found.", style = AppStyle.type.caption, color = c.textSecondary, modifier = Modifier.testTag("species-none"))
            }
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(results, key = { it.id }) { result ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onChosen(SpeciesChoice.Species(result)) }
                            .padding(vertical = d.sm).testTag("species-result-${result.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d.md),
                    ) {
                        if (result.imageUrl != null) {
                            AsyncImage(
                                model = result.imageUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(48.dp),
                            )
                        }
                        Column {
                            Text(result.commonName ?: result.scientificName, style = AppStyle.type.username, color = c.textPrimary)
                            Text(result.scientificName, style = AppStyle.type.caption, fontStyle = FontStyle.Italic, color = c.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
