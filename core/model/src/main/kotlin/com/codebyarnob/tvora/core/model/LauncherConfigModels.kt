package com.codebyarnob.tvora.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class LauncherLayoutStyle(
    val id: String,
    val title: String,
    val summary: String
) {
    FOCUS_DOCK(
        id = "focus_dock",
        title = "Focus Dock",
        summary = "Full-bleed 16:9 top shelf above a floating horizontal favorite dock"
    ),
    ATELIER_GRID(
        id = "atelier_grid",
        title = "Atelier Grid",
        summary = "Spacious clock header above an adaptive multi-row TV app grid"
    ),
    CINEMA_HORIZON(
        id = "cinema_horizon",
        title = "Cinema Horizon",
        summary = "Widescreen spotlight stage paired with a docked launch ribbon"
    ),
    SIDE_RAIL(
        id = "side_rail",
        title = "Side Rail",
        summary = "Vertical remote navigation rail beside a multi-column app canvas"
    ),
    COMPACT_BAR(
        id = "compact_bar",
        title = "Compact Bar",
        summary = "Favorites ribbon stacked cleanly above your installed TV grid"
    )
}

@Serializable
enum class LauncherWallpaperTheme(
    val id: String,
    val title: String,
    val drawableName: String?,
    val baseHex: Long,
    val primaryGlowHex: Long,
    val secondaryGlowHex: Long
) {
    ORBITAL_AURORA(
        id = "orbital_aurora",
        title = "Orbital Aurora",
        drawableName = "wp_orbital_aurora",
        baseHex = 0xFF04080B,
        primaryGlowHex = 0xFF14E096,
        secondaryGlowHex = 0xFFE11D48
    ),
    NORDIC_SUNRISE(
        id = "nordic_sunrise",
        title = "Nordic Horizon",
        drawableName = "wp_nordic_sunrise",
        baseHex = 0xFF050912,
        primaryGlowHex = 0xFF38BDF8,
        secondaryGlowHex = 0xFF14E096
    ),
    ORBITAL_SUNSET(
        id = "orbital_sunset",
        title = "Orbital Sunset",
        drawableName = "wp_orbital_sunset",
        baseHex = 0xFF09070D,
        primaryGlowHex = 0xFFF59E0B,
        secondaryGlowHex = 0xFF38BDF8
    ),
    AURORA_RIDGE(
        id = "aurora_ridge",
        title = "Aurora Ridge",
        drawableName = "wp_aurora_ridge",
        baseHex = 0xFF060E11,
        primaryGlowHex = 0xFF10B981,
        secondaryGlowHex = 0xFF26D0CE
    ),
    MOONRISE_PEAKS(
        id = "moonrise_peaks",
        title = "Moonrise Peaks",
        drawableName = "wp_moonrise_peaks",
        baseHex = 0xFF070813,
        primaryGlowHex = 0xFFA78BFA,
        secondaryGlowHex = 0xFF38BDF8
    ),
    DEEP_CINEMA_GLOW(
        id = "deep_cinema_glow",
        title = "Deep Cinema",
        drawableName = "wp_deep_cinema_glow",
        baseHex = 0xFF030B10,
        primaryGlowHex = 0xFF26D0CE,
        secondaryGlowHex = 0xFF14E096
    ),
    FUJI_TWILIGHT(
        id = "fuji_twilight",
        title = "Fuji Twilight",
        drawableName = "wp_fuji_twilight",
        baseHex = 0xFF090B19,
        primaryGlowHex = 0xFFA78BFA,
        secondaryGlowHex = 0xFFF59E0B
    ),
    MIDNIGHT_CINEMA(
        id = "midnight_cinema",
        title = "Midnight Theater",
        drawableName = "wp_midnight_cinema",
        baseHex = 0xFF0B0509,
        primaryGlowHex = 0xFFF43F5E,
        secondaryGlowHex = 0xFF6366F1
    ),
    NORTHERN_SKYLINE(
        id = "northern_skyline",
        title = "Northern Glow",
        drawableName = "wp_northern_skyline",
        baseHex = 0xFF040914,
        primaryGlowHex = 0xFF00E5FF,
        secondaryGlowHex = 0xFF14E096
    ),
    OBSIDIAN_AURORA(
        id = "obsidian_aurora",
        title = "Obsidian OLED",
        drawableName = null,
        baseHex = 0xFF000000,
        primaryGlowHex = 0xFF14E096,
        secondaryGlowHex = 0xFF26D0CE
    ),
    MIDNIGHT_EMBER(
        id = "midnight_ember",
        title = "Ember Charcoal",
        drawableName = null,
        baseHex = 0xFF0E0806,
        primaryGlowHex = 0xFFF59E0B,
        secondaryGlowHex = 0xFFEA580C
    ),
    PURE_OLED(
        id = "pure_oled",
        title = "Pure Black",
        drawableName = null,
        baseHex = 0xFF000000,
        primaryGlowHex = 0xFFF1F5F9,
        secondaryGlowHex = 0xFF475569
    )
}

