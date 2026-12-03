package com.pocketdevstudio.app.db

import android.database.sqlite.SQLiteDatabase
import java.io.File

data class TableData(
    val columns: List<String>,
    val rows: List<List<String>>
)

class DbException(message: String) : Exception(message)

/**
 * SQLite viewer/editor (Phase 7, task 9). Reads open read-only;
 * writes go through a separate writable handle inside one
 * transaction. Every identifier passes [SqlGuard] first — table names
 * never reach string interpolation unvalidated.
 */
object DbService {

    private const val MAX_ROWS = 100

    fun isDatabaseFile(file: File): Boolean =
        file.isFile && file.extension.lowercase() in setOf("db", "sqlite", "sqlite3")

    fun listDatabaseFiles(root: File): List<File> =
        root.walkTopDown()
            .maxDepth(4)
            .onEnter { it.name != ".git" && !it.name.startsWith('.') }
            .filter { isDatabaseFile(it) }
            .sortedBy { it.path.lowercase() }
            .toList()

    fun openReadOnly(path: File): SQLiteDatabase =
        SQLiteDatabase.openDatabase(
            path.absolutePath, null, SQLiteDatabase.OPEN_READONLY
        )

    fun listTables(path: File): List<String> {
        openReadOnly(path).use { db ->
            val out = mutableListOf<String>()
            db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' " +
                    "AND name NOT LIKE 'sqlite_%' ORDER BY name",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) out += cursor.getString(0)
            }
            return out
        }
    }

    fun preview(path: File, table: String): TableData {
        SqlGuard.validateTable(table)?.let { throw DbException(it) }
        openReadOnly(path).use { db ->
            db.rawQuery("SELECT * FROM \"$table\" LIMIT $MAX_ROWS", null).use { cursor ->
                val columns = (0 until cursor.columnCount).map { cursor.getColumnName(it) }
                val rows = buildList {
                    while (cursor.moveToNext()) {
                        add((0 until cursor.columnCount).map { i ->
                            if (cursor.isNull(i)) "NULL" else cursor.getString(i) ?: ""
                        })
                    }
                }
                return TableData(columns, rows)
            }
        }
    }

    /** Runs one guarded write statement; UI confirms before calling. */
    fun executeWrite(path: File, sql: String) {
        SqlGuard.validateWrite(sql)?.let { throw DbException(it) }
        SQLiteDatabase.openDatabase(
            path.absolutePath, null, SQLiteDatabase.OPEN_READWRITE
        ).use { db ->
            db.beginTransaction()
            try {
                db.execSQL(sql)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }
}
