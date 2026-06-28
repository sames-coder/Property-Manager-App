package dev.samandar.propertymanager.util

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.samandar.propertymanager.ui.settings.screen.dataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

object LanguageManager {

    val LANGUAGE_KEY = stringPreferencesKey("app_language")
    val FIRST_LAUNCH_KEY = booleanPreferencesKey("first_launch_done")

    fun getLanguageFlow(context: Context): Flow<String> =
        context.dataStore.data.map { it[LANGUAGE_KEY] ?: "uz" }

    fun getFirstLaunchFlow(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[FIRST_LAUNCH_KEY] ?: false }

    suspend fun setLanguage(context: Context, langCode: String) {
        // ✅ edit{} tugaguncha KUTADI — shundan keyin onDone() chaqiriladi
        context.dataStore.edit {
            it[LANGUAGE_KEY] = langCode
            it[FIRST_LAUNCH_KEY] = true
        }
        // edit{} bu yerga kelganda DataStore ga 100% yozilgan
    }

    fun applyLanguage(context: Context, langCode: String): Context {
        val locale = Locale(langCode)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
}