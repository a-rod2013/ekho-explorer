package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow


class GamificationLogic : ViewModel() {
    private val _isSpinning = MutableStateFlow(false)
    val isSpinning: StateFlow<Boolean> = _isSpinning.asStateFlow()

    fun tryStartSpin(): Boolean = _isSpinning.compareAndSet(false, true)

    fun finishSpin() {
        _isSpinning.value = false
    }
    fun chooseMessage(): String = slotMessages.random()
}

private val slotMessages = listOf(
    "A LITTLE WILD LUCK?",
    "FEELING LUCKY, NATURALLY?",
    "LET YOUR LUCK BLOOM!",
    "TAKE A SPIN ON THE WILD SIDE!",
    "MAY THE FOREST BE WITH YOU!",
    "LEAF IT TO LUCK!",
    "BRANCH OUT AND TRY YOUR LUCK!",
    "WILD THINGS COME TO THOSE WHO SPIN!",
    "LET THE GOOD TIMES GROW!",
    "ROOTING FOR A WIN!",
    "WHAT WILL NATURE TURN UP?",
    "FORTUNE FAVORS THE WILD!",
    "A LITTLE BIRD TOLD ME YOU’RE LUCKY!",
    "TURN OVER A LUCKY LEAF!"
)
