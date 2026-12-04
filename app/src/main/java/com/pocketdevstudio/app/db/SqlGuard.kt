package com.pocketdevstudio.app.db

/**
 * SQL safety for the database viewer (Phase 7, task 9). Pure Kotlin
 * so it is unit-testable on the JVM; [DbService] enforces the results
 * before any statement reaches SQLite.
 *
 * shortcut: semicolons inside string literals are rejected as
 * multi-statement; upgrade to a real tokenizer if literal semicolons
 * matter to users.
 */
object SqlGuard {

    private val readOnlyStart = Regex("(?is)^\\s*(select|with|pragma|explain)\\b")
    private val writeStart = Regex("(?is)^\\s*(insert|update|delete|create|drop|alter)\\b")
    private val identifier = Regex("^[A-Za-z_][A-Za-z0-9_]*$")

    fun isSingleStatement(sql: String): Boolean {
        val body = sql.trim().removeSuffix(";").trim()
        return !body.contains(';')
    }

    fun isReadOnly(sql: String): Boolean = readOnlyStart.containsMatchIn(sql)

    /** null when usable as a table/alias identifier. */
    fun validateTable(name: String): String? =
        if (identifier.matches(name)) null else "Invalid table name: $name"

    /** null when the read query may run. */
    fun validateRead(sql: String): String? {
        if (sql.isBlank()) return "Query is empty"
        if (!isSingleStatement(sql)) return "One statement at a time"
        if (!isReadOnly(sql)) return "Read queries only (SELECT / WITH / PRAGMA / EXPLAIN)"
        return null
    }

    /** null when the write may run — the UI still confirms first. */
    fun validateWrite(sql: String): String? {
        if (sql.isBlank()) return "Statement is empty"
        if (!isSingleStatement(sql)) return "One statement at a time"
        if (!writeStart.containsMatchIn(sql)) {
            return "Writes allow INSERT / UPDATE / DELETE / CREATE / DROP / ALTER"
        }
        return null
    }
}
