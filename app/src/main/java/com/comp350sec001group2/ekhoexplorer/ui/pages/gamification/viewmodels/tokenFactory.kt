package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.GamificationRepository

fun tokenViewModelFactory(
    repository: GamificationRepository,
): ViewModelProvider.Factory = viewModelFactory {
    initializer<TokenViewModel> {
        TokenViewModel(repository)
    }
}