@Serializable
enum class LauncherGlassStyle(
    val id: String,
    val title: String
) {
    LIQUID_FROST("liquid_frost", "Frosted Glass"),
    CRYSTAL_RIM("crystal_rim", "Crystal Rim"),
    AMBIENT_HALO("ambient_halo", "Ambient Halo"),
    MATTE_SLATE("matte_slate", "OLED Matte")
}

@Serializable
enum class LauncherAccentColor(
    val id: String,
    val title: String,
    val argbHex: Long
) {
    EMERALD("emerald", "Emerald", 0xFF14E096),
    CYAN("cyan", "Electric Cyan", 0xFF00E5FF),
    CHAMPAGNE("champagne", "Champagne Gold", 0xFFE6B86A),
    AMBER("amber", "Ember Amber", 0xFFF59E0B),
    CRIMSON("crimson", "Noir Crimson", 0xFFF43F5E),
    AQUA("aqua", "Deep Aqua", 0xFF26D0CE),
    LAVENDER("lavender", "Cosmic Violet", 0xFFA78BFA),
    SILVER("silver", "Monochrome", 0xFFF1F5F9)
}

@Serializable
enum class LauncherCardRadius(
    val id: String,
    val title: String,
    val cornerDp: Int
) {
    SOFT_ROUNDED("rounded", "Soft Rounded", 18),
    CAPSULE_PILL("pill", "Cinematic Pill", 26),
    CRISP_EDGE("crisp", "Crisp Architectural", 8)
}

@Serializable
enum class LauncherFocusStyle(
    val id: String,
    val title: String
) {
    HALO_GLOW("halo", "Ambient Spotlight"),
    BOLD_RING("ring", "Precision Rim"),
    UNDERLINE_BAR("underline", "Minimal Indicator")
}

@Serializable
enum class LauncherClockStyle(
    val id: String,
    val title: String
) {
    EDITORIAL_LARGE("editorial", "Editorial Light"),
    TOP_PILL("pill", "Glass Badge"),
    MONO_TABULAR("mono", "Precision Mono"),
    HIDDEN("hidden", "Hidden")
}

@Serializable
enum class LauncherClockAlign(
    val id: String,
    val title: String
) {
    START("start", "Left"),
    CENTER("center", "Center"),
    END("end", "Right")
}

@Serializable
enum class LauncherDockPosition(
    val id: String,
    val title: String
) {
    BOTTOM("bottom", "Lower Dock"),
    FLOATING_CENTER("center", "Balanced Stage"),
    TOP_SHELF("top", "Upper Ribbon")
}

/**
 * Ten original OLED-optimized Android TV night themes.
 * Each theme defines distinct visual atmosphere, layout geometry, surface optics,
 * clock voice, focus behavior, and accent color. Obsidian Cinema is the default.
 */
