package com.example.dam_t2ep.ui.screens.delivery

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The fifteen-second ceiling is a business rule, so it is tested as one instead of
 * being inferred from the auto-stop timer. Both recording paths call
 * [isWithinVideoLimit] on the duration measured from the finished file.
 */
class VideoDurationLimitTest {

    @Test
    fun `a file with no duration is never usable evidence`() {
        assertFalse(isWithinVideoLimit(0L))
        assertFalse(isWithinVideoLimit(-1L))
    }

    @Test
    fun `short recordings are accepted`() {
        assertTrue(isWithinVideoLimit(1L))
        assertTrue(isWithinVideoLimit(14_500L))
        assertTrue(isWithinVideoLimit(14_999L))
    }

    @Test
    fun `exactly fifteen seconds is inside the limit`() {
        assertTrue(isWithinVideoLimit(MAX_VIDEO_DURATION_MS))
    }

    @Test
    fun `a recording over fifteen seconds is refused`() {
        assertFalse(isWithinVideoLimit(15_001L))
        assertFalse(isWithinVideoLimit(15_200L))
    }
}
