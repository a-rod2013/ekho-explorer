package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.AndroidObservationLocationSource
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.CardIdentity
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCardRepository
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCategory
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.LocationResult
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.LocationWarning
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.NewObservation
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.ObservationLocationSource
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesApiDetails
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesChoice
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesDetails
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.withSpeciesDetails
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.identity
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.journalCategory
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoException
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.journalMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache

const val MAX_OBSERVATION_PICTURES = 3

data class ObservationComposerUiState(
    val photos: List<Uri> = emptyList(),
    val choice: SpeciesChoice? = null,
    val category: JournalCategory? = null,
    val isPublic: Boolean = false,
    val location: LocationResult? = null,
    val isSaving: Boolean = false,
    val message: String? = null,
    val messageDetail: String? = null,
    val savedCardId: String? = null,
) {
    val identity: CardIdentity? get() = choice?.identity(category)

    val needsCategory: Boolean get() = (choice as? SpeciesChoice.Species)?.result?.journalCategory() == null && choice is SpeciesChoice.Species

    val canSave: Boolean get() = photos.isNotEmpty() && identity != null && !isSaving && savedCardId == null

    val checkingLocation: Boolean get() = location == null
    val locationWarning: String? get() = LocationWarning.text(location)
}

class ObservationComposerViewModel(
    private val repository: JournalCardRepository,
    private val locationSource: ObservationLocationSource,
    private val resolver: ContentResolver,
    private val speciesDetails: SpeciesDetails = SpeciesDetails { null },
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _state = MutableStateFlow(ObservationComposerUiState())
    val state: StateFlow<ObservationComposerUiState> = _state.asStateFlow()

    fun onPhotosAdded(uris: List<Uri>) = _state.update { s ->
        val merged = (s.photos + uris).distinct()
        s.copy(
            photos = merged.take(MAX_OBSERVATION_PICTURES),
            message = if (merged.size > MAX_OBSERVATION_PICTURES) "An observation can have at most $MAX_OBSERVATION_PICTURES pictures." else s.message,
        )
    }

    fun onPhotoRemoved(uri: Uri) = _state.update { it.copy(photos = it.photos - uri) }

    fun onSpeciesChosen(choice: SpeciesChoice) = _state.update { it.copy(choice = choice, category = null) }

    fun onCategoryChosen(category: JournalCategory) = _state.update { it.copy(category = category) }

    fun onPublicChanged(isPublic: Boolean) = _state.update { it.copy(isPublic = isPublic) }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    fun checkLocation() {
        _state.update { it.copy(location = null) }
        viewModelScope.launch {
            val result = locationSource.current()
            _state.update { it.copy(location = result) }
        }
    }

    fun onSave() {
        val s = _state.value
        val identity = s.identity ?: return
        if (!s.canSave) return
        _state.update { it.copy(isSaving = true, message = null, messageDetail = null) }
        viewModelScope.launch {
            try {
                val observation = NewObservation(
                    card = identity.withSpeciesDetails(speciesDetails),
                    observedAt = clock(),
                    isPublic = s.isPublic && EhkoCache.activeUser.canInteract,
                    location = (s.location as? LocationResult.Found)?.point,
                    photoSources = s.photos.map { uri ->
                        {
                            resolver.openInputStream(uri) ?: throw PhotoException(PhotoErrorKind.INVALID_IMAGE, "Could not open the picture")
                        }
                    },
                )
                val cardId = repository.record(observation)
                _state.update { it.copy(isSaving = false, savedCardId = cardId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: PhotoException) {
                _state.update { it.copy(isSaving = false, message = e.kind.journalMessage(), messageDetail = e.message) }
            } catch (e: FirestoreException) {
                _state.update { it.copy(isSaving = false, message = e.kind.journalMessage(), messageDetail = e.message) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        message = "The observation could not be saved. Please try again.",
                        messageDetail = e.message ?: e.javaClass.simpleName,
                    )
                }
            }
        }
    }
}

val observationComposerViewModelFactory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        ObservationComposerViewModel(
            repository = app.container.journalCardRepository,
            locationSource = AndroidObservationLocationSource(app),
            resolver = app.contentResolver,
            speciesDetails = SpeciesApiDetails(app.container.speciesApi),
        )
    }
}
