package com.nsfy.app.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {
    @Test
    fun `tablet navigation rail starts at the medium breakpoint`() {
        assertFalse(isRailLayout(599))
        assertTrue(isRailLayout(600))
    }

    @Test
    fun `two pane content starts at the expanded breakpoint`() {
        assertFalse(isExpandedLayout(839))
        assertTrue(isExpandedLayout(840))
        assertTrue(isExpandedLayout(1280))
    }
}