@Serializable
enum class TvNightTheme(
    val id: String,
    val title: String,
    val tagline: String,
    val canvasHex: Long,
    val surfaceHex: Long,
    val primaryHex: Long,
    val secondaryHex: Long,
    val defaultLayout: LauncherLayoutStyle,
    val defaultWallpaper: LauncherWallpaperTheme,
    val defaultGlass: LauncherGlassStyle,
    val defaultAccent: LauncherAccentColor,
    val defaultRadius: LauncherCardRadius,
    val defaultFocus: LauncherFocusStyle,
    val defaultClock: LauncherClockStyle,
    val defaultColumns: Int,
    val defaultDockBand: Boolean,
    val defaultDimPercent: Int,
    val defaultDockOpacity: Int
) {
    OBSIDIAN_CINEMA(
        id = "obsidian_cinema",
        title = "Obsidian Cinema",
        tagline = "True OLED black canvas with emerald theater focus glow",
        canvasHex = 0xFF000000,
        surfaceHex = 0xCC0C1216,
        primaryHex = 0xFF14E096,
        secondaryHex = 0xFF0F766E,
        defaultLayout = LauncherLayoutStyle.FOCUS_DOCK,
        defaultWallpaper = LauncherWallpaperTheme.OBSIDIAN_AURORA,
        defaultGlass = LauncherGlassStyle.LIQUID_FROST,
        defaultAccent = LauncherAccentColor.EMERALD,
        defaultRadius = LauncherCardRadius.SOFT_ROUNDED,
        defaultFocus = LauncherFocusStyle.HALO_GLOW,
        defaultClock = LauncherClockStyle.EDITORIAL_LARGE,
        defaultColumns = 5,
        defaultDockBand = true,
        defaultDimPercent = 18,
        defaultDockOpacity = 54
    ),
    AURORA_DRIFT(
        id = "aurora_drift",
        title = "Aurora Drift",
        tagline = "Midnight blue indigo waves paired with teal and violet aurora",
        canvasHex = 0xFF050A18,
        surfaceHex = 0xBC0B1426,
        primaryHex = 0xFF14E096,
        secondaryHex = 0xFF8B5CF6,
        defaultLayout = LauncherLayoutStyle.CINEMA_HORIZON,
        defaultWallpaper = LauncherWallpaperTheme.ORBITAL_AURORA,
        defaultGlass = LauncherGlassStyle.AMBIENT_HALO,
        defaultAccent = LauncherAccentColor.AQUA,
        defaultRadius = LauncherCardRadius.CAPSULE_PILL,
        defaultFocus = LauncherFocusStyle.HALO_GLOW,
        defaultClock = LauncherClockStyle.EDITORIAL_LARGE,
        defaultColumns = 5,
        defaultDockBand = true,
        defaultDimPercent = 24,
        defaultDockOpacity = 48
    ),
    OBSIDIAN_LUXE(
        id = "obsidian_luxe",
        title = "Obsidian Luxe",
        tagline = "Architectural dark graphite with champagne gold hairlines",
        canvasHex = 0xFF0B0D12,
        surfaceHex = 0xD212151C,
        primaryHex = 0xFFE6B86A,
        secondaryHex = 0xFFB48A45,
        defaultLayout = LauncherLayoutStyle.ATELIER_GRID,
        defaultWallpaper = LauncherWallpaperTheme.NORDIC_SUNRISE,
        defaultGlass = LauncherGlassStyle.CRYSTAL_RIM,
        defaultAccent = LauncherAccentColor.CHAMPAGNE,
        defaultRadius = LauncherCardRadius.SOFT_ROUNDED,
        defaultFocus = LauncherFocusStyle.BOLD_RING,
        defaultClock = LauncherClockStyle.TOP_PILL,
        defaultColumns = 4,
        defaultDockBand = true,
        defaultDimPercent = 42,
        defaultDockOpacity = 62
    ),
    CYBER_PULSE(
        id = "cyber_pulse",
        title = "Cyber Pulse",
        tagline = "Abyssal navy canvas with electric cyan perimeter indicators",
        canvasHex = 0xFF050B16,
        surfaceHex = 0xCF081224,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFF2563EB,
        defaultLayout = LauncherLayoutStyle.SIDE_RAIL,
        defaultWallpaper = LauncherWallpaperTheme.NORTHERN_SKYLINE,
        defaultGlass = LauncherGlassStyle.CRYSTAL_RIM,
        defaultAccent = LauncherAccentColor.CYAN,
        defaultRadius = LauncherCardRadius.CRISP_EDGE,
        defaultFocus = LauncherFocusStyle.UNDERLINE_BAR,
        defaultClock = LauncherClockStyle.MONO_TABULAR,
        defaultColumns = 4,
        defaultDockBand = true,
        defaultDimPercent = 34,
        defaultDockOpacity = 58
    ),
    EMERALD_FOREST(
        id = "emerald_forest",
        title = "Emerald Forest",
        tagline = "Deep alpine forest canopy with organic emerald diffusion",
        canvasHex = 0xFF06110E,
        surfaceHex = 0xCE0A1A15,
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFF059669,
        defaultLayout = LauncherLayoutStyle.COMPACT_BAR,
        defaultWallpaper = LauncherWallpaperTheme.AURORA_RIDGE,
        defaultGlass = LauncherGlassStyle.LIQUID_FROST,
        defaultAccent = LauncherAccentColor.EMERALD,
        defaultRadius = LauncherCardRadius.SOFT_ROUNDED,
        defaultFocus = LauncherFocusStyle.HALO_GLOW,
        defaultClock = LauncherClockStyle.EDITORIAL_LARGE,
        defaultColumns = 5,
        defaultDockBand = true,
        defaultDimPercent = 32,
        defaultDockOpacity = 56
    ),
    CRIMSON_NOIR(
        id = "crimson_noir",
        title = "Crimson Noir",
        tagline = "Cinema-black stage anchored by deep burgundy spotlighting",
        canvasHex = 0xFF090306,
        surfaceHex = 0xD618090F,
        primaryHex = 0xFFF43F5E,
        secondaryHex = 0xFF9F1239,
        defaultLayout = LauncherLayoutStyle.CINEMA_HORIZON,
        defaultWallpaper = LauncherWallpaperTheme.MIDNIGHT_CINEMA,
        defaultGlass = LauncherGlassStyle.AMBIENT_HALO,
        defaultAccent = LauncherAccentColor.CRIMSON,
        defaultRadius = LauncherCardRadius.CAPSULE_PILL,
        defaultFocus = LauncherFocusStyle.BOLD_RING,
        defaultClock = LauncherClockStyle.EDITORIAL_LARGE,
        defaultColumns = 5,
        defaultDockBand = true,
        defaultDimPercent = 30,
        defaultDockOpacity = 60
    ),
    DEEP_OCEAN(
        id = "deep_ocean",
        title = "Deep Ocean",
        tagline = "Abyssal ocean depth with calm aqua ambient horizon",
        canvasHex = 0xFF040D1A,
        surfaceHex = 0xC608182C,
        primaryHex = 0xFF26D0CE,
        secondaryHex = 0xFF0284C7,
        defaultLayout = LauncherLayoutStyle.FOCUS_DOCK,
        defaultWallpaper = LauncherWallpaperTheme.DEEP_CINEMA_GLOW,
        defaultGlass = LauncherGlassStyle.LIQUID_FROST,
        defaultAccent = LauncherAccentColor.AQUA,
        defaultRadius = LauncherCardRadius.CAPSULE_PILL,
        defaultFocus = LauncherFocusStyle.HALO_GLOW,
        defaultClock = LauncherClockStyle.TOP_PILL,
        defaultColumns = 6,
        defaultDockBand = true,
        defaultDimPercent = 22,
        defaultDockOpacity = 52
    ),
    COSMIC_VOID(
        id = "cosmic_void",
        title = "Cosmic Void",
        tagline = "Deep space black canvas with ultraviolet nebula diffusion",
        canvasHex = 0xFF04030A,
        surfaceHex = 0xCA0D0A1E,
        primaryHex = 0xFFA78BFA,
        secondaryHex = 0xFF6366F1,
        defaultLayout = LauncherLayoutStyle.ATELIER_GRID,
        defaultWallpaper = LauncherWallpaperTheme.MOONRISE_PEAKS,
        defaultGlass = LauncherGlassStyle.AMBIENT_HALO,
        defaultAccent = LauncherAccentColor.LAVENDER,
        defaultRadius = LauncherCardRadius.SOFT_ROUNDED,
        defaultFocus = LauncherFocusStyle.HALO_GLOW,
        defaultClock = LauncherClockStyle.EDITORIAL_LARGE,
        defaultColumns = 5,
        defaultDockBand = false,
        defaultDimPercent = 26,
        defaultDockOpacity = 46
    ),
    MIDNIGHT_EMBER(
        id = "midnight_ember",
        title = "Midnight Ember",
        tagline = "Warm hearth charcoal washed with amber and burnt orange",
        canvasHex = 0xFF100906,
        surfaceHex = 0xD21C110C,
        primaryHex = 0xFFF59E0B,
        secondaryHex = 0xFFEA580C,
        defaultLayout = LauncherLayoutStyle.FOCUS_DOCK,
        defaultWallpaper = LauncherWallpaperTheme.MIDNIGHT_EMBER,
        defaultGlass = LauncherGlassStyle.MATTE_SLATE,
        defaultAccent = LauncherAccentColor.AMBER,
        defaultRadius = LauncherCardRadius.SOFT_ROUNDED,
        defaultFocus = LauncherFocusStyle.BOLD_RING,
        defaultClock = LauncherClockStyle.EDITORIAL_LARGE,
        defaultColumns = 4,
        defaultDockBand = true,
        defaultDimPercent = 18,
        defaultDockOpacity = 66
    ),
    MONOLITH(
        id = "monolith",
        title = "Monolith",
        tagline = "Zero-distraction pure OLED black monochrome with precision lines",
        canvasHex = 0xFF000000,
        surfaceHex = 0xE6080808,
        primaryHex = 0xFFF1F5F9,
        secondaryHex = 0xFF64748B,
        defaultLayout = LauncherLayoutStyle.ATELIER_GRID,
        defaultWallpaper = LauncherWallpaperTheme.PURE_OLED,
        defaultGlass = LauncherGlassStyle.CRYSTAL_RIM,
        defaultAccent = LauncherAccentColor.SILVER,
        defaultRadius = LauncherCardRadius.CRISP_EDGE,
        defaultFocus = LauncherFocusStyle.UNDERLINE_BAR,
        defaultClock = LauncherClockStyle.MONO_TABULAR,
        defaultColumns = 6,
        defaultDockBand = false,
        defaultDimPercent = 0,
        defaultDockOpacity = 40
    );

    fun applyPresetTo(current: TvLauncherConfig): TvLauncherConfig = current.copy(
        theme = this,
        themeName = title,
        upstreamThemeSlug = null,
        upstreamWallpaperFile = null,
        layoutStyle = defaultLayout,
        wallpaperTheme = defaultWallpaper,
        glassStyle = defaultGlass,
        accentColor = defaultAccent,
        cardRadius = defaultRadius,
        focusStyle = defaultFocus,
        clockStyle = defaultClock,
        columnsCount = defaultColumns,
        gridRows = 2,
        dockRow = this != MONOLITH,
        showDockBand = defaultDockBand,
        backdropDimPercent = defaultDimPercent,
        dockOpacityPercent = defaultDockOpacity,
        glassSurface = this != MONOLITH && this != MIDNIGHT_EMBER,
        ambientArtworkGlow = true,
        iconOnlyControls = false,
        iconOnlyInputs = false,
        fadeRows = false,
        wallpaperCaptions = false,
        wallpaperOrder = "sequential",
        skyIntensity = 0,
        festivalSkin = "",
        festivalUntil = "",
        backOpensClock = false,
        clockWallpaper = true,
        clockWallpaperDim = 45,
        headerWhite = false,
        featuredSectionEnabled = true,
        showGreeting = true,
        customWallpaperUri = null
    ).sanitized()
}

