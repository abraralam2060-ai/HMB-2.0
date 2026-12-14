package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupFileInfo(
  val file: File,
  val fileName: String,
  val sizeBytes: Long,
  val modifiedMillis: Long
)

class BackupManager(private val context: Context) {
  private val backupDir: File
    get() = File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }

  private val dbFile: File
    get() = context.getDatabasePath(AppDatabase.DB_NAME)

  fun listBackups(): List<BackupFileInfo> {
    return backupDir.listFiles()
      ?.filter { it.isFile && it.name.endsWith(".db") }
      ?.sortedByDescending { it.lastModified() }
      ?.map {
        BackupFileInfo(
          file = it,
          fileName = it.name,
          sizeBytes = it.length(),
          modifiedMillis = it.lastModified()
        )
      } ?: emptyList()
  }

  suspend fun createBackup(prefix: String = "manual"): BackupFileInfo? = withContext(Dispatchers.IO) {
    if (!dbFile.exists()) return@withContext null
    // Ensure all pending SQLite writes are flushed
    val db = AppDatabase.getInstance(context)
    db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()

    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val outFile = File(backupDir, "hmb_${prefix}_$stamp.db")
    dbFile.copyTo(outFile, overwrite = true)

    pruneDailyBackups()

    BackupFileInfo(
      file = outFile,
      fileName = outFile.name,
      sizeBytes = outFile.length(),
      modifiedMillis = outFile.lastModified()
    )
  }

  private fun pruneDailyBackups() {
    val autoFiles = backupDir.listFiles()
      ?.filter { it.isFile && it.name.startsWith("hmb_daily_") && it.name.endsWith(".db") }
      ?.sortedByDescending { it.lastModified() }
      ?: return
    if (autoFiles.size > 30) {
      autoFiles.drop(30).forEach { it.delete() }
    }
  }

  suspend fun exportBackupToUri(sourceFile: File, targetUri: Uri): Boolean = withContext(Dispatchers.IO) {
    try {
      context.contentResolver.openOutputStream(targetUri)?.use { out ->
        sourceFile.inputStream().use { input ->
          input.copyTo(out)
        }
      }
      true
    } catch (_: Exception) {
      false
    }
  }

  suspend fun exportCurrentDatabaseToUri(targetUri: Uri): Boolean = withContext(Dispatchers.IO) {
    val info = createBackup("export") ?: return@withContext false
    exportBackupToUri(info.file, targetUri)
  }

  suspend fun restoreFromFile(backupFile: File): Result<Unit> = withContext(Dispatchers.IO) {
    try {
      if (!backupFile.exists() || backupFile.length() < 100) {
        return@withContext Result.failure(IllegalArgumentException("Invalid or empty backup file."))
      }
      // Verify SQLite magic header
      val header = ByteArray(16)
      backupFile.inputStream().use { it.read(header) }
      val headerStr = String(header, Charsets.US_ASCII)
      if (!headerStr.startsWith("SQLite format 3")) {
        return@withContext Result.failure(IllegalArgumentException("File is not a genuine Handle My Business SQLite backup."))
      }

      // Take a safety backup of current data first (per Manual Section 21)
      createBackup("pre_restore_safety")

      AppDatabase.closeForRestore()
      backupFile.copyTo(dbFile, overwrite = true)
      File("${dbFile.absolutePath}-wal").delete()
      File("${dbFile.absolutePath}-shm").delete()
      AppDatabase.getInstance(context)
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun restoreFromUri(sourceUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
    try {
      val tempFile = File(context.cacheDir, "restore_candidate_${System.currentTimeMillis()}.db")
      context.contentResolver.openInputStream(sourceUri)?.use { input ->
        tempFile.outputStream().use { out -> input.copyTo(out) }
      } ?: return@withContext Result.failure(IllegalArgumentException("Could not open selected backup file."))

      val result = restoreFromFile(tempFile)
      tempFile.delete()
      result
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
