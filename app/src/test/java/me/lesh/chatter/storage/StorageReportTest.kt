package me.lesh.chatter.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StorageReportTest {
    private val report = StorageReport(
        images = 100, emoteLists = 20, botCommands = 3, sevenTvNames = 2,
        saved = 50, logs = 15, savedMessages = 5, whispers = 10, recentUploads = 4, app = 1_000,
    )

    @Test
    fun `counts the log, the saved messages, the whispers and the uploads once`() {
        assertEquals(16L, report.otherSaved)
        assertEquals(1_175L, report.total)
    }

    @Test
    fun `has no total where Android did not say`() {
        assertNull(report.copy(saved = null).total)
        assertNull(report.copy(app = null).total)
    }

    @Test
    fun `never goes below nothing while the log grows`() = assertEquals(0L, report.copy(saved = 10).otherSaved)
}