@Serializable
enum class UpstreamThemeCategory(val title: String) {
    ALL("All Themes"),
    FAVORITES("Favorites"),
    TVORA_ORIGINALS("TVORA Originals"),
    SCENIC_NATURE("Scenic & Nature"),
    MINIMAL_GLASS("Minimal & Glass"),
    CITY_CULTURE("City & Moods"),
    ART_ATMOSPHERE("Art & Cinema"),
    SEASONAL("Seasonal & Festive")
}

@Serializable
data class UpstreamThemeConfigPayload(
    val columns: Int? = null,
    val rows_below_dock: Int? = null,
    val dock_row: Boolean? = null,
    val single_row: Boolean? = null,
    val dock_band: Boolean? = null,
    val dock_glass: Boolean? = null,
    val dock_opacity: Int? = null,
    val dock_title: Boolean? = null,
    val glass_style: String? = null,
    val ambient_glow: Boolean? = null,
    val app_glow: Boolean? = null,
    val cinematic_home: Boolean? = null,
    val icon_only_buttons: Boolean? = null,
    val icon_only_inputs: Boolean? = null,
    val wallpaper: Boolean? = null,
    val wallpaper_rotation_minutes: Int? = null,
    val wallpaper_order: String? = null,
    val wallpaper_dim: Int? = null,
    val wallpaper_captions: Boolean? = null,
    val wallpaper_moods: Map<String, List<String>>? = null,
    val sky_intensity: Int? = null,
    val festival: String? = null,
    val seasonal_skin: String? = null,
    val festival_until: String? = null,
    val accent_color: String? = null,
    val home_idle_clock_minutes: Int? = null,
    val back_opens_clock: Boolean? = null,
    val clock_wallpaper: Boolean? = null,
    val clock_wallpaper_dim: Int? = null,
    val show_greeting: Boolean? = null,
    val header_white: Boolean? = null,
    val focus_overshoot: Boolean? = null,
    val reduced_motion: Boolean? = null,
    val library_button: Boolean? = null,
    val show_inputs_pill: Boolean? = null,
    val show_network_pill: Boolean? = null,
    val fade_rows: Boolean? = null,
    val background_color: String? = null
)

