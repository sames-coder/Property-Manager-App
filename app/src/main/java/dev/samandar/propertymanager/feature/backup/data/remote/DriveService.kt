package dev.samandar.propertymanager.feature.backup.data.remote

import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.InputStreamContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.model.File as DriveFile
import java.io.File as JavaFile
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DriveService @Inject constructor(private val credential: GoogleAccountCredential) {

    private val backupFileName = "property_manager_backup.zip"

    /**
     * Drive instansiyasini har safar lazim bo'lganda yaratish.
     * Credential o'zgarganda (login/logout) yangi Drive instance olish uchun.
     */
    private fun buildDrive(): Drive = Drive.Builder(
        NetHttpTransport(),
        GsonFactory.getDefaultInstance(),
        credential
    ).setApplicationName("PropertyManager").build()

    fun findBackupFileId(): String? {
        val query = "name = '$backupFileName' and trashed = false"
        return buildDrive().files().list()
            .setQ(query)
            .setSpaces("drive")
            .setFields("files(id, name)")
            .execute()
            .files
            .firstOrNull()?.id
    }

    /**
     * Muammo: uploadBackup(file: File) — bu yerda File noaniq edi.
     * Yechim: JavaFile deb aniq belgilaymiz.
     * InputStreamContent uchun java.io.File.inputStream() kerak —
     * kotlin.io.inputStream emas (u ByteArray uchun).
     */
    fun uploadBackup(javaFile: JavaFile, existingFileId: String?) {
        val fileMetadata = DriveFile().setName(backupFileName)

        // java.io.File.inputStream() — bu java.io.FileInputStream qaytaradi
        val mediaContent = InputStreamContent(
            "application/zip",
            javaFile.inputStream().buffered()
        )

        val drive = buildDrive()
        if (existingFileId != null) {
            drive.files()
                .update(existingFileId, fileMetadata, mediaContent)
                .setFields("id")
                .execute()
        } else {
            drive.files()
                .create(fileMetadata, mediaContent)
                .setFields("id")
                .execute()
        }
    }

    fun downloadBackup(fileId: String, outputStream: OutputStream) {
        buildDrive().files().get(fileId)
            .executeMediaAndDownloadTo(outputStream)
    }
}