package com.pocketdevstudio.app.git

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TreePathsTest {

    @Test
    fun `primary storage maps to emulated 0`() {
        assertEquals(
            "/storage/emulated/0/Projects/foo",
            TreePaths.documentIdToPath("primary:Projects/foo")
        )
        assertEquals("/storage/emulated/0", TreePaths.documentIdToPath("primary:"))
    }

    @Test
    fun `sd card ids map to storage volume`() {
        assertEquals(
            "/storage/1A2B-3C4D/proj",
            TreePaths.documentIdToPath("1A2B-3C4D:proj")
        )
    }

    @Test
    fun `raw absolute paths pass through`() {
        assertEquals("/data/local/tmp", TreePaths.documentIdToPath("/data/local/tmp"))
    }

    @Test
    fun `cloud and unknown providers return null`() {
        assertNull(TreePaths.documentIdToPath("cloud:Documents/report.docx"))
        assertNull(TreePaths.documentIdToPath("no-colon-here"))
        assertNull(TreePaths.documentIdToPath(""))
    }
}
