package com.pocketdevstudio.app.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PathPolicyTest {

    @Test
    fun `allows executables under termux prefix`() {
        assertTrue(PathPolicy.isAllowed("/data/data/com.termux/files/usr/bin/sh"))
        assertTrue(PathPolicy.isAllowed("\$PREFIX/bin/python"))
    }

    @Test
    fun `allows termux home paths`() {
        assertTrue(PathPolicy.isAllowed("/data/data/com.termux/files/home/run.sh"))
        assertTrue(PathPolicy.isAllowed("~/bin/tool"))
    }

    @Test
    fun `rejects paths outside termux`() {
        assertFalse(PathPolicy.isAllowed("/system/bin/sh"))
        assertFalse(PathPolicy.isAllowed("/sdcard/evil.sh"))
        assertFalse(PathPolicy.isAllowed("/data/data/com.other/files/usr/bin/x"))
    }

    @Test
    fun `rejects blank path`() {
        assertFalse(PathPolicy.isAllowed(""))
        assertFalse(PathPolicy.isAllowed("   "))
    }

    @Test
    fun `rejects traversal and null byte`() {
        assertFalse(PathPolicy.isAllowed("\$PREFIX/../../evil"))
        assertFalse(PathPolicy.isAllowed("/data/data/com.termux/files/usr/bin/../.."))
        assertFalse(PathPolicy.isAllowed("/data/data/com.termux/files/usr/bin/a\u0000b"))
    }

    @Test
    fun `rejects relative executables`() {
        assertFalse(PathPolicy.isAllowed("sh"))
        assertFalse(PathPolicy.isAllowed("bin/sh"))
    }
}