@Serializable
data class UpstreamThemeEntry(
    val id: String,
    val slug: String,
    val title: String,
    val category: UpstreamThemeCategory = UpstreamThemeCategory.SCENIC_NATURE,
    val tagline: String,
    val author: String,
    val license: String,
    val credits: String = "",
    val wallpapers: List<String> = emptyList(),
    val captions: Map<String, String> = emptyMap(),
    val config: UpstreamThemeConfigPayload = UpstreamThemeConfigPayload()
) {
    fun applyTo(current: TvLauncherConfig): TvLauncherConfig {
        val c = config
        val glassStyle = when (c.glass_style?.lowercase()) {
            "rim" -> LauncherGlassStyle.CRYSTAL_RIM
            "halo" -> LauncherGlassStyle.AMBIENT_HALO
            "glass" -> LauncherGlassStyle.LIQUID_FROST
            else -> if (c.dock_glass == false) LauncherGlassStyle.MATTE_SLATE else LauncherGlassStyle.LIQUID_FROST
        }
        val focusStyle = when (c.glass_style?.lowercase()) {
            "rim" -> LauncherFocusStyle.BOLD_RING
            "halo" -> LauncherFocusStyle.HALO_GLOW
            else -> LauncherFocusStyle.HALO_GLOW
        }
        val baseTheme = when {
            slug in setOf("minimal", "onyx", "six-columns") -> TvNightTheme.MONOLITH
            slug in setOf("red-rain", "crimson", "dussehra") -> TvNightTheme.CRIMSON_NOIR
            slug in setOf("diwali", "halloween", "retro") -> TvNightTheme.MIDNIGHT_EMBER
            slug in setOf("orba", "aurora", "glass", "deep_ocean") -> TvNightTheme.AURORA_DRIFT
            slug in setOf("midnight-glass", "weeb", "twilight") -> TvNightTheme.COSMIC_VOID
            else -> TvNightTheme.OBSIDIAN_CINEMA
        }
        val layout = when {
            c.dock_row == false || (c.rows_below_dock ?: 0) > 1 -> LauncherLayoutStyle.ATELIER_GRID
            c.cinematic_home == true -> LauncherLayoutStyle.CINEMA_HORIZON
            c.single_row == true -> LauncherLayoutStyle.FOCUS_DOCK
            (c.rows_below_dock ?: 0) >= 1 -> LauncherLayoutStyle.COMPACT_BAR
            else -> LauncherLayoutStyle.FOCUS_DOCK
        }
        val resolvedAccent = when {
            slug in setOf("diwali", "dussehra") -> LauncherAccentColor.CHAMPAGNE
            slug == "halloween" || slug == "ruska" -> LauncherAccentColor.AMBER
            slug in setOf("red-rain", "weeb") -> LauncherAccentColor.CRIMSON
            slug in setOf("minimal", "onyx") -> LauncherAccentColor.SILVER
            slug in setOf("orba", "aurora", "glass", "stockholm") -> LauncherAccentColor.CYAN
            else -> LauncherAccentColor.EMERALD
        }
        val resolvedWallpaper = if (c.wallpaper == false || wallpapers.isEmpty()) {
            LauncherWallpaperTheme.PURE_OLED
        } else {
            LauncherWallpaperTheme.OBSIDIAN_AURORA
        }
        val resolvedFestival = c.festival?.ifBlank { null } ?: c.seasonal_skin.orEmpty()
        return current.copy(
            theme = baseTheme,
            themeName = title,
            upstreamThemeSlug = slug,
            upstreamWallpaperFile = wallpapers.firstOrNull(),
            customWallpaperUri = null,
            layoutStyle = layout,
            wallpaperTheme = resolvedWallpaper,
            glassStyle = glassStyle,
            accentColor = resolvedAccent,
            cardRadius = if (c.glass_style == "rim") LauncherCardRadius.CRISP_EDGE else LauncherCardRadius.SOFT_ROUNDED,
            focusStyle = focusStyle,
            clockStyle = if (slug in setOf("onyx", "minimal")) LauncherClockStyle.MONO_TABULAR else LauncherClockStyle.EDITORIAL_LARGE,
            columnsCount = (c.columns ?: 5).coerceIn(1, 8),
            gridRows = (c.rows_below_dock ?: if (c.single_row == true) 0 else 1).coerceIn(0, 4),
            dockRow = c.dock_row ?: true,
            showDockBand = c.dock_band ?: (c.dock_glass ?: true),
            dockOpacityPercent = (c.dock_opacity ?: 50).coerceIn(15, 100),
            featuredSectionEnabled = c.dock_title ?: false,
            iconOnlyControls = c.icon_only_buttons ?: false,
            iconOnlyInputs = c.icon_only_inputs ?: false,
            glassSurface = c.dock_glass ?: (c.glass_style != "rim"),
            ambientArtworkGlow = c.ambient_glow ?: (c.app_glow ?: false),
            reducedMotion = c.reduced_motion ?: false,
            backdropDimPercent = (c.wallpaper_dim ?: 15).coerceIn(0, 90),
            rotationMinutes = (c.wallpaper_rotation_minutes ?: 0).coerceIn(0, 1440),
            idleScreensaverMinutes = (c.home_idle_clock_minutes ?: 5).coerceIn(0, 30),
            fadeRows = c.fade_rows ?: false,
            wallpaperOrder = if (c.wallpaper_order == "shuffle") "shuffle" else "sequential",
            wallpaperCaptions = c.wallpaper_captions ?: false,
            skyIntensity = (c.sky_intensity ?: 0).coerceIn(0, 100),
            festivalSkin = resolvedFestival.lowercase(),
            festivalUntil = c.festival_until.orEmpty(),
            backOpensClock = c.back_opens_clock ?: false,
            clockWallpaper = c.clock_wallpaper ?: true,
            clockWallpaperDim = (c.clock_wallpaper_dim ?: 45).coerceIn(0, 90),
            showGreeting = c.show_greeting ?: true,
            headerWhite = c.header_white ?: false,
            libraryButton = c.library_button ?: false,
            showInputsPill = c.show_inputs_pill ?: true,
            showNetworkPill = c.show_network_pill ?: true
        ).sanitized()
    }
}

