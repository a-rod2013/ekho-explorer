package com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels

import androidx.lifecycle.ViewModel
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Comment
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.CommentFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Vote
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.CommentRepository
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Everything the comments sheet renders. */
data class CommentsUIState(
    val comments: List<Comment> = emptyList(),
    val isLoading: Boolean = true,
    val hasMore: Boolean = false,
    val error: FirestoreErrorKind? = null,
    val draftText: String = "",
    val replyingTo: Comment? = null,
    val isSending: Boolean = false,
)

private data class CommentComposerState(
    val draftText: String = "",
    val replyingTo: Comment? = null,
    val isSending: Boolean = false,
)

class CommentsViewModel(private val repository: CommentRepository) : ViewModel() {

    private val error = MutableStateFlow<FirestoreErrorKind?>(null)
    private val composer = MutableStateFlow(CommentComposerState())

    val uiState: StateFlow<CommentsUIState> =
        combine(
            repository.comments,
            repository.hasMore,
            repository.isLoading,
            combine(repository.streamError, error) { stream, action -> stream ?: action },
            composer,
        ) { comments, more, loading, failure, input ->
            CommentsUIState(
                comments = comments,
                isLoading = loading,
                hasMore = more,
                error = failure,
                draftText = input.draftText,
                replyingTo = input.replyingTo,
                isSending = input.isSending,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CommentsUIState())

    fun loadMore() = launchGuarded { repository.loadMore() }
    fun onSend(text: String) {
        val input = composer.value
        if (!EhkoCache.activeUser.canInteract || input.isSending || text.isBlank()) return

        composer.value = input.copy(isSending = true)

        viewModelScope.launch {
            try {
                repository.add(
                    text = text,
                    parentCommentId = input.replyingTo?.id,
                )
                composer.value = CommentComposerState()
                error.value = null
            } catch (e: FirestoreException) {
                error.value = e.kind
            } finally {
                composer.value = composer.value.copy(isSending = false)
            }
        }
    }
    fun onVote(commentId: String, tapped: Vote) = launchGuarded { if (EhkoCache.activeUser.canInteract) repository.vote(commentId, tapped) }

    fun onDraftChanged(text: String) {
        if (composer.value.isSending) return

        composer.value = composer.value.copy(
            draftText = text.take(CommentFields.MAX_TEXT_LENGTH),
        )
    }

    fun onReply(comment: Comment) {
        if (composer.value.isSending) return

        composer.value = composer.value.copy(replyingTo = comment)
    }

    fun onCancelReply() {
        if (composer.value.isSending) return

        composer.value = composer.value.copy(replyingTo = null)
    }

    private fun launchGuarded(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                error.value = null
            } catch (e: FirestoreException) {
                error.value = e.kind
            }
        }
    }
}

fun commentsViewModelFactory(postId: String) = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        CommentsViewModel(app.container.commentRepositoryFor(postId))
    }
}
