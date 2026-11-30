package com.comp350sec001group2.ekhoexplorer.Business.Gamification

import kotlin.random.Random

object SlotRules {
    const val HorizontalChance = 40
    const val DiagonalChance = 20
    const val HorizontalMultiplier = 2L
    const val DiagonalMultiplier = 3L
    const val MaxBet = Long.MAX_VALUE / DiagonalMultiplier

    val horizontalLines = List(4) { row -> List(3) { row } }
    val diagonalLines = listOf(listOf(0, 1, 2), listOf(1, 2, 3),
        listOf(2, 1, 0), listOf(3, 2, 1))

    fun winningLines(board: List<List<Int>>): List<List<Int>> {
        require(board.size == 4 && board.all { it.size == 3 && it.all { id -> id in 0..7 } })
        return (horizontalLines + diagonalLines).filter { line ->
            (1..2).all { column -> board[line[column]][column] == board[line[0]][0] }
        }
    }

    fun createSpin(bet: Long, random: Random = Random.Default): SlotSpinResult {
        require(bet in 1..MaxBet)
        val roll = random.nextInt(100)
        val target = when {
            roll < HorizontalChance -> horizontalLines.random(random)
            roll < HorizontalChance + DiagonalChance -> diagonalLines.random(random)
            else -> null
        }

        while (true) {
            val board = List(4) { MutableList(3) { random.nextInt(8) } }
            if (target != null) {
                val symbol = random.nextInt(8)
                repeat(3) { column -> board[target[column]][column] = symbol }
            }
            val winners = winningLines(board)
            if ((target == null && winners.isEmpty()) || winners == listOf(target)) {
                val multiplier = when (target) {
                    null -> 0L
                    in horizontalLines -> HorizontalMultiplier
                    else -> DiagonalMultiplier
                }
                return SlotSpinResult(bet, board.map { it.toList() }, bet * multiplier)
            }
        }
    }

    fun increaseBet(bet: Long, amount: Long, balance: Long): Long {
        val limit = balance.coerceIn(0L, MaxBet)
        val current = bet.coerceIn(0L, limit)
        return current + minOf(amount.coerceAtLeast(0L), limit - current)
    }
}

data class SlotSpinResult(
    val bet: Long,
    val board: List<List<Int>>,
    val payout: Long,
) {
    val winningLine: List<Int>? get() = SlotRules.winningLines(board).singleOrNull()
    val net: Long get() = payout - bet

    fun validate(expectedBet: Long) {
        require(bet == expectedBet && bet in 1..SlotRules.MaxBet)
        val lines = SlotRules.winningLines(board)
        require(lines.size <= 1)
        val multiplier = when (lines.singleOrNull()) {
            null -> 0L
            in SlotRules.horizontalLines -> SlotRules.HorizontalMultiplier
            else -> SlotRules.DiagonalMultiplier
        }
        require(payout == bet * multiplier)
    }
}
