package com.comp350sec001group2.ekhoexplorer.Business.Gamification.tests

import com.comp350sec001group2.ekhoexplorer.Business.Gamification.SlotSpinResult
import org.junit.Assert.fail

/** Independent test fixtures and an oracle: no production line tables or payout logic. */
object SlotFixtures {
    val losingBoard = List(4) { listOf(0, 1, 2) }
    val horizontalBoard = listOf(
        listOf(3, 3, 3), listOf(0, 1, 2), listOf(0, 1, 2), listOf(0, 1, 2),
    )
    val diagonalBoard = listOf(
        listOf(3, 1, 2), listOf(0, 3, 2), listOf(0, 1, 3), listOf(0, 1, 2),
    )

    // Each inner list gives a row for the left, center, and right columns.
    val paths = listOf(
        listOf(0, 0, 0), listOf(1, 1, 1), listOf(2, 2, 2), listOf(3, 3, 3),
        listOf(0, 1, 2), listOf(1, 2, 3), listOf(2, 1, 0), listOf(3, 2, 1),
    )

    fun oracleLines(board: List<List<Int>>): Set<List<Int>> = paths.filter { rows ->
        val cells = listOf(board[rows[0]][0], board[rows[1]][1], board[rows[2]][2])
        cells.distinct().size == 1
    }.toSet()

    fun singleLineBoard(path: List<Int>, symbol: Int): List<List<Int>> {
        val board = losingBoard.map { it.toMutableList() }
        repeat(3) { column -> board[path[column]][column] = 3 }
        // A permutation preserves the number of matches while testing every symbol.
        return board.map { row -> row.map { when (it) { 3 -> symbol; symbol -> 3; else -> it } } }
    }

    fun horizontal(bet: Long = 10L) = SlotSpinResult(bet, horizontalBoard, bet * 2)
    fun diagonal(bet: Long = 10L) = SlotSpinResult(bet, diagonalBoard, bet * 3)
    fun loss(bet: Long = 10L) = SlotSpinResult(bet, losingBoard, 0L)
}

inline fun <reified T : Throwable> expectFailure(block: () -> Unit): T {
    try { block() } catch (failure: Throwable) {
        if (failure is T) return failure
        throw AssertionError("Expected ${T::class.java.name}, got ${failure::class.java.name}", failure)
    }
    fail("Expected ${T::class.java.name}")
    throw AssertionError("Unreachable")
}
