package com.myai.app.feature.memory

import com.myai.app.core.data.MemoryRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryRulesTest {
    @Test fun saveRequiresNonBlankText() {
        assertFalse(MemoryRules.canSave("   ", 0))
        assertTrue(MemoryRules.canSave("A memory", 0))
    }

    @Test fun saveStopsAtRecordLimit() {
        assertTrue(MemoryRules.canSave("One more", MemoryRules.MAX_RECORDS - 1))
        assertFalse(MemoryRules.canSave("Too many", MemoryRules.MAX_RECORDS))
        assertFalse(MemoryRules.canSave("Too many", MemoryRules.MAX_RECORDS + 1))
    }

    @Test fun onlyTheThreeExistingCategoriesAreAccepted() {
        assertTrue(MemoryRules.isValidCategory("Fact"))
        assertTrue(MemoryRules.isValidCategory("Experience"))
        assertTrue(MemoryRules.isValidCategory("Imagination"))
        assertFalse(MemoryRules.isValidCategory("Fiction"))
        assertFalse(MemoryRules.isValidCategory("fact"))
    }

    @Test fun searchMatchesTextOrCategoryWithoutCaseSensitivity() {
        assertTrue(MemoryRules.matchesSearch("Fact", "My favourite place", "FAVOURITE"))
        assertTrue(MemoryRules.matchesSearch("Experience", "A day out", "experience"))
        assertFalse(MemoryRules.matchesSearch("Fact", "A day out", "imagination"))
    }

    @Test fun blankSearchShowsEveryRecord() {
        assertTrue(MemoryRules.matchesSearch("Fact", "Any text", ""))
        assertTrue(MemoryRules.matchesSearch("Fact", "Any text", "   "))
    }

    @Test fun matchingIndicesDistinguishIdenticalRecords() {
        val duplicate = MemoryRecord("Fact", "Same content", 10L)
        val records = listOf(
            duplicate,
            MemoryRecord("Experience", "Different content", 20L),
            duplicate.copy()
        )

        assertEquals(listOf(0, 2), MemoryRules.matchingRecordIndices(records, "same"))
    }
}
