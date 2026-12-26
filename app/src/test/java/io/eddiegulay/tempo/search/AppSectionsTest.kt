package io.eddiegulay.tempo.search

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSectionsTest {
    private fun sections(vararg labels: String) =
        appSections(labels.sortedBy { it.lowercase() }) { it }

    @Test
    fun `letters get one run each and case does not split them`() {
        assertEquals(
            listOf(listOf("Calendar", "camera"), listOf("Drive")),
            sections("Drive", "camera", "Calendar"),
        )
    }

    @Test
    fun `digits and symbols share the first run and other scripts the last`() {
        assertEquals(
            listOf(listOf("+Plus", "1Password", "_x"), listOf("Zoom"), listOf("Édith", "電話")),
            sections("Zoom", "電話", "_x", "1Password", "Édith", "+Plus"),
        )
    }

    @Test
    fun `nothing in gives nothing out`() {
        assertEquals(emptyList<List<String>>(), sections())
    }
}
