package com.myai.app.core.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Test

class MemoryDiagnosticsTest {
    @Test
    fun validMemoryJsonReportsRecordCount() {
        assertEquals(
            "2 local records",
            memoryRecordCountLabel("""[{"type":"Fact"},{"type":"Experience"}]""")
        )
    }

    @Test
    fun emptyMemoryJsonReportsZeroRecords() {
        assertEquals("0 local records", memoryRecordCountLabel("[]"))
    }

    @Test
    fun malformedMemoryJsonIsNotReportedAsAnEmptyStore() {
        assertEquals(
            "Unavailable — stored data is unreadable",
            memoryRecordCountLabel("""[{"type":"Fact","text":""")
        )
    }
}
