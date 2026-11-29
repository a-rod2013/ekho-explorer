package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.Business.Database.StreamUpdate
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.CardFilter
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.CardListRules
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCardRepository
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.journalMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JournalOverviewUiState(
    val cards: List<JournalCard> = emptyList(),
    val hasAnyCards: Boolean = false,
    val totalCards: Int = 0,
    val query: String = "",
    val filter: CardFilter = CardFilter(),
    val suggestions: List<String> = emptyList(),
    val ownerId: String = "",
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val hasPendingWrites: Boolean = false,
    val error: String? = null,
    val errorDetail: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class JournalOverviewViewModel(
    private val repository: JournalCardRepository,
    private val closeEndedPolls: (suspend () -> Unit)? = null,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(CardFilter())

    init {
        closeEndedPolls?.let { close ->
            viewModelScope.launch {
                try {
                    close()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: FirestoreException) {
                    // Tried again the next time.
                }
            }
        }
    }

    private data class Source(val update: StreamUpdate<List<JournalCard>>?, val error: String?, val loading: Boolean, val detail: String? = null)

    // A new sign-in (or a sign-out) restarts the stream, so one person's cards never show for another.
    private val source: Flow<Source> = EhkoCache.activeUserFlow.flatMapLatest { user ->
        if (!user.isSignedIn) {
            flowOf(Source(null, null, loading = false))
        } else {
            repository.observeCards()
                .map { Source(it, null, loading = false) }
                .onStart { emit(Source(null, null, loading = true)) }
                .catch { e ->
                    val message = (e as? FirestoreException)?.kind?.journalMessage() ?: "Something went wrong. Please try again."
                    emit(Source(null, message, loading = false, detail = e.message ?: e.javaClass.simpleName))
                }
        }
    }

    val state: StateFlow<JournalOverviewUiState> =
        combine(source, query, filter, EhkoCache.activeUserFlow) { src, q, f, user ->
            val all = src.update?.value.orEmpty()
            JournalOverviewUiState(
                cards = CardListRules.visible(all, q, f),
                hasAnyCards = all.isNotEmpty(),
                totalCards = all.size,
                query = q,
                filter = f,
                suggestions = CardListRules.suggestions(all, q),
                ownerId = user.userId,
                isLoading = src.loading,
                isOffline = src.update?.fromCache == true,
                hasPendingWrites = src.update?.hasPendingWrites == true,
                error = src.error,
                errorDetail = src.detail,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JournalOverviewUiState())

    fun onQueryChange(text: String) { query.value = text }

    fun onFilterChange(change: (CardFilter) -> CardFilter) { filter.value = change(filter.value) }
}

val journalOverviewViewModelFactory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        JournalOverviewViewModel(app.container.journalCardRepository, closeEndedPolls = { app.container.pollRepository.closeEndedPolls() })
    }
}
