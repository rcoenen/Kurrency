package com.kurrency.app

import com.kurrency.app.update.UpdateChecker
import com.kurrency.app.update.UpdateStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun semverComparisonAndNormalization() {
        assertEquals("1.1.0", UpdateChecker.normalize("v1.1.0"))
        assertEquals("1.1.0", UpdateChecker.normalize("V1.1.0"))
        assertTrue(UpdateChecker.compare("1.2.0", "1.1.0") > 0)
        assertTrue(UpdateChecker.compare("1.1.1", "1.1.0") > 0)
        assertEquals(0, UpdateChecker.compare("v1.1.0", "1.1.0"))
        assertTrue(UpdateChecker.compare("1.1.0", "1.1.0-rc1") > 0)
        assertTrue(UpdateChecker.compare("1.0.0", "1.1.0") < 0)
    }

    @Test
    fun interpretGitHubReleaseJson() {
        val body = """{"tag_name":"v1.2.0","html_url":"https://github.com/rcoenen/Kurrency/releases/tag/v1.2.0"}"""
        val available = UpdateChecker.interpret(200, body, "1.1.0")
        assertEquals(
            UpdateStatus.Available("1.2.0", "https://github.com/rcoenen/Kurrency/releases/tag/v1.2.0"),
            available
        )

        val current = UpdateChecker.interpret(200, body, "1.2.0")
        assertEquals(UpdateStatus.Current("1.2.0"), current)

        val failed = UpdateChecker.interpret(500, "", "1.1.0")
        assertTrue(failed is UpdateStatus.Unknown)
    }

    @Test
    fun dismissHidesOnlyDismissedVersion() {
        val v12 = UpdateStatus.Available("1.2.0", "https://example.com/1.2.0")
        val v13 = UpdateStatus.Available("1.3.0", "https://example.com/1.3.0")
        assertNull(UpdateChecker.visibleBanner(v12, "1.2.0"))
        assertEquals(v13, UpdateChecker.visibleBanner(v13, "1.2.0"))
    }
}
