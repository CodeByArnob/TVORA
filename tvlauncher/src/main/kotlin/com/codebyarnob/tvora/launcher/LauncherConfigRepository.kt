package com.codebyarnob.tvora.launcher

import android.content.Context
import android.content.Intent
import com.codebyarnob.tvora.core.model.LauncherAccentColor
import com.codebyarnob.tvora.core.model.LauncherCardRadius
import com.codebyarnob.tvora.core.model.LauncherClockAlign
import com.codebyarnob.tvora.core.model.LauncherClockStyle
import com.codebyarnob.tvora.core.model.LauncherDockPosition
import com.codebyarnob.tvora.core.model.LauncherFocusStyle
import com.codebyarnob.tvora.core.model.LauncherGlassStyle
import com.codebyarnob.tvora.core.model.LauncherLayoutStyle
import com.codebyarnob.tvora.core.model.LauncherWallpaperTheme
import com.codebyarnob.tvora.core.model.TvLauncherConfig
import com.codebyarnob.tvora.core.model.TvNightTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object LauncherConfigRepository {
    private const val PREFS_NAME = "tvora_launcher_prefs"
    private const val KEY_CONFIG_JSON = "config_json"

    private val json = Json { ignoreUnknownKeys = true }
    private val _config = MutableStateFlow(TvLauncherConfig())
    val config: StateFlow<TvLauncherConfig> = _config.asStateFlow()

    fun load(context: Context): TvLauncherConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = prefs.getString(KEY_CONFIG_JSON, null)?.let { raw ->
            runCatching { json.decodeFromString<TvLauncherConfig>(raw).sanitized() }.getOrNull()
        } ?: TvLauncherConfig()
        _config.value = loaded
        return loaded
    }

    fun update(context: Context, newConfig: TvLauncherConfig) {
        val clean = newConfig.sanitized()
        _config.value = clean
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONFIG_JSON, json.encodeToString(clean))
            .apply()
    }

    fun resetToDefault(context: Context): TvLauncherConfig {
        val clean = TvLauncherConfig.defaultObsidianCinema()
        update(context, clean)
        return clean
    }

    fun applyIntentConfig(context: Context, intent: Intent?): TvLauncherConfig {
        val loaded = load(context)
        if (intent == null) return loaded

        val requestedSlug = intent.getStringExtra("upstream_slug")?.trim()
        val requestedTheme = intent.getStringExtra("theme")?.let { id ->
            TvNightTheme.entries.firstOrNull { it.id == id }
        }
        val current = when {
            requestedSlug == "__none__" && loaded.upstreamThemeSlug != null -> {
                (requestedTheme ?: loaded.theme).applyPresetTo(loaded)
            }
            requestedSlug == "__none__" -> loaded.copy(
                upstreamThemeSlug = null,
                upstreamWallpaperFile = null
            )
            !requestedSlug.isNullOrEmpty() && requestedSlug != loaded.upstreamThemeSlug -> {
                ThemeAssetLoader.findBySlug(context, requestedSlug)?.applyTo(loaded) ?: loaded
            }
            else -> loaded
        }

        val theme = requestedTheme ?: current.theme

        val layout = intent.getStringExtra("layout")?.let { id ->
            LauncherLayoutStyle.entries.firstOrNull { it.id == id }
        } ?: current.layoutStyle

        val wallpaper = intent.getStringExtra("wallpaper")?.let { id ->
            LauncherWallpaperTheme.entries.firstOrNull { it.id == id }
        } ?: current.wallpaperTheme

        val glassStyle = intent.getStringExtra("glass_style")?.let { id ->
            LauncherGlassStyle.entries.firstOrNull { it.id == id }
        } ?: current.glassStyle

        val accent = intent.getStringExtra("accent")?.let { id ->
            LauncherAccentColor.entries.firstOrNull { it.id == id }
        } ?: current.accentColor

        val cardRadius = intent.getStringExtra("card_radius")?.let { id ->
            LauncherCardRadius.entries.firstOrNull { it.id == id }
        } ?: current.cardRadius

        val focusStyle = intent.getStringExtra("focus_style")?.let { id ->
            LauncherFocusStyle.entries.firstOrNull { it.id == id }
        } ?: current.focusStyle

        val clockStyle = intent.getStringExtra("clock_style")?.let { id ->
            LauncherClockStyle.entries.firstOrNull { it.id == id }
        } ?: current.clockStyle

        val clockAlign = intent.getStringExtra("clock_align")?.let { id ->
            LauncherClockAlign.entries.firstOrNull { it.id == id }
        } ?: current.clockAlign

        val dockPos = intent.getStringExtra("dock_pos")?.let { id ->
            LauncherDockPosition.entries.firstOrNull { it.id == id }
        } ?: current.dockPosition

        fun parsePkgCsv(key: String, fallback: List<String>): List<String> =
            intent.getStringExtra(key)?.let { raw ->
                if (raw == "__none__") emptyList()
                else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            } ?: fallback

        val updated = current.copy(
            theme = theme,
            themeName = intent.getStringExtra("upstream_slug")?.takeIf { it != "__none__" }
                ?.let { slug -> ThemeAssetLoader.findBySlug(context, slug)?.title }
                ?: theme.title,
            upstreamThemeSlug = intent.getStringExtra("upstream_slug")?.takeIf { it != "__none__" }
                ?: if (intent.hasExtra("upstream_slug")) null else current.upstreamThemeSlug,
            upstreamWallpaperFile = intent.getStringExtra("wallpaper_file")?.takeIf { it != "__none__" }
                ?: if (intent.hasExtra("wallpaper_file")) null else current.upstreamWallpaperFile,
            layoutStyle = layout,
            wallpaperTheme = wallpaper,
            glassStyle = glassStyle,
            accentColor = accent,
            cardRadius = cardRadius,
            focusStyle = focusStyle,
            clockStyle = clockStyle,
            clockAlign = clockAlign,
            clock24Hour = if (intent.hasExtra("clock_24h")) intent.getBooleanExtra("clock_24h", current.clock24Hour) else current.clock24Hour,
            dockPosition = dockPos,
            columnsCount = if (intent.hasExtra("columns")) intent.getIntExtra("columns", current.columnsCount) else current.columnsCount,
            gridRows = if (intent.hasExtra("rows")) intent.getIntExtra("rows", current.gridRows) else current.gridRows,
            gridSpacingDp = if (intent.hasExtra("grid_spacing")) intent.getIntExtra("grid_spacing", current.gridSpacingDp) else current.gridSpacingDp,
            tileScalePercent = if (intent.hasExtra("tile_scale")) intent.getIntExtra("tile_scale", current.tileScalePercent) else current.tileScalePercent,
            dockMaxSize = if (intent.hasExtra("dock_max")) intent.getIntExtra("dock_max", current.dockMaxSize) else current.dockMaxSize,
            dynamicDockMode = if (intent.hasExtra("dynamic_dock")) intent.getBooleanExtra("dynamic_dock", current.dynamicDockMode) else current.dynamicDockMode,
            featuredSectionEnabled = if (intent.hasExtra("featured")) intent.getBooleanExtra("featured", current.featuredSectionEnabled) else current.featuredSectionEnabled,
            showAppLabels = if (intent.hasExtra("show_labels")) intent.getBooleanExtra("show_labels", current.showAppLabels) else current.showAppLabels,
            showDate = if (intent.hasExtra("show_date")) intent.getBooleanExtra("show_date", current.showDate) else current.showDate,
            showGreeting = if (intent.hasExtra("show_greeting")) intent.getBooleanExtra("show_greeting", current.showGreeting) else current.showGreeting,
            dockRow = if (intent.hasExtra("dock_row")) intent.getBooleanExtra("dock_row", current.dockRow) else current.dockRow,
            showDockBand = if (intent.hasExtra("dock_band")) intent.getBooleanExtra("dock_band", current.showDockBand) else current.showDockBand,
            dockOpacityPercent = if (intent.hasExtra("dock_opacity")) intent.getIntExtra("dock_opacity", current.dockOpacityPercent) else current.dockOpacityPercent,
            iconOnlyControls = if (intent.hasExtra("icon_controls")) intent.getBooleanExtra("icon_controls", current.iconOnlyControls) else current.iconOnlyControls,
            iconOnlyInputs = if (intent.hasExtra("icon_inputs")) intent.getBooleanExtra("icon_inputs", current.iconOnlyInputs) else current.iconOnlyInputs,
            glassSurface = if (intent.hasExtra("glass_surface")) intent.getBooleanExtra("glass_surface", current.glassSurface) else current.glassSurface,
            ambientArtworkGlow = if (intent.hasExtra("artwork_glow")) intent.getBooleanExtra("artwork_glow", current.ambientArtworkGlow) else current.ambientArtworkGlow,
            wallpaperBlurEnabled = if (intent.hasExtra("wp_blur")) intent.getBooleanExtra("wp_blur", current.wallpaperBlurEnabled) else current.wallpaperBlurEnabled,
            reducedMotion = if (intent.hasExtra("reduced_motion")) intent.getBooleanExtra("reduced_motion", current.reducedMotion) else current.reducedMotion,
            showSystemStrip = if (intent.hasExtra("system_strip")) intent.getBooleanExtra("system_strip", current.showSystemStrip) else current.showSystemStrip,
            backdropDimPercent = if (intent.hasExtra("dimmer")) intent.getIntExtra("dimmer", current.backdropDimPercent) else current.backdropDimPercent,
            rotationMinutes = if (intent.hasExtra("rotate_min")) intent.getIntExtra("rotate_min", current.rotationMinutes) else current.rotationMinutes,
            idleScreensaverMinutes = if (intent.hasExtra("screensaver_min")) intent.getIntExtra("screensaver_min", current.idleScreensaverMinutes) else current.idleScreensaverMinutes,
            fadeRows = if (intent.hasExtra("fade_rows")) intent.getBooleanExtra("fade_rows", current.fadeRows) else current.fadeRows,
            wallpaperOrder = intent.getStringExtra("wp_order") ?: current.wallpaperOrder,
            wallpaperCaptions = if (intent.hasExtra("wp_captions")) intent.getBooleanExtra("wp_captions", current.wallpaperCaptions) else current.wallpaperCaptions,
            skyIntensity = if (intent.hasExtra("sky_intensity")) intent.getIntExtra("sky_intensity", current.skyIntensity) else current.skyIntensity,
            festivalSkin = intent.getStringExtra("festival")?.takeIf { it != "__none__" } ?: if (intent.hasExtra("festival")) "" else current.festivalSkin,
            festivalUntil = intent.getStringExtra("festival_until")?.takeIf { it != "__none__" } ?: if (intent.hasExtra("festival_until")) "" else current.festivalUntil,
            backOpensClock = if (intent.hasExtra("back_clock")) intent.getBooleanExtra("back_clock", current.backOpensClock) else current.backOpensClock,
            clockWallpaper = if (intent.hasExtra("clock_wp")) intent.getBooleanExtra("clock_wp", current.clockWallpaper) else current.clockWallpaper,
            clockWallpaperDim = if (intent.hasExtra("clock_wp_dim")) intent.getIntExtra("clock_wp_dim", current.clockWallpaperDim) else current.clockWallpaperDim,
            headerWhite = if (intent.hasExtra("header_white")) intent.getBooleanExtra("header_white", current.headerWhite) else current.headerWhite,
            libraryButton = if (intent.hasExtra("lib_btn")) intent.getBooleanExtra("lib_btn", current.libraryButton) else current.libraryButton,
            showInputsPill = if (intent.hasExtra("show_inputs")) intent.getBooleanExtra("show_inputs", current.showInputsPill) else current.showInputsPill,
            showNetworkPill = if (intent.hasExtra("show_net")) intent.getBooleanExtra("show_net", current.showNetworkPill) else current.showNetworkPill,
            pinnedPackages = parsePkgCsv("pinned", current.pinnedPackages),
            favoritePackages = parsePkgCsv("favorites", current.favoritePackages),
            hiddenPackages = parsePkgCsv("hidden", current.hiddenPackages)
        ).sanitized()

        update(context, updated)
        return updated
    }
}
