package com.jeysi.pulse.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun `numeric semantic version comparison handles multi-digit minor versions`() {
        assertTrue(UpdateChecker.isVersionNewer("4.10", "4.9"))
        assertTrue(UpdateChecker.isVersionNewer("v4.10", "4.9"))
        assertTrue(UpdateChecker.isVersionNewer("4.6.1", "4.6"))
        assertTrue(UpdateChecker.isVersionNewer("5.0", "4.99"))

        assertFalse(UpdateChecker.isVersionNewer("4.6", "4.6"))
        assertFalse(UpdateChecker.isVersionNewer("4.5", "4.6"))
        assertFalse(UpdateChecker.isVersionNewer("4.9", "4.10"))
        assertFalse(UpdateChecker.isVersionNewer("", "4.6"))
    }
}
