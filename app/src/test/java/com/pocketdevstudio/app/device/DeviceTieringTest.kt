package com.pocketdevstudio.app.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceTieringTest {

    @Test
    fun `low ram devices are entry tier regardless of reported total`() {
        assertEquals(DeviceTier.ENTRY, DeviceTiering.classify(ramMb = 4_000, lowRamDevice = true))
    }

    @Test
    fun `ram boundaries pick the three tiers`() {
        assertEquals(DeviceTier.ENTRY, DeviceTiering.classify(ramMb = 2_048, lowRamDevice = false))
        assertEquals(DeviceTier.MAINSTREAM, DeviceTiering.classify(ramMb = 3_000, lowRamDevice = false))
        assertEquals(DeviceTier.MAINSTREAM, DeviceTiering.classify(ramMb = 5_600, lowRamDevice = false))
        assertEquals(DeviceTier.HIGH, DeviceTiering.classify(ramMb = 7_000, lowRamDevice = false))
        assertEquals(DeviceTier.HIGH, DeviceTiering.classify(ramMb = 12_288, lowRamDevice = false))
    }

    @Test
    fun `width classes follow the 600 and 840 dp boundaries`() {
        assertEquals(LayoutClass.COMPACT, DeviceTiering.layoutClass(320))
        assertEquals(LayoutClass.COMPACT, DeviceTiering.layoutClass(599))
        assertEquals(LayoutClass.MEDIUM, DeviceTiering.layoutClass(600))
        assertEquals(LayoutClass.MEDIUM, DeviceTiering.layoutClass(839))
        assertEquals(LayoutClass.EXPANDED, DeviceTiering.layoutClass(840))
    }

    @Test
    fun `supported sdk range starts at the manifest minimum`() {
        assertFalse(DeviceTiering.isSupported(25))
        assertTrue(DeviceTiering.isSupported(26))
        assertTrue(DeviceTiering.isSupported(34))
        assertFalse(DeviceTiering.isSupported(36))
    }
}
