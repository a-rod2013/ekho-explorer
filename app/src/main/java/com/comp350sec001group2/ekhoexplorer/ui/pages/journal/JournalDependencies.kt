package com.comp350sec001group2.ekhoexplorer.ui.pages.journal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.CardPhoto
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.AndroidPlaceNames
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.PlaceNames
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesApiDetails
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesDetails
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.SpeciesApiSearch
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.SpeciesSearch
import kotlinx.coroutines.CancellationException

@Composable
fun rememberJournalPhotoLoader(): JournalPhotoLoader {
    val app = LocalContext.current.applicationContext as EkhoApp
    return remember(app) { app.container.journalCardRepository }
}

@Composable
fun rememberPollRepository(): com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRepository {
    val app = LocalContext.current.applicationContext as EkhoApp
    return remember(app) { app.container.pollRepository }
}

@Composable
fun rememberSpeciesSearch(): SpeciesSearch {
    val app = LocalContext.current.applicationContext as EkhoApp
    return remember(app) { SpeciesApiSearch(app.container.speciesApi) }
}

@Composable
fun rememberCardPhotos(loader: JournalPhotoLoader, ownerId: String, card: JournalCard): State<List<CardPhoto>> =
    produceState(emptyList(), loader, ownerId, card.id, card.cardPhotoCount, card.updatedAtMillis) {
        value = try {
            if (card.cardPhotoCount == 0) emptyList() else loader.cardPhotos(ownerId, card.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

@Composable
fun rememberSpeciesDetails(): SpeciesDetails {
    val app = LocalContext.current.applicationContext as EkhoApp
    return remember(app) { SpeciesApiDetails(app.container.speciesApi) }
}

@Composable
fun rememberPlaceNames(): PlaceNames {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidPlaceNames(context) }
}
