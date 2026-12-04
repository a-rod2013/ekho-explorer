package com.comp350sec001group2.ekhoexplorer.ui.pages.auth.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.AppContainer
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.BanAppealRequest
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import kotlin.coroutines.cancellation.CancellationException

class AccountBannedViewModel(
    private val container: AppContainer
) : ViewModel() {

    suspend fun getBanAppeal(
        userId: String,
        actionId: String,
    ): BanAppealRequest? =
        container.supportRepository.banAppealRequest(userId, actionId)

    suspend fun submitBanAppeal(
        userId: String,
        actionId: String,
        reason: String,
    ) {
        container.supportRepository.requestBanAppeal(
            userId,
            actionId,
            reason
        )
    }

    suspend fun getBanReason(actionId: String): String? {
        return try {
            container.getBanReason(actionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
}

val accountBannedViewModelFactory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        AccountBannedViewModel(app.container)
    }
}
