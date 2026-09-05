package dev.samandar.propertymanager.viewmodel.contract

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.samandar.propertymanager.ui.settings.screen.SettingsViewModel
import dev.samandar.propertymanager.ui.settings.screen.dataStore // Context.dataStore extension shu faylda e'lon qilingan
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

data class FineSettings(
    val isEnabled: Boolean,
    val dailyAmount: Double,
)

/**
 * Settings ekranidagi "Jarima" bloki bilan bitta manbadan (DataStore) o'qiydi.
 * Key'lar SettingsViewModel ichida turadi (internal companion object) —
 * shu bir modul ichida bo'lgani uchun to'g'ridan-to'g'ri shu yerdan ishlatiladi,
 * alohida key fayl yaratilmaydi (dublikat bo'lmasin).
 *
 * PaymentViewModel shu repository orqali "hozir jarima yoqilganmi, kunlik summa qancha" bilib oladi.
 */
@Singleton
class FineSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun getFineSettings(): FineSettings {
        val prefs = context.dataStore.data.first()
        return FineSettings(
            isEnabled = prefs[SettingsViewModel.FINE_ENABLED_KEY] ?: false,
            dailyAmount = prefs[SettingsViewModel.FINE_AMOUNT_KEY] ?: 0.0,
        )
    }
}