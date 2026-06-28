package dev.samandar.propertymanager.feature.backup.data.util

import android.content.Context
import android.database.Cursor
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FileUtils @Inject constructor(@ApplicationContext private val context: Context) {

    private val dbName = "property_manager_db"

    fun checkpoint(db: RoomDatabase) {
        val sqLiteDb: SupportSQLiteDatabase = db.openHelper.writableDatabase
        val cursor: Cursor = sqLiteDb.query("PRAGMA wal_checkpoint(FULL)", emptyArray())
        try {
            cursor.moveToFirst()
        } finally {
            cursor.close()
        }
    }

    fun getDatabaseFiles(): List<File> {
        val dbFile = context.getDatabasePath(dbName)
        return listOf(
            dbFile,
            File("${dbFile.path}-wal"),
            File("${dbFile.path}-shm")
        ).filter { it.exists() }
    }

    fun getImagesFolder(): File = File(context.filesDir, "tenant_photos")

    // ════════════════════════════════════════════════════════════════
    //  ✅ ZIP - TO'LIQ TUZATILGAN
    // ════════════════════════════════════════════════════════════════

    fun zipFiles(filesToZip: List<File>, zipFile: File) {
        val appRoot = context.filesDir.parentFile!!

        ZipOutputStream(FileOutputStream(zipFile).buffered()).use { zos ->
            filesToZip.forEach { file ->
                when {
                    // ✅ TUZATISH 1: Papka mavjud va ichida fayl bor
                    file.isDirectory && file.exists() -> {
                        file.walkTopDown()
                            .filter { it.isFile && it.exists() && it.length() > 0 }
                            .forEach { f ->
                                val entryName = f.relativeTo(appRoot).path
                                addFileToZip(f, entryName, zos)
                            }
                    }

                    // ✅ TUZATISH 2: Fayl mavjud va bo'sh emas
                    file.isFile && file.exists() && file.length() > 0 -> {
                        val entryName = file.relativeTo(appRoot).path
                        addFileToZip(file, entryName, zos)
                    }

                    // ✅ TUZATISH 3: Mavjud bo'lmasa — skip (xato bermaydi)
                    else -> {
                        // file yo'q yoki bo'sh — o'tkazib yuboramiz
                    }
                }
            }
        }
    }

    private fun addFileToZip(file: File, entryName: String, zos: ZipOutputStream) {
        try {
            zos.putNextEntry(ZipEntry(entryName))
            file.inputStream().buffered().use { it.copyTo(zos) }
            zos.closeEntry()
        } catch (e: Exception) {
            // Bitta fayl xato bersa — qolganlarni davom ettirish
            try { zos.closeEntry() } catch (_: Exception) {}
        }
    }

    // ════════════════════════════════════════════════════════════════
    //  ✅ UNZIP - TO'LIQ TUZATILGAN
    // ════════════════════════════════════════════════════════════════

    fun unzipFiles(zipFile: File, targetFolder: File) {
        val canonicalTarget = targetFolder.canonicalPath

        ZipInputStream(FileInputStream(zipFile).buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val newFile = File(targetFolder, entry.name)

                // ZIP Slip tekshiruvi
                if (!newFile.canonicalPath.startsWith(canonicalTarget + File.separator)) {
                    zis.closeEntry()
                    entry = zis.nextEntry
                    continue // ✅ throw emas, skip — boshqa fayllar davom etadi
                }

                if (entry.isDirectory) {
                    newFile.mkdirs()
                } else {
                    newFile.parentFile?.mkdirs()
                    // ✅ TUZATISH: always copyTo — renameTo ishlamaydi cross-partition
                    FileOutputStream(newFile).buffered().use { fos ->
                        zis.copyTo(fos)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }
}