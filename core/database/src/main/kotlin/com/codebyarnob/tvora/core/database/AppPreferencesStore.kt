package com.codebyarnob.tvora.core.database

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.codebyarnob.tvora.core.model.AppPreferences
import com.codebyarnob.tvora.core.model.CustomLauncherTheme
import com.codebyarnob.tvora.core.model.ThemeMode
import com.codebyarnob.tvora.core.model.TvLauncherConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tvoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "tvora_settings")

@Singleton
class AppPreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val REDACT_DIAGNOSTICS = booleanPreferencesKey("redact_diagnostics")
        val CONSERVATIVE_MODE = booleanPreferencesKey("conservative_mode")
        val ADB_TIMEOUT_MS = longPreferencesKey("adb_timeout_ms")
        val LAUNCHER_CONFIG_JSON = stringPreferencesKey("launcher_config_json")
        val CUSTOM_THEMES_JSON = stringPreferencesKey("custom_themes_json")
        val PROTECTED_PACKAGES_JSON = stringPreferencesKey("protected_packages_json")
        val FAVORITE_THEMES_JSON = stringPreferencesKey("favorite_themes_json")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val preferences: Flow<AppPreferences> = context.tvoraDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        val launcherConfig = prefs[Keys.LAUNCHER_CONFIG_JSON]?.let { raw ->
            runCatching { json.decodeFromString<TvLauncherConfig>(raw).sanitized() }.getOrNull()
        } ?: TvLauncherConfig()
        val customThemes = prefs[Keys.CUSTOM_THEMES_JSON]?.let { raw ->
            runCatching {
                json.decodeFromString<List<CustomLauncherTheme>>(raw)
                    .map { it.copy(config = it.config.sanitized()) }
            }.getOrNull()
        } ?: emptyList()
        val protectedPackages = prefs[Keys.PROTECTED_PACKAGES_JSON]?.let { raw ->
            runCatching { json.decodeFromString<Set<String>>(raw) }.getOrNull()
        } ?: emptySet()
        val favoriteThemes = prefs[Keys.FAVORITE_THEMES_JSON]?.let { raw ->
            runCatching { json.decodeFromString<Set<String>>(raw) }.getOrNull()
        } ?: emptySet()
        AppPreferences(
            themeMode = theme,
            languageTag = prefs[Keys.LANGUAGE_TAG] ?: "en",
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            redactDiagnosticsByDefault = prefs[Keys.REDACT_DIAGNOSTICS] ?: true,
            conservativeMode = prefs[Keys.CONSERVATIVE_MODE] ?: true,
            adbTimeoutMs = prefs[Keys.ADB_TIMEOUT_MS] ?: 10_000L,
            launcherConfig = launcherConfig,
            customThemes = customThemes,
            protectedPackages = protectedPackages,
            favoriteLauncherThemes = favoriteThemes
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.tvoraDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguageTag(tag: String) {
        context.tvoraDataStore.edit { it[Keys.LANGUAGE_TAG] = tag }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.tvoraDataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.tvoraDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setRedactDiagnostics(redact: Boolean) {
        context.tvoraDataStore.edit { it[Keys.REDACT_DIAGNOSTICS] = redact }
    }

    suspend fun setConservativeMode(enabled: Boolean) {
        context.tvoraDataStore.edit { it[Keys.CONSERVATIVE_MODE] = enabled }
    }

    suspend fun setLauncherConfig(config: TvLauncherConfig) {
        val encoded = json.encodeToString(config.sanitized())
        context.tvoraDataStore.edit { it[Keys.LAUNCHER_CONFIG_JSON] = encoded }
    }

    suspend fun setCustomThemes(themes: List<CustomLauncherTheme>) {
        val clean = themes.take(24).map { it.copy(config = it.config.sanitized()) }
        context.tvoraDataStore.edit { it[Keys.CUSTOM_THEMES_JSON] = json.encodeToString(clean) }
    }

    suspend fun setProtectedPackages(packages: Set<String>) {
        val clean = packages.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        context.tvoraDataStore.edit { it[Keys.PROTECTED_PACKAGES_JSON] = json.encodeToString(clean) }
    }

    suspend fun setFavoriteLauncherThemes(themeIds: Set<String>) {
        val clean = themeIds.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        context.tvoraDataStore.edit { it[Keys.FAVORITE_THEMES_JSON] = json.encodeToString(clean) }
    }

    suspend fun clearAll() {
        context.tvoraDataStore.edit { it.clear() }
    }
}
