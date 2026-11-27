package com.codebyarnob.tvora

import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.codebyarnob.tvora.core.database.AppPreferencesStore
import com.codebyarnob.tvora.core.model.AppPreferences
import com.codebyarnob.tvora.core.model.ThemeMode
import com.codebyarnob.tvora.ui.TvoraAppRoot
import com.codebyarnob.tvora.ui.theme.TvoraTheme
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesStore: AppPreferencesStore

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val prefs by preferencesStore.preferences.collectAsState(initial = AppPreferences())
            val isDark = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { isDark },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(0xFF11161C.toInt())
                    } else {
                        SystemBarStyle.light(0xFFF8FAFC.toInt(), 0xFF11161C.toInt())
                    }
                )
                onDispose {}
            }

            LaunchedEffect(prefs.languageTag) {
                applyLocaleIfNeeded(prefs.languageTag)
            }

            TvoraTheme(themeMode = prefs.themeMode) {
                TvoraAppRoot(preferences = prefs)
            }
        }
    }

    private fun applyLocaleIfNeeded(languageTag: String) {
        if (languageTag.isBlank()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = getSystemService(android.app.LocaleManager::class.java)
            val current = localeManager?.applicationLocales
            val desired = LocaleList.forLanguageTags(languageTag)
            if (current != desired) {
                localeManager?.applicationLocales = desired
            }
        } else {
            val locale = Locale.forLanguageTag(languageTag)
            val config = resources.configuration
            if (config.locales.get(0)?.language != locale.language) {
                Locale.setDefault(locale)
                config.setLocale(locale)
                @Suppress("DEPRECATION")
                resources.updateConfiguration(config, resources.displayMetrics)
            }
        }
    }
}
