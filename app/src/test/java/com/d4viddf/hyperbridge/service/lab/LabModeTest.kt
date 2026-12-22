package com.d4viddf.hyperbridge.service.lab

import org.junit.Assert.assertEquals
import org.junit.Test

class LabModeTest {
    @Test fun modesHaveIndependentTransportFlags() {
        assertEquals(listOf(false to false, true to false, false to true, true to true),
            LabMode.entries.map { it.live to it.focus })
    }
}
