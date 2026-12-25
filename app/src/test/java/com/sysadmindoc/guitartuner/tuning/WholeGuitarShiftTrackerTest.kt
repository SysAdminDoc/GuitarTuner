package com.sysadmindoc.guitartuner.tuning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WholeGuitarShiftTrackerTest {

    @Test
    fun threeDifferentStringsTheSameWholeSemitonesOffMeanTheGuitarIsShifted() {
        val tracker = WholeGuitarShiftTracker()

        // A guitar tuned a fourth low: every string reads 500 cents flat of its target.
        assertNull(tracker.offer(6, -498.0))
        assertNull(tracker.offer(6, -503.0))
        assertNull(tracker.offer(5, -501.0))
        assertEquals(-5, tracker.offer(4, -497.0))

        // A string brought back to pitch means the guitar isn't shifted after all.
        assertNull(tracker.offer(3, 2.0))
        assertNull(tracker.offer(2, 101.0))
        assertNull(tracker.offer(1, 99.0))
        assertEquals(1, tracker.offer(6, 100.0))
    }
}
