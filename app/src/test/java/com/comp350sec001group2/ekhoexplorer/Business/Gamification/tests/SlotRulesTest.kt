package com.comp350sec001group2.ekhoexplorer.Business.Gamification.tests

import com.comp350sec001group2.ekhoexplorer.Business.Gamification.SlotRules
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.SlotSpinResult

import com.comp350sec001group2.ekhoexplorer.Business.Gamification.tests.SlotFixtures as F
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.tests.expectFailure
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class SlotRulesTest {
    @Test fun `every horizontal and diagonal is recognized for every icon`() {
        for (path in F.paths) for (symbol in 0..7) {
            val board = F.singleLineBoard(path, symbol)
            assertEquals("path=$path symbol=$symbol", setOf(path), SlotRules.winningLines(board).toSet())
        }
    }

    @Test fun `a repeated column and pairs are not winning lines`() {
        assertTrue(SlotRules.winningLines(F.losingBoard).isEmpty())
        val horizontalPair = F.losingBoard.map { it.toMutableList() }
        horizontalPair[0][0] = 3
        horizontalPair[0][1] = 3
        assertTrue(SlotRules.winningLines(horizontalPair).isEmpty())
        val diagonalPair = F.losingBoard.map { it.toMutableList() }
        diagonalPair[0][0] = 3
        diagonalPair[1][1] = 3
        assertTrue(SlotRules.winningLines(diagonalPair).isEmpty())
    }

    @Test fun `a uniform board has all eight matches and is rejected for settlement`() {
        val board = List(4) { List(3) { 7 } }
        assertEquals(F.paths.toSet(), SlotRules.winningLines(board).toSet())
        expectFailure<IllegalArgumentException> { SlotSpinResult(10L, board, 20L).validate(10L) }
    }

    @Test fun `malformed boards are rejected`() {
        val malformed = listOf(
            emptyList(), F.losingBoard.take(3), F.losingBoard + listOf(listOf(0, 1, 2)),
            List(4) { listOf(0, 1) }, List(4) { listOf(0, 1, 2, 3) },
            List(4) { listOf(-1, 1, 2) }, List(4) { listOf(0, 1, 8) },
        )
        malformed.forEach { board ->
            expectFailure<IllegalArgumentException> { SlotRules.winningLines(board) }
        }
    }

    @Test fun `payouts include the wager and net profit subtracts it`() {
        val horizontal = F.horizontal()
        val diagonal = F.diagonal()
        val loss = F.loss()
        listOf(horizontal, diagonal, loss).forEach { it.validate(10L) }
        assertEquals(10L, horizontal.net)
        assertEquals(20L, diagonal.net)
        assertEquals(-10L, loss.net)
        assertEquals(listOf(0, 0, 0), horizontal.winningLine)
        assertEquals(listOf(0, 1, 2), diagonal.winningLine)
        assertNull(loss.winningLine)
    }

    @Test fun `forged payouts and a different wager cannot be settled`() {
        listOf(
            F.horizontal().copy(payout = 30L), F.diagonal().copy(payout = 20L),
            F.loss().copy(payout = 10L), F.horizontal().copy(payout = -1L),
        ).forEach { forged -> expectFailure<IllegalArgumentException> { forged.validate(10L) } }
        expectFailure<IllegalArgumentException> { F.horizontal().validate(9L) }
    }

    @Test fun `zero negative and overflowing wagers are rejected`() {
        listOf(0L, -1L, Long.MIN_VALUE, SlotRules.MaxBet + 1, Long.MAX_VALUE).forEach { bet ->
            expectFailure<IllegalArgumentException> { SlotRules.createSpin(bet, Random(350)) }
        }
    }

    @Test(timeout = 5_000) fun `the exact advertised probability boundaries choose the right categories`() {
        for ((roll, expectedPayout) in listOf(0 to 20L, 39 to 20L, 40 to 30L, 59 to 30L, 60 to 0L, 99 to 0L)) {
            val spin = SlotRules.createSpin(10L, FirstRollRandom(roll))
            val lines = F.oracleLines(spin.board)
            assertEquals("roll=$roll", expectedPayout, spin.payout)
            assertEquals(if (expectedPayout == 0L) 0 else 1, lines.size)
            if (expectedPayout == 20L) assertEquals(1, lines.single().distinct().size)
            if (expectedPayout == 30L) assertEquals(3, lines.single().distinct().size)
        }
    }

    @Test(timeout = 20_000) fun `generated boards match their payout and the 40-20-40 distribution`() {
        val random = Random(0x350)
        val counts = IntArray(3)
        val seenPaths = mutableSetOf<List<Int>>()
        val winningIcons = IntArray(8)
        repeat(100_000) { index ->
            val spin = SlotRules.createSpin(10L, random)
            assertEquals(4, spin.board.size)
            assertTrue(spin.board.all { row -> row.size == 3 && row.all { it in 0..7 } })
            val lines = F.oracleLines(spin.board)
            assertTrue("spin=$index contains accidental extra wins", lines.size <= 1)
            if (lines.isEmpty()) {
                assertEquals(0L, spin.payout)
                counts[2]++
            } else {
                val path = lines.single()
                val horizontal = path.distinct().size == 1
                assertEquals(if (horizontal) 20L else 30L, spin.payout)
                counts[if (horizontal) 0 else 1]++
                seenPaths += path
                winningIcons[spin.board[path[0]][0]]++
            }
        }
        // Fixed seed: reproducible. Bounds are roughly six binomial standard deviations,
        // broad enough for sampling noise but narrow enough to catch meaningful rate changes.
        assertTrue("horizontal=${counts[0]}", abs(counts[0] - 40_000) < 1_000)
        assertTrue("diagonal=${counts[1]}", abs(counts[1] - 20_000) < 800)
        assertTrue("loss=${counts[2]}", abs(counts[2] - 40_000) < 1_000)
        assertEquals(F.paths.toSet(), seenPaths)
        winningIcons.forEach { count -> assertTrue("winning-icon count=$count", count in 6_500..8_500) }
    }

    @Test(timeout = 5_000) fun `the largest supported wager never overflows its payout`() {
        for (roll in listOf(0, 40, 60)) {
            val spin = SlotRules.createSpin(SlotRules.MaxBet, FirstRollRandom(roll))
            spin.validate(SlotRules.MaxBet)
            assertTrue(spin.payout >= 0L)
            val expected = when (roll) { 0 -> SlotRules.MaxBet * 2; 40 -> SlotRules.MaxBet * 3; else -> 0L }
            assertEquals(expected, spin.payout)
        }
    }

    @Test fun `bet increases cap at the wallet and tolerate large integers`() {
        assertEquals(6L, SlotRules.increaseBet(5L, 1L, 100L))
        assertEquals(10L, SlotRules.increaseBet(5L, 5L, 100L))
        assertEquals(15L, SlotRules.increaseBet(5L, 10L, 100L))
        assertEquals(9L, SlotRules.increaseBet(5L, 10L, 9L))
        assertEquals(0L, SlotRules.increaseBet(5L, 10L, 0L))
        assertEquals(SlotRules.MaxBet, SlotRules.increaseBet(SlotRules.MaxBet - 1, Long.MAX_VALUE, Long.MAX_VALUE))
        assertEquals(5L, SlotRules.increaseBet(5L, -10L, 100L))
    }

    private class FirstRollRandom(private val roll: Int) : Random() {
        private val delegate = Random(350)
        private var first = true
        override fun nextBits(bitCount: Int): Int = delegate.nextBits(bitCount)
        override fun nextInt(until: Int): Int {
            if (first) {
                check(until == 100)
                first = false
                return roll
            }
            return delegate.nextInt(until)
        }
    }
}