@Serializable
data class CustomLauncherTheme(
    val id: String,
    val name: String,
    val updatedAtMillis: Long,
    val config: TvLauncherConfig
)

@Serializable
data class TvLauncherConfig(
    val schemaVersion: Int = 3,
    val theme: TvNightTheme = TvNightTheme.OBSIDIAN_CINEMA,
    val themeName: String = "Obsidian Cinema",
    val upstreamThemeSlug: String? = null,
    val upstreamWallpaperFile: String? = null,
    val layoutStyle: LauncherLayoutStyle = LauncherLayoutStyle.FOCUS_DOCK,
    val wallpaperTheme: LauncherWallpaperTheme = LauncherWallpaperTheme.OBSIDIAN_AURORA,
    val customWallpaperUri: String? = null,
    val glassStyle: LauncherGlassStyle = LauncherGlassStyle.LIQUID_FROST,
    val accentColor: LauncherAccentColor = LauncherAccentColor.EMERALD,
    val cardRadius: LauncherCardRadius = LauncherCardRadius.SOFT_ROUNDED,
    val focusStyle: LauncherFocusStyle = LauncherFocusStyle.HALO_GLOW,
    val clockStyle: LauncherClockStyle = LauncherClockStyle.EDITORIAL_LARGE,
    val clockAlign: LauncherClockAlign = LauncherClockAlign.START,
    val clock24Hour: Boolean = false,
    val dockPosition: LauncherDockPosition = LauncherDockPosition.BOTTOM,
    val columnsCount: Int = 5,
    val gridRows: Int = 2,
    val gridSpacingDp: Int = 16,
    val tileScalePercent: Int = 100,
    val dockMaxSize: Int = 6,
    val dynamicDockMode: Boolean = false,
    val featuredSectionEnabled: Boolean = true,
    val showAppLabels: Boolean = true,
    val showDate: Boolean = true,
    val showGreeting: Boolean = true,
    val dockRow: Boolean = true,
    val showDockBand: Boolean = true,
    val dockOpacityPercent: Int = 54,
    val iconOnlyControls: Boolean = false,
    val iconOnlyInputs: Boolean = false,
    val glassSurface: Boolean = true,
    val ambientArtworkGlow: Boolean = true,
    val wallpaperBlurEnabled: Boolean = false,
    val reducedMotion: Boolean = false,
    val showSystemStrip: Boolean = false,
    val backdropDimPercent: Int = 18,
    val rotationMinutes: Int = 0,
    val idleScreensaverMinutes: Int = 5,
    val fadeRows: Boolean = false,
    val wallpaperOrder: String = "sequential",
    val wallpaperCaptions: Boolean = false,
    val skyIntensity: Int = 0,
    val festivalSkin: String = "",
    val festivalUntil: String = "",
    val backOpensClock: Boolean = false,
    val clockWallpaper: Boolean = true,
    val clockWallpaperDim: Int = 45,
    val headerWhite: Boolean = false,
    val libraryButton: Boolean = false,
    val showInputsPill: Boolean = true,
    val showNetworkPill: Boolean = true,
    val pinnedPackages: List<String> = emptyList(),
    val favoritePackages: List<String> = emptyList(),
    val hiddenPackages: List<String> = emptyList(),
    val recentPackages: List<String> = emptyList()
) {
    fun sanitized(): TvLauncherConfig = copy(
        schemaVersion = 3,
        themeName = themeName.trim().ifEmpty { theme.title }.take(40),
        upstreamThemeSlug = upstreamThemeSlug?.trim()?.lowercase()?.takeIf {
            it.isNotEmpty() && SLUG_REGEX.matches(it)
        },
        upstreamWallpaperFile = upstreamWallpaperFile?.trim()?.takeIf {
            it.isNotEmpty() && !it.contains("..") && !it.startsWith("/") && it.length <= 160
        },
        customWallpaperUri = customWallpaperUri?.trim()?.takeIf { it.isNotEmpty() && it.length < 512 },
        columnsCount = columnsCount.coerceIn(1, 8),
        gridRows = gridRows.coerceIn(0, 4),
        gridSpacingDp = gridSpacingDp.coerceIn(10, 24),
        tileScalePercent = tileScalePercent.coerceIn(85, 120),
        dockMaxSize = dockMaxSize.coerceIn(4, 8),
        dockOpacityPercent = dockOpacityPercent.coerceIn(15, 100),
        backdropDimPercent = backdropDimPercent.coerceIn(0, 90),
        rotationMinutes = rotationMinutes.coerceIn(0, 1440),
        idleScreensaverMinutes = idleScreensaverMinutes.coerceIn(0, 30),
        wallpaperOrder = if (wallpaperOrder.lowercase() == "shuffle") "shuffle" else "sequential",
        skyIntensity = skyIntensity.coerceIn(0, 100),
        festivalSkin = festivalSkin.trim().lowercase().take(32),
        festivalUntil = festivalUntil.trim().take(16),
        clockWallpaperDim = clockWallpaperDim.coerceIn(0, 90),
        pinnedPackages = cleanPkgList(pinnedPackages, 12),
        favoritePackages = cleanPkgList(favoritePackages, 24),
        hiddenPackages = cleanPkgList(hiddenPackages, 120),
        recentPackages = cleanPkgList(recentPackages, 12)
    )

    companion object {
        private val PKG_REGEX = Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$")
        private val SLUG_REGEX = Regex("^[a-z0-9][a-z0-9_-]{0,40}$")

        private fun cleanPkgList(input: List<String>, max: Int): List<String> =
            input.map { it.trim() }
                .filter { it.length <= 128 && PKG_REGEX.matches(it) }
                .distinct()
                .take(max)

        fun defaultObsidianCinema(): TvLauncherConfig =
            TvNightTheme.OBSIDIAN_CINEMA.applyPresetTo(TvLauncherConfig())
    }
}

object TvLauncherThemeCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun exportThemeJson(themeName: String, config: TvLauncherConfig): String {
        val clean = CustomLauncherTheme(
            id = "export_${System.currentTimeMillis()}",
            name = themeName.trim().ifEmpty { config.themeName }.take(40),
            updatedAtMillis = System.currentTimeMillis(),
            config = config.copy(
                themeName = themeName.trim().ifEmpty { config.themeName }.take(40),
                customWallpaperUri = null
            ).sanitized()
        )
        return json.encodeToString(clean)
    }

    fun importThemeJson(raw: String): Result<CustomLauncherTheme> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.length in 10..65_536) { "Invalid theme payload size." }
        if (trimmed.contains("\"config\"")) {
            val imported = json.decodeFromString<CustomLauncherTheme>(trimmed)
            imported.copy(
                name = imported.name.trim().ifEmpty { "Imported Theme" }.take(40),
                config = imported.config.sanitized()
            )
        } else {
            val cfg = json.decodeFromString<TvLauncherConfig>(trimmed).sanitized()
            CustomLauncherTheme(
                id = "import_${System.currentTimeMillis()}",
                name = cfg.themeName,
                updatedAtMillis = System.currentTimeMillis(),
                config = cfg
            )
        }
    }
}
