package com.codebyarnob.tvora.launcher

import com.codebyarnob.tvora.core.model.TvLauncherConfig
import com.codebyarnob.tvora.core.model.TvNightTheme
import com.codebyarnob.tvora.core.model.UpstreamThemeEntry
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import org.junit.Test
import java.io.File
import java.util.Calendar

class UpstreamLauncherEnginesTest {

    @Test
    fun `sky palette interpolates smoothly across midnight dawn noon and dusk`() {
        val midnight = SkyPaletteEngine.atMinute(0)
        val dawn = SkyPaletteEngine.atMinute(450)
        val noon = SkyPaletteEngine.atMinute(780)
        val dusk = SkyPaletteEngine.atMinute(1140)

        assertThat(midnight.sunAlpha).isEqualTo(0)
        assertThat(dawn.sunAlpha).isGreaterThan(0)
        assertThat(noon.topArgb).isNotEqualTo(dusk.topArgb)
    }

    @Test
    fun `wallpaper mood engine picks time-appropriate group and falls back gracefully`() {
        val walls = listOf(
            "wallpapers/morning.jpg",
            "wallpapers/evening.jpg",
            "wallpapers/night.jpg"
        )
        val moods = mapOf(
            "morning" to listOf("morning.jpg"),
            "evening" to listOf("evening.jpg"),
            "night" to listOf("night.jpg")
        )
        val morningCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
        }
        val selected = WallpaperMoodEngine.filterForMood(walls, moods, morningCal.timeInMillis)
        assertThat(selected).containsExactly("wallpapers/morning.jpg")

        val emptyFallback = WallpaperMoodEngine.filterForMood(walls, null, morningCal.timeInMillis)
        assertThat(emptyFallback).hasSize(3)
    }

    @Test
    fun `festival skin resolves active vs expired dates deterministically`() {
        val expired = ActiveFestivalSkin.resolve("halloween", "2020-10-31")
        assertThat(expired.isActiveToday).isFalse()

        val active = ActiveFestivalSkin.resolve("halloween", "2099-11-01")
        assertThat(active.isActiveToday).isTrue()
        assertThat(active.isHalloween).isTrue()
        assertThat(active.greetingOverride).isEqualTo("HAPPY HALLOWEEN")
    }

    @Test
    fun `all 33 upstream cleanyourtv themes load and apply distinct configurations`() {
        val catalogFile = listOf(
            File("src/main/assets/themes/cleanyourtv_themes.json"),
            File("tvlauncher/src/main/assets/themes/cleanyourtv_themes.json")
        ).first { it.exists() }
        val json = Json { ignoreUnknownKeys = true }
        val themes = json.decodeFromString<List<UpstreamThemeEntry>>(catalogFile.readText())
        assertThat(themes).hasSize(33)

        val base = TvLauncherConfig.defaultObsidianCinema()
        val applied = themes.map { it.applyTo(base) }
        assertThat(applied.map { it.upstreamThemeSlug }.toSet()).hasSize(33)
        assertThat(applied.any { !it.showDockBand }).isTrue()
        assertThat(applied.any { !it.glassSurface }).isTrue()
        assertThat(applied.any { it.gridRows == 0 }).isTrue()
        assertThat(applied.any { it.wallpaperCaptions }).isTrue()
        assertThat(applied.any { it.festivalSkin.isNotEmpty() }).isTrue()
        assertThat(applied.any { it.columnsCount >= 6 }).isTrue()
        assertThat(applied.any { it.skyIntensity > 0 }).isTrue()
        assertThat(TvNightTheme.MONOLITH.applyPresetTo(base).dockRow).isFalse()
    }
}
