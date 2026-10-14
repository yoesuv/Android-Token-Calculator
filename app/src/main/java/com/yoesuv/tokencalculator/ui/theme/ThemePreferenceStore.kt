package com.yoesuv.tokencalculator.ui.theme

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themePreferences by preferencesDataStore(name = "theme_preferences")

object ThemePreferenceStore {
    private val darkThemeKey = booleanPreferencesKey("dark_theme")

    fun darkTheme(context: Context): Flow<Boolean?> =
        context.themePreferences.data.map { preferences -> preferences[darkThemeKey] }

    suspend fun setDarkTheme(context: Context, darkTheme: Boolean) {
        context.themePreferences.edit { preferences -> preferences[darkThemeKey] = darkTheme }
    }
}
