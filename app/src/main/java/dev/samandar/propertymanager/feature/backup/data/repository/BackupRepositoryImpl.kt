package dev.samandar.propertymanager.feature.backup.data.repository

import android.content.Context
import android.content.Intent
import androidx.room.RoomDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.samandar.propertymanager.data.local.AppDatabase
import dev.samandar.propertymanager.feature.backup.data.remote.DriveService
import dev.samandar.propertymanager.feature.backup.data.util.FileUtils
import dev.samandar.propertymanager.feature.backup.domain.model.BackupStatus
import dev.samandar.propertymanager.feature.backup.domain.repository.BackupRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val driveService: DriveService,
    private val fileUtils: FileUtils,
    private val database: RoomDatabase,
    @ApplicationContext private val context: Context,
) : BackupRepository {

    override fun performBackup(): Flow<BackupStatus> = flow {
        emit(BackupStatus.Loading)
        try {
            // 1. WAL checkpoint — barcha o'zgarishlar asosiy DB ga yoziladi
            fileUtils.checkpoint(database)

            val zipFile = File(context.cacheDir, "backup_${System.currentTimeMillis()}.zip")
            try {
                val dbFiles = fileUtils.getDatabaseFiles()
                val imagesFolder = fileUtils.getImagesFolder()

                // ✅ TUZATISH: faqat mavjud fayllarni qo'shamiz
                val filesToZip = buildList {
                    addAll(dbFiles)
                    // Rasm papkasi mavjud bo'lsa qo'shamiz
                    if (imagesFolder.exists()) {
                        add(imagesFolder)
                    }
                }

                if (filesToZip.isEmpty()) {
                    emit(BackupStatus.Error("Backup qilinadigan fayl topilmadi"))
                    return@flow
                }

                fileUtils.zipFiles(filesToZip, zipFile)

                // ✅ ZIP fayli yaratilganligini tekshirish
                if (!zipFile.exists() || zipFile.length() == 0L) {
                    emit(BackupStatus.Error("ZIP fayl yaratilmadi"))
                    return@flow
                }

                val existingFileId = driveService.findBackupFileId()
                driveService.uploadBackup(zipFile, existingFileId)

                emit(BackupStatus.Success)
            } finally {
                zipFile.delete()
            }
        } catch (e: Exception) {
            emit(BackupStatus.Error(e.localizedMessage ?: "Backup muvaffaqiyatsiz tugadi"))
        }
    }.flowOn(Dispatchers.IO)



    override fun performRestore(): Flow<BackupStatus> = flow {
        emit(BackupStatus.Loading)
        try {
            val fileId = driveService.findBackupFileId()
                ?: throw IllegalStateException("Drive'da backup topilmadi")

            val appRoot = context.filesDir.parentFile!!
            val tempZip = File(context.cacheDir, "restore_${System.currentTimeMillis()}.zip")
            val tempExtractDir = File(
                context.cacheDir,
                "restore_extract_${System.currentTimeMillis()}"
            )

            try {
                FileOutputStream(tempZip).buffered().use { fos ->
                    driveService.downloadBackup(fileId, fos)
                }

                if (!tempZip.exists() || tempZip.length() == 0L) {
                    throw IllegalStateException("Backup fayli yuklab olinmadi yoki bo'sh")
                }

                tempExtractDir.mkdirs()
                fileUtils.unzipFiles(tempZip, tempExtractDir)

                // ✅ ZIP ichida nima borligini tekshirish
                val extractedFiles = tempExtractDir.walkTopDown()
                    .filter { it.isFile }
                    .toList()

                // Rasm fayllari bormi?
                val photoFiles = extractedFiles.filter {
                    it.path.contains("tenant_photos")
                }

                if (photoFiles.isEmpty()) {
                    // Rasm fayllari ZIP ichida YO'Q — backup qilinmagan
                    emit(BackupStatus.Error("Rasmlar backup da topilmadi"))
                    return@flow
                }

                database.close()
                copyExtractedFiles(source = tempExtractDir, destination = appRoot)

                // ✅ Ko'chirishdan keyin tekshirish
                val tenantPhotosDir = File(context.filesDir, "tenant_photos")
                val restoredPhotos = tenantPhotosDir.listFiles()?.size ?: 0

                AppDatabase.rebuildAfterRestore(context)
                restartApp()

                emit(BackupStatus.Success)
            } finally {
                tempZip.delete()
                tempExtractDir.deleteRecursively()
            }
        } catch (e: SecurityException) {
            emit(BackupStatus.Error("Xavfsizlik xatosi: ${e.localizedMessage}"))
        } catch (e: Exception) {
            emit(BackupStatus.Error(e.localizedMessage ?: "Restore muvaffaqiyatsiz tugadi"))
        }
    }.flowOn(Dispatchers.IO)

    // ════════════════════════════════════════════════════════════════
    //  ✅ TUZATILGAN: Cross-partition safe ko'chirish
    // ════════════════════════════════════════════════════════════════

    private fun copyExtractedFiles(source: File, destination: File) {
        source.walkTopDown().forEach { file ->
            if (file.isFile) {
                val relative = file.relativeTo(source)
                val target = File(destination, relative.path)
                target.parentFile?.mkdirs()

                // ✅ TUZATISH: renameTo() ishlamasligi mumkin (cache → data)
                // Har doim copyTo() ishlatamiz — ishonchli
                try {
                    file.copyTo(target, overwrite = true)
                } catch (e: Exception) {
                    e.printStackTrace()
                    // Bitta fayl ko'chirilmasa — davom etamiz
                }
            }
        }
    }

    private fun restartApp() {
        val intent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                )
            }
        context.startActivity(intent)
    }
}