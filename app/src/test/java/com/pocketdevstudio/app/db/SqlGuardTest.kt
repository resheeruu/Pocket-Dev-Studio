package com.pocketdevstudio.app.db

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SqlGuardTest {

    @Test
    fun `read queries pass validation`() {
        assertNull(SqlGuard.validateRead("SELECT * FROM users LIMIT 10"))
        assertNull(SqlGuard.validateRead("WITH t AS (SELECT 1) SELECT * FROM t"))
        assertNull(SqlGuard.validateRead("PRAGMA table_info(users)"))
    }

    @Test
    fun `writes pass only guarded statement checks`() {
        assertNull(SqlGuard.validateWrite("UPDATE users SET name = 'x' WHERE id = 1"))
        assertNull(SqlGuard.validateWrite("DELETE FROM users WHERE id = 1"))
        assertNull(SqlGuard.validateWrite("INSERT INTO users (id) VALUES (1)"))
    }

    @Test
    fun `write on select is rejected`() {
        val reason = SqlGuard.validateWrite("SELECT * FROM users")
        assertEquals("Writes allow INSERT / UPDATE / DELETE / CREATE / DROP / ALTER", reason)
    }

    @Test
    fun `multiple statements are rejected`() {
        assertEquals("One statement at a time", SqlGuard.validateRead("SELECT 1; SELECT 2"))
        assertEquals("One statement at a time", SqlGuard.validateWrite("UPDATE a SET b = 1; DELETE FROM b"))
    }

    @Test
    fun `invalid table names rejected`() {
        assertEquals("Invalid table name: bad-name", SqlGuard.validateTable("bad-name"))
        assertNull(SqlGuard.validateTable("users"))
    }
}
