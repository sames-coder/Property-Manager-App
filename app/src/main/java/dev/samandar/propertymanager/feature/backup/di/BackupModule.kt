package dev.samandar.propertymanager.feature.backup.di

import android.content.Context
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.samandar.propertymanager.feature.backup.data.repository.BackupRepositoryImpl
import dev.samandar.propertymanager.feature.backup.data.worker.BackupScheduler
import dev.samandar.propertymanager.feature.backup.domain.repository.BackupRepository
import javax.inject.Singleton

// 1. Interface bog'lash uchun modul (Binds)
@Module
@InstallIn(SingletonComponent::class)
abstract class BackupBindsModule {
    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository
}

// 2. Obyekt yaratish uchun modul (Provides)
@Module
@InstallIn(SingletonComponent::class)
object BackupProvidersModule {

    @Provides
    @Singleton
    fun provideCredential(@ApplicationContext context: Context): GoogleAccountCredential {
        return GoogleAccountCredential.usingOAuth2(
            context,
            listOf(DriveScopes.DRIVE_FILE)
        )
    }

    @Provides
    @Singleton
    fun provideDriveService(credential: GoogleAccountCredential): Drive {
        return Drive.Builder(
            NetHttpTransport(),
            GsonFactory(),
            credential
        ).setApplicationName("PropertyManager").build()
    }


    @Provides
    @Singleton
    fun provideBackupScheduler(@ApplicationContext context: Context): BackupScheduler {
        return BackupScheduler(context)
    }
}