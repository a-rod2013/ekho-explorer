package com.comp350sec001group2.ekhoexplorer.Business.Trails

import com.comp350sec001group2.ekhoexplorer.Business.Location.LocationAccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WalkSessionTest {
    @Test
    fun foregroundRecordingRetainsPathWhenAppLeaves() {
        val store = TestWalkStore()
        val session = WalkSession(store)
        assertTrue(session.start(LocationAccess.PRECISE_FOREGROUND))
        session.onFix(firstFix)

        session.onAppLeft(LocationAccess.PRECISE_FOREGROUND)
        session.onFix(secondFix)
        assertEquals(WalkPhase.INTERRUPTED, session.state.value.phase)
        assertEquals(listOf(firstFix.point), store.load())
        assertFalse(session.resume(LocationAccess.PRECISE_FOREGROUND))

        session.onAppReturned()
        assertTrue(session.resume(LocationAccess.PRECISE_FOREGROUND))
        session.onFix(secondFix)
        assertEquals(listOf(firstFix.point, secondFix.point), session.finish())
        assertTrue(store.load().isEmpty())
    }

    @Test
    fun backgroundRecordingContinuesUntilPreciseAccessIsLost() {
        val session = WalkSession(TestWalkStore())
        assertTrue(session.start(LocationAccess.PRECISE_BACKGROUND))
        session.onFix(firstFix)
        session.onAppLeft(LocationAccess.PRECISE_BACKGROUND)
        session.onFix(secondFix)

        assertEquals(WalkPhase.RECORDING, session.state.value.phase)
        assertEquals(listOf(firstFix.point, secondFix.point), session.state.value.points)
        session.onAccessChanged(LocationAccess.APPROXIMATE)
        assertEquals(WalkPhase.INTERRUPTED, session.state.value.phase)
        assertFalse(session.resume(LocationAccess.APPROXIMATE))
    }

    private val firstFix = Fix(LatLngPoint(35.0, -80.0), 5f, 1_000L)
    private val secondFix = Fix(LatLngPoint(35.001, -80.0), 5f, 2_000L)

    private class TestWalkStore : WalkStore {
        private val points = mutableListOf<LatLngPoint>()
        override fun append(point: LatLngPoint) { points.add(point) }
        override fun load(): List<LatLngPoint> = points.toList()
        override fun clear() = points.clear()
    }
}
