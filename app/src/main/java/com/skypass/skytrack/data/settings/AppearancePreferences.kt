package com.skypass.skytrack.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Light, dark, or follow the phone (the default) */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

// Its own file, apart from the session, so the choice survives sign-out and applies on the sign-in screen too
private val Context.appearanceDataStore by preferencesDataStore(name = "skytrack_appearance")

/** The Profile "Appearance" setting */
@Singleton
class AppearancePreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val key = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = context.appearanceDataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { prefs -> prefs[key]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.appearanceDataStore.edit { it[key] = mode.name }
    }
}
