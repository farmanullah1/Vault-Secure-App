package com.example.data.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

/**
 * Database Guard conforming to Master Spec 04 §X-G.
 * - Backs up database before migrations (keeps rolling window of 3 backups)
 * - Runs PRAGMA integrity_check to detect corruption early
 * - Provides clean restore by replacing DB and purging WAL/SHM companion files
 */
class DbGuard(
    private val context: Context,
    private val dbName: String = "sim_vault_database.db"
) {

    fun backupBeforeMigration(): Result<Unit> = runCatching {
        val src = context.getDatabasePath(dbName)
        if (!src.exists()) return@runCatching
        val dir = File(context.filesDir, "db_backups").apply { if (!exists()) mkdirs() }
        val backupFile = File(dir, "${System.currentTimeMillis()}.db")
        src.copyTo(backupFile, overwrite = true)

        // Keep at most 3 backups
        dir.listFiles()
            ?.filter { it.extension == "db" }
            ?.sortedByDescending { it.name }
            ?.drop(3)
            ?.forEach { it.delete() }
    }

    fun integrityOk(db: SupportSQLiteDatabase): Boolean = runCatching {
        db.query("PRAGMA integrity_check").use { cursor ->
            cursor.moveToFirst() && cursor.getString(0).equals("ok", ignoreCase = true)
        }
    }.getOrDefault(false)

    fun backups(): List<File> {
        val dir = File(context.filesDir, "db_backups")
        if (!dir.exists()) return emptyList()
        return dir.listFiles()
            ?.filter { it.extension == "db" }
            ?.sortedByDescending { it.name }
            ?.toList()
            .orEmpty()
    }

    fun restore(file: File): Boolean = runCatching {
        if (!file.exists()) return false
        val dst = context.getDatabasePath(dbName)
        listOf("", "-wal", "-shm").forEach { suffix ->
            val companion = File(dst.path + suffix)
            if (companion.exists()) companion.delete()
        }
        file.copyTo(dst, overwrite = true)
        true
    }.getOrDefault(false)
}
