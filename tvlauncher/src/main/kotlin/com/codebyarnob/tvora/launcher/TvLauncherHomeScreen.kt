package com.codebyarnob.tvora.launcher

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Input
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codebyarnob.tvora.core.model.LauncherAccentColor
import com.codebyarnob.tvora.core.model.LauncherCardRadius
import com.codebyarnob.tvora.core.model.LauncherClockStyle
import com.codebyarnob.tvora.core.model.LauncherDockPosition
import com.codebyarnob.tvora.core.model.LauncherFocusStyle
import com.codebyarnob.tvora.core.model.LauncherGlassStyle
import com.codebyarnob.tvora.core.model.LauncherLayoutStyle
import com.codebyarnob.tvora.core.model.LauncherWallpaperTheme
import com.codebyarnob.tvora.core.model.TvLauncherConfig
import com.codebyarnob.tvora.core.model.TvNightTheme
import com.codebyarnob.tvora.core.model.UpstreamThemeCategory
import com.codebyarnob.tvora.core.model.UpstreamThemeEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal val OutfitTvFont = FontFamily(
    Font(R.font.outfit, FontWeight.ExtraLight),
    Font(R.font.outfit, FontWeight.Light),
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

@DrawableRes
internal fun wallpaperDrawableFor(theme: LauncherWallpaperTheme): Int? = when (theme) {
    LauncherWallpaperTheme.ORBITAL_AURORA -> R.drawable.wp_orbital_aurora
    LauncherWallpaperTheme.NORDIC_SUNRISE -> R.drawable.wp_nordic_sunrise
    LauncherWallpaperTheme.ORBITAL_SUNSET -> R.drawable.wp_orbital_sunset
    LauncherWallpaperTheme.AURORA_RIDGE -> R.drawable.wp_aurora_ridge
    LauncherWallpaperTheme.MOONRISE_PEAKS -> R.drawable.wp_moonrise_peaks
    LauncherWallpaperTheme.DEEP_CINEMA_GLOW -> R.drawable.wp_deep_cinema_glow
    LauncherWallpaperTheme.FUJI_TWILIGHT -> R.drawable.wp_fuji_twilight
    LauncherWallpaperTheme.MIDNIGHT_CINEMA -> R.drawable.wp_midnight_cinema
    LauncherWallpaperTheme.NORTHERN_SKYLINE -> R.drawable.wp_northern_skyline
    LauncherWallpaperTheme.OBSIDIAN_AURORA,
    LauncherWallpaperTheme.MIDNIGHT_EMBER,
    LauncherWallpaperTheme.PURE_OLED -> null
}

@Composable
fun TvLauncherHomeScreen(
    config: TvLauncherConfig,
    apps: List<TvInstalledApp>,
    hardwareInputs: List<TvHardwareInput>,
    networkSnapshot: TvNetworkSnapshot,
    systemStrip: TvSystemStrip?,
    onLaunchApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onLaunchHardwareInput: (String) -> Unit,
    onOpenNetworkSettings: () -> Unit,
    onOpenTvSettings: () -> Unit,
    onOpenSystemHomeChooser: () -> Unit = {},
    onPickLocalWallpaper: () -> Unit,
    onClearLocalWallpaper: () -> Unit,
    onUpdateConfig: (TvLauncherConfig) -> Unit,
    onResetConfig: () -> Unit
) {
    val context = LocalContext.current
    val upstreamThemes = remember { ThemeAssetLoader.loadCatalog(context) }
    val activeUpstream = remember(config.upstreamThemeSlug, upstreamThemes) {
        upstreamThemes.firstOrNull { it.slug == config.upstreamThemeSlug }
    }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var lastInteractionMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var manualScreensaver by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val scenicCycle = remember {
        LauncherWallpaperTheme.entries.filter { it.drawableName != null }
    }
    var rotationStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(config.rotationMinutes, config.upstreamThemeSlug) {
        rotationStep = 0
        if (config.rotationMinutes > 0) {
            while (true) {
                delay(config.rotationMinutes * 60_000L)
                rotationStep++
            }
        }
    }

    val moodFilteredUpstreamWalls = remember(activeUpstream, nowMillis / 60_000L) {
        if (activeUpstream == null) emptyList()
        else WallpaperMoodEngine.filterForMood(
            wallpapers = activeUpstream.wallpapers,
            moods = activeUpstream.config.wallpaper_moods,
            nowMillis = nowMillis
        )
    }

    val activeUpstreamWallpaperPath = remember(moodFilteredUpstreamWalls, rotationStep, config.upstreamWallpaperFile, config.wallpaperOrder) {
        if (moodFilteredUpstreamWalls.isEmpty()) {
            null
        } else if (rotationStep == 0 && config.upstreamWallpaperFile != null && config.upstreamWallpaperFile in moodFilteredUpstreamWalls) {
            config.upstreamWallpaperFile
        } else {
            val idx = if (config.wallpaperOrder == "shuffle" && moodFilteredUpstreamWalls.size > 1) {
                ((rotationStep * 7 + 3) % moodFilteredUpstreamWalls.size)
            } else {
                rotationStep % moodFilteredUpstreamWalls.size
            }
            moodFilteredUpstreamWalls[idx]
        }
    }

    val activeCaptionText = remember(config.wallpaperCaptions, activeUpstream, activeUpstreamWallpaperPath) {
        if (!config.wallpaperCaptions || activeUpstream == null || activeUpstreamWallpaperPath == null) {
            null
        } else {
            val fileKey = activeUpstreamWallpaperPath.substringAfterLast('/')
            activeUpstream.captions[fileKey]
        }
    }

    val activeWallpaper = if (config.rotationMinutes > 0 && rotationStep > 0) {
        scenicCycle[rotationStep % scenicCycle.size]
    } else {
        config.wallpaperTheme
    }

    val customWallpaperBitmap by produceState<Bitmap?>(
        initialValue = null,
        config.customWallpaperUri,
        activeUpstream?.slug,
        activeUpstreamWallpaperPath
    ) {
        value = withContext(Dispatchers.IO) {
            if (!config.customWallpaperUri.isNullOrBlank()) {
                TvSystemBridge.loadCustomWallpaperBitmap(config.customWallpaperUri)
            } else if (activeUpstream != null && activeUpstreamWallpaperPath != null) {
                ThemeAssetLoader.loadThemeBitmap(
                    context = context,
                    slug = activeUpstream.slug,
                    relativePath = activeUpstreamWallpaperPath,
                    preferTrueColor = false
                )
            } else {
                null
            }
        }
    }

    val idleTriggered = config.idleScreensaverMinutes > 0 &&
        (nowMillis - lastInteractionMillis) >= config.idleScreensaverMinutes * 60_000L
    val isScreensaverActive = manualScreensaver || idleTriggered

    val visibleApps = remember(apps, config.hiddenPackages) {
        apps.filter { it.packageName !in config.hiddenPackages }
    }

    var focusedApp by remember(visibleApps) { mutableStateOf(visibleApps.firstOrNull()) }
    var showCustomize by remember { mutableStateOf(false) }
    var showAllAppsSheet by remember { mutableStateOf(false) }
    var showInputsPopup by remember { mutableStateOf(false) }
    var showOptimizerHub by remember { mutableStateOf(false) }
    var contextMenuApp by remember { mutableStateOf<TvInstalledApp?>(null) }
    var movingPackage by remember { mutableStateOf<String?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var railSection by remember { mutableIntStateOf(0) }

    LaunchedEffect(statusNotice) {
        if (statusNotice != null) {
            delay(3_200L)
            statusNotice = null
        }
    }

    val screenCfg = LocalConfiguration.current
    val tvScale = if (screenCfg.screenWidthDp >= 1200) 1.06f else 1f
    val activeFestival = remember(config.festivalSkin, config.festivalUntil, nowMillis / 60_000L) {
        ActiveFestivalSkin.resolve(config.festivalSkin, config.festivalUntil)
    }
    val accent = Color(
        if (activeFestival.isActiveToday && activeFestival.accentHexOverride != null) {
            activeFestival.accentHexOverride!!
        } else {
            config.accentColor.argbHex
        }
    )
    val themeCanvas = Color(config.theme.canvasHex)
    val themeSecondary = Color(config.theme.secondaryHex)
    val cornerRadius = config.cardRadius.cornerDp.dp

    val targetShelfGlow = remember(focusedApp, config.ambientArtworkGlow, accent, themeSecondary) {
        if (config.ambientArtworkGlow && focusedApp?.ambientColorHex != null) {
            Color(focusedApp!!.ambientColorHex!!)
        } else {
            themeSecondary
        }
    }
    val shelfGlow by animateColorAsState(
        targetValue = targetShelfGlow,
        animationSpec = if (config.reducedMotion) snap() else tween(450),
        label = "shelf_artwork_glow"
    )

    val orderedVisibleApps = remember(visibleApps, config.pinnedPackages, config.recentPackages, config.dynamicDockMode) {
        val byPkg = visibleApps.associateBy { it.packageName }
        val baseOrder = if (config.dynamicDockMode && config.recentPackages.isNotEmpty()) {
            (config.recentPackages + config.pinnedPackages).distinct()
        } else {
            config.pinnedPackages
        }
        val first = baseOrder.mapNotNull { byPkg[it] }
        val rest = visibleApps.filter { app -> first.none { it.packageName == app.packageName } }
        first + rest
    }

    val dockApps = remember(orderedVisibleApps, config.dockMaxSize) {
        orderedVisibleApps.take(config.dockMaxSize.coerceIn(4, 8))
    }

    fun noteActivity() {
        lastInteractionMillis = System.currentTimeMillis()
    }

    fun reorderApp(packageName: String, delta: Int) {
        val currentOrder = orderedVisibleApps.map { it.packageName }.toMutableList()
        val idx = currentOrder.indexOf(packageName)
        if (idx < 0) return
        val nextIdx = (idx + delta).coerceIn(0, currentOrder.lastIndex)
        if (idx == nextIdx) return
        val item = currentOrder.removeAt(idx)
        currentOrder.add(nextIdx, item)
        onUpdateConfig(config.copy(pinnedPackages = currentOrder.take(12)))
    }

    BackHandler(
        enabled = isScreensaverActive || showOptimizerHub || showCustomize || showAllAppsSheet || showInputsPopup ||
            contextMenuApp != null || movingPackage != null || config.backOpensClock
    ) {
        noteActivity()
        when {
            isScreensaverActive -> manualScreensaver = false
            showOptimizerHub -> showOptimizerHub = false
            movingPackage != null -> movingPackage = null
            contextMenuApp != null -> contextMenuApp = null
            showInputsPopup -> showInputsPopup = false
            showAllAppsSheet -> showAllAppsSheet = false
            showCustomize -> showCustomize = false
            config.backOpensClock -> manualScreensaver = true
        }
    }

    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent {
                    noteActivity()
                    false
                }
        ) {
            LauncherBackdropLayer(
                canvasColor = themeCanvas,
                primaryGlow = accent,
                shelfGlow = shelfGlow,
                theme = activeWallpaper,
                customWallpaper = customWallpaperBitmap,
                skyIntensity = config.skyIntensity,
                nowMillis = nowMillis,
                blurEnabled = config.wallpaperBlurEnabled && Build.VERSION.SDK_INT >= 31,
                dimPercent = if (isScreensaverActive && config.clockWallpaper) config.clockWallpaperDim else config.backdropDimPercent,
                reducedMotion = config.reducedMotion
            )

            if (isScreensaverActive) {
                AmbientClockScreensaverOverlay(
                    themeTitle = activeUpstream?.title ?: activeWallpaper.title,
                    accent = accent,
                    nowMillis = nowMillis,
                    clock24Hour = config.clock24Hour,
                    reducedMotion = config.reducedMotion,
                    onWake = {
                        manualScreensaver = false
                        noteActivity()
                    }
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(horizontal = (34 * tvScale).dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TopHeaderBar(
                        config = config,
                        accent = accent,
                        nowMillis = nowMillis,
                        networkSnapshot = networkSnapshot,
                        systemStrip = systemStrip,
                        hiddenCount = config.hiddenPackages.size,
                        festival = activeFestival,
                        captionText = activeCaptionText,
                        onOpenInputs = { noteActivity(); showInputsPopup = true },
                        onOpenNetwork = { noteActivity(); onOpenNetworkSettings() },
                        onToggleAllApps = { noteActivity(); showAllAppsSheet = !showAllAppsSheet },
                        onOpenOptimizer = { noteActivity(); showOptimizerHub = true },
                        onOpenAmbient = { noteActivity(); manualScreensaver = true },
                        onOpenCustomize = { noteActivity(); showCustomize = true },
                        onOpenTvSettings = { noteActivity(); onOpenTvSettings() }
                    )

                    if (movingPackage != null || statusNotice != null) {
                        val bannerMsg = if (movingPackage != null) {
                            val label = visibleApps.firstOrNull { it.packageName == movingPackage }?.label ?: "App"
                            "Moving $label: Use Left/Right arrows to reorder, OK or Back to drop"
                        } else {
                            statusNotice.orEmpty()
                        }
                        Surface(
                            color = accent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = bannerMsg,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (config.layoutStyle) {
                            LauncherLayoutStyle.FOCUS_DOCK -> {
                                FocusDockLayout(
                                    config = config,
                                    dockApps = dockApps,
                                    gridApps = orderedVisibleApps,
                                    focusedApp = focusedApp,
                                    movingPackage = movingPackage,
                                    accent = accent,
                                    corner = cornerRadius,
                                    onFocusApp = { noteActivity(); focusedApp = it },
                                    onLaunchApp = { pkg ->
                                        noteActivity()
                                        if (movingPackage != null) {
                                            movingPackage = null
                                        } else {
                                            onLaunchApp(pkg)
                                        }
                                    },
                                    onOpenContext = { contextMenuApp = it },
                                    onReorder = ::reorderApp
                                )
                            }

                            LauncherLayoutStyle.ATELIER_GRID -> {
                                AtelierGridLayout(
                                    config = config,
                                    apps = orderedVisibleApps,
                                    movingPackage = movingPackage,
                                    accent = accent,
                                    corner = cornerRadius,
                                    onFocusApp = { noteActivity(); focusedApp = it },
                                    onLaunchApp = { pkg ->
                                        noteActivity()
                                        if (movingPackage != null) movingPackage = null else onLaunchApp(pkg)
                                    },
                                    onOpenContext = { contextMenuApp = it },
                                    onReorder = ::reorderApp
                                )
                            }

                            LauncherLayoutStyle.CINEMA_HORIZON -> {
                                CinemaHorizonLayout(
                                    config = config,
                                    apps = dockApps,
                                    focusedApp = focusedApp,
                                    movingPackage = movingPackage,
                                    accent = accent,
                                    corner = cornerRadius,
                                    onFocusApp = { noteActivity(); focusedApp = it },
                                    onLaunchApp = { pkg ->
                                        noteActivity()
                                        if (movingPackage != null) movingPackage = null else onLaunchApp(pkg)
                                    },
                                    onOpenContext = { contextMenuApp = it },
                                    onReorder = ::reorderApp
                                )
                            }

                            LauncherLayoutStyle.SIDE_RAIL -> {
                                val railApps = when (railSection) {
                                    1 -> orderedVisibleApps.filter { it.packageName in config.favoritePackages }.ifEmpty { dockApps }
                                    2 -> orderedVisibleApps.filter { it.isLeanback }.ifEmpty { orderedVisibleApps }
                                    else -> orderedVisibleApps
                                }
                                SideRailLayout(
                                    config = config,
                                    apps = railApps,
                                    railSection = railSection,
                                    movingPackage = movingPackage,
                                    accent = accent,
                                    corner = cornerRadius,
                                    onSelectSection = { noteActivity(); railSection = it },
                                    onOpenOptimizer = { noteActivity(); showOptimizerHub = true },
                                    onOpenLibrary = { noteActivity(); showAllAppsSheet = true },
                                    onOpenCustomize = { noteActivity(); showCustomize = true },
                                    onOpenTvSettings = { noteActivity(); onOpenTvSettings() },
                                    onFocusApp = { noteActivity(); focusedApp = it },
                                    onLaunchApp = { pkg ->
                                        noteActivity()
                                        if (movingPackage != null) movingPackage = null else onLaunchApp(pkg)
                                    },
                                    onOpenContext = { contextMenuApp = it },
                                    onReorder = ::reorderApp
                                )
                            }

                            LauncherLayoutStyle.COMPACT_BAR -> {
                                CompactBarLayout(
                                    config = config,
                                    pinnedApps = dockApps,
                                    allApps = orderedVisibleApps,
                                    movingPackage = movingPackage,
                                    accent = accent,
                                    corner = cornerRadius,
                                    onFocusApp = { noteActivity(); focusedApp = it },
                                    onLaunchApp = { pkg ->
                                        noteActivity()
                                        if (movingPackage != null) movingPackage = null else onLaunchApp(pkg)
                                    },
                                    onOpenContext = { contextMenuApp = it },
                                    onReorder = ::reorderApp
                                )
                            }
                        }
                    }
                }
            }

            if (showInputsPopup && !isScreensaverActive) {
                InputsModalOverlay(
                    inputs = hardwareInputs,
                    accent = accent,
                    onSelectInput = { inputId ->
                        noteActivity()
                        showInputsPopup = false
                        onLaunchHardwareInput(inputId)
                    },
                    onOpenTvSettings = {
                        showInputsPopup = false
                        onOpenTvSettings()
                    },
                    onClose = { showInputsPopup = false }
                )
            }

            if (contextMenuApp != null && !isScreensaverActive) {
                val target = contextMenuApp!!
                val isFav = target.packageName in config.favoritePackages
                TileContextMenuOverlay(
                    app = target,
                    isFavorite = isFav,
                    accent = accent,
                    onMove = {
                        contextMenuApp = null
                        movingPackage = target.packageName
                    },
                    onToggleFavorite = {
                        val nextFavs = if (isFav) config.favoritePackages - target.packageName else config.favoritePackages + target.packageName
                        val nextPinned = if (isFav) config.pinnedPackages else (listOf(target.packageName) + config.pinnedPackages).distinct()
                        onUpdateConfig(config.copy(favoritePackages = nextFavs, pinnedPackages = nextPinned))
                        contextMenuApp = null
                        statusNotice = if (isFav) "Removed ${target.label} from favorites" else "Pinned ${target.label} to favorites"
                    },
                    onHideFromHome = {
                        onUpdateConfig(
                            config.copy(
                                hiddenPackages = (config.hiddenPackages + target.packageName).distinct(),
                                pinnedPackages = config.pinnedPackages - target.packageName,
                                favoritePackages = config.favoritePackages - target.packageName
                            )
                        )
                        contextMenuApp = null
                        statusNotice = "${target.label} hidden from Home. Restore anytime in App Library."
                    },
                    onAppInfo = {
                        contextMenuApp = null
                        onOpenAppInfo(target.packageName)
                    },
                    onClose = { contextMenuApp = null }
                )
            }

            if (showAllAppsSheet && !isScreensaverActive) {
                AllAppsLibraryOverlay(
                    apps = apps,
                    config = config,
                    accent = accent,
                    corner = cornerRadius,
                    onClose = { noteActivity(); showAllAppsSheet = false },
                    onLaunchApp = { pkg ->
                        noteActivity()
                        showAllAppsSheet = false
                        onLaunchApp(pkg)
                    },
                    onToggleHidden = { pkg, hide ->
                        val nextHidden = if (hide) config.hiddenPackages + pkg else config.hiddenPackages - pkg
                        onUpdateConfig(config.copy(hiddenPackages = nextHidden))
                        statusNotice = if (hide) "App hidden from Home" else "App restored to Home"
                    },
                    onToggleFavorite = { pkg, fav ->
                        val nextFav = if (fav) config.favoritePackages + pkg else config.favoritePackages - pkg
                        val nextPinned = if (fav) (listOf(pkg) + config.pinnedPackages).distinct() else config.pinnedPackages
                        onUpdateConfig(config.copy(favoritePackages = nextFav, pinnedPackages = nextPinned))
                    },
                    onOpenAppInfo = onOpenAppInfo
                )
            }

            if (showCustomize && !isScreensaverActive) {
                OnTvCustomizeDrawer(
                    config = config,
                    apps = visibleApps,
                    upstreamThemes = upstreamThemes,
                    activeUpstream = activeUpstream,
                    accent = accent,
                    onUpdateConfig = { noteActivity(); onUpdateConfig(it) },
                    onPickLocalPhoto = onPickLocalWallpaper,
                    onClearLocalPhoto = onClearLocalWallpaper,
                    onOpenSystemHomeChooser = onOpenSystemHomeChooser,
                    onResetDefault = {
                        onResetConfig()
                        showCustomize = false
                        statusNotice = "Restored Obsidian Cinema defaults"
                    },
                    onClose = { noteActivity(); showCustomize = false }
                )
            }

            if (showOptimizerHub && !isScreensaverActive) {
                TvOptimizationHubOverlay(
                    accent = accent,
                    reducedMotion = config.reducedMotion,
                    systemStrip = systemStrip,
                    onLaunchApp = { pkg ->
                        showOptimizerHub = false
                        onLaunchApp(pkg)
                    },
                    onOpenAppInfo = onOpenAppInfo,
                    onClose = { noteActivity(); showOptimizerHub = false }
                )
            }
        }
    }
}

@Composable
private fun LauncherBackdropLayer(
    canvasColor: Color,
    primaryGlow: Color,
    shelfGlow: Color,
    theme: LauncherWallpaperTheme,
    customWallpaper: Bitmap?,
    skyIntensity: Int,
    nowMillis: Long,
    blurEnabled: Boolean,
    dimPercent: Int,
    reducedMotion: Boolean
) {
    val skyPalette = remember(skyIntensity, nowMillis / 60_000L) {
        if (skyIntensity <= 0) null
        else {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            SkyPaletteEngine.atMinute(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
        }
    }
    Crossfade(
        targetState = theme,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 700),
        label = "tv_wallpaper_fade"
    ) { currentTheme ->
        val resId = wallpaperDrawableFor(currentTheme)
        val photoModifier = if (blurEnabled && Build.VERSION.SDK_INT >= 31) {
            Modifier.fillMaxSize().blur(18.dp)
        } else {
            Modifier.fillMaxSize()
        }
        Box(modifier = Modifier.fillMaxSize().background(canvasColor)) {
            when {
                customWallpaper != null -> {
                    Image(
                        bitmap = customWallpaper.asImageBitmap(),
                        contentDescription = "Wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = photoModifier
                    )
                }
                resId != null -> {
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = currentTheme.title,
                        contentScale = ContentScale.Crop,
                        modifier = photoModifier
                    )
                }
                skyPalette != null -> {
                    val alphaScale = (skyIntensity / 100f).coerceIn(0.15f, 1f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color(skyPalette.topArgb).copy(alpha = alphaScale),
                                    Color(skyPalette.midArgb).copy(alpha = alphaScale),
                                    Color(skyPalette.bottomArgb).copy(alpha = alphaScale)
                                )
                            )
                        )
                        if (skyPalette.sunAlpha > 0) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(skyPalette.bottomArgb).copy(alpha = (skyPalette.sunAlpha / 255f) * 0.45f), Color.Transparent),
                                    center = Offset(size.width * skyPalette.sunX, size.height * 0.85f),
                                    radius = size.maxDimension * 0.55f
                                )
                            )
                        }
                    }
                }
                else -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(color = canvasColor)
                        if (currentTheme != LauncherWallpaperTheme.PURE_OLED) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(currentTheme.primaryGlowHex).copy(alpha = 0.25f), Color.Transparent),
                                    center = Offset(size.width * 0.2f, size.height * 0.22f),
                                    radius = size.maxDimension * 0.62f
                                )
                            )
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(currentTheme.secondaryGlowHex).copy(alpha = 0.20f), Color.Transparent),
                                    center = Offset(size.width * 0.85f, size.height * 0.78f),
                                    radius = size.maxDimension * 0.56f
                                )
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.035f),
                                radius = size.height * 0.72f,
                                center = Offset(size.width * 0.76f, size.height * 0.28f),
                                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }

            // Soft top/bottom readability vignette + subtle focused artwork spotlight
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(shelfGlow.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.25f, size.height * 0.52f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.44f),
                        0.45f to Color.Black.copy(alpha = 0.08f),
                        1.0f to Color.Black.copy(alpha = 0.68f)
                    )
                )
            }

            val dimAlpha = (dimPercent.coerceIn(0, 75) / 100f)
            if (dimAlpha > 0f) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
            }
        }
    }
}

@Composable
private fun AmbientClockScreensaverOverlay(
    themeTitle: String,
    accent: Color,
    nowMillis: Long,
    clock24Hour: Boolean,
    reducedMotion: Boolean,
    onWake: () -> Unit
) {
    var driftIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            while (true) {
                delay(20_000L)
                driftIndex = (driftIndex + 1) % 5
            }
        }
    }
    val driftTargets = remember {
        listOf(
            0.dp to 0.dp,
            48.dp to (-24).dp,
            (-42).dp to (-18).dp,
            34.dp to 22.dp,
            (-36).dp to 14.dp
        )
    }
    val (tx, ty) = driftTargets[driftIndex]
    val offsetX by animateDpAsState(
        targetValue = tx,
        animationSpec = if (reducedMotion) snap() else tween(1600),
        label = "oled_drift_x"
    )
    val offsetY by animateDpAsState(
        targetValue = ty,
        animationSpec = if (reducedMotion) snap() else tween(1600),
        label = "oled_drift_y"
    )

    val timePattern = if (clock24Hour) "HH:mm" else "h:mm"
    val timeText = remember(nowMillis / 1000L, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(nowMillis))
    }
    val amPm = remember(nowMillis / 1000L, clock24Hour) {
        if (clock24Hour) "" else SimpleDateFormat("a", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis / 60000L) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onWake
            )
            .focusable()
            .padding(64.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Column(
            modifier = Modifier.offset(x = offsetX, y = offsetY),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = timeText,
                    color = Color.White,
                    fontSize = 84.sp,
                    fontFamily = OutfitTvFont,
                    fontWeight = FontWeight.ExtraLight,
                    letterSpacing = (-2).sp
                )
                if (amPm.isNotEmpty()) {
                    Text(
                        text = amPm,
                        color = accent,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }
            }
            Text(
                text = dateText,
                color = Color(0xFFD6E0EA),
                fontSize = 22.sp,
                fontWeight = FontWeight.Normal
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x28FFFFFF))
                    .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "$themeTitle | Press OK or Back to wake",
                    color = Color(0xFFEDF2F7),
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun TopHeaderBar(
    config: TvLauncherConfig,
    accent: Color,
    nowMillis: Long,
    networkSnapshot: TvNetworkSnapshot,
    systemStrip: TvSystemStrip?,
    hiddenCount: Int,
    festival: ActiveFestivalSkin,
    captionText: String?,
    onOpenInputs: () -> Unit,
    onOpenNetwork: () -> Unit,
    onToggleAllApps: () -> Unit,
    onOpenOptimizer: () -> Unit,
    onOpenAmbient: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenTvSettings: () -> Unit
) {
    val halloween = festival.isActiveToday && festival.isHalloween
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ClockWidget(
                config = config,
                accent = accent,
                nowMillis = nowMillis,
                festival = festival,
                systemStrip = systemStrip
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    TvActionPill(
                        label = "Optimize TV",
                        iconOnly = config.iconOnlyControls,
                        icon = Icons.Rounded.CleaningServices,
                        accent = accent,
                        glassStyle = config.glassStyle,
                        reducedMotion = config.reducedMotion,
                        onClick = onOpenOptimizer
                    )
                }
                if (config.showInputsPill) {
                    item {
                        TvActionPill(
                            label = "Inputs",
                            iconOnly = config.iconOnlyControls || config.iconOnlyInputs,
                            icon = Icons.AutoMirrored.Rounded.Input,
                            accent = accent,
                            glassStyle = config.glassStyle,
                            reducedMotion = config.reducedMotion,
                            customDrawableRes = if (halloween) R.drawable.halloween_bat else null,
                            onClick = onOpenInputs
                        )
                    }
                }
                if (config.showNetworkPill) {
                    item {
                        TvActionPill(
                            label = networkSnapshot.label,
                            iconOnly = config.iconOnlyControls,
                            icon = if (networkSnapshot.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            accent = accent,
                            glassStyle = config.glassStyle,
                            reducedMotion = config.reducedMotion,
                            customDrawableRes = if (halloween) {
                                if (networkSnapshot.isConnected) R.drawable.halloween_pumpkin_lit else R.drawable.halloween_pumpkin_dark
                            } else null,
                            onClick = onOpenNetwork
                        )
                    }
                }
                item {
                    TvActionPill(
                        label = if (hiddenCount > 0) "Library (+$hiddenCount)" else "Library",
                        iconOnly = config.iconOnlyControls,
                        icon = Icons.Rounded.Apps,
                        accent = accent,
                        glassStyle = config.glassStyle,
                        reducedMotion = config.reducedMotion,
                        onClick = onToggleAllApps
                    )
                }
                item {
                    TvActionPill(
                        label = "Ambient",
                        iconOnly = config.iconOnlyControls,
                        icon = Icons.Rounded.Bedtime,
                        accent = accent,
                        glassStyle = config.glassStyle,
                        reducedMotion = config.reducedMotion,
                        onClick = onOpenAmbient
                    )
                }
                item {
                    TvActionPill(
                        label = "Customize",
                        iconOnly = config.iconOnlyControls,
                        icon = Icons.Rounded.Tune,
                        accent = accent,
                        glassStyle = config.glassStyle,
                        reducedMotion = config.reducedMotion,
                        onClick = onOpenCustomize
                    )
                }
                item {
                    TvActionPill(
                        label = "Settings",
                        iconOnly = config.iconOnlyControls,
                        icon = Icons.Rounded.Settings,
                        accent = accent,
                        glassStyle = config.glassStyle,
                        reducedMotion = config.reducedMotion,
                        customDrawableRes = if (halloween) R.drawable.halloween_ghost else null,
                        onClick = onOpenTvSettings
                    )
                }
            }
        }

        if (!captionText.isNullOrBlank()) {
            Text(
                text = captionText,
                color = Color(0xCCDAE4EE),
                fontSize = 11.sp,
                fontFamily = OutfitTvFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
private fun ClockWidget(
    config: TvLauncherConfig,
    accent: Color,
    nowMillis: Long,
    festival: ActiveFestivalSkin,
    systemStrip: TvSystemStrip?
) {
    val cal = remember(nowMillis / 60000L) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val greeting = if (festival.isActiveToday && !festival.greetingOverride.isNullOrBlank()) {
        festival.greetingOverride!!
    } else {
        when (cal.get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "MORNING"
            in 12..16 -> "AFTERNOON"
            in 17..21 -> "EVENING"
            else -> "LATE NIGHT"
        }
    }
    val dateColor = if (config.headerWhite) Color.White else Color(0xFFD6E0EA)
    val timePattern = if (config.clock24Hour) "HH:mm" else "h:mm a"
    val timeText = remember(nowMillis / 1000L, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis / 60000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    when (config.clockStyle) {
        LauncherClockStyle.HIDDEN -> {
            TvBrandPill(accent = accent, label = config.themeName)
        }

        LauncherClockStyle.TOP_PILL -> {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brush.linearGradient(listOf(Color(0x46FFFFFF), Color(0x18FFFFFF))))
                    .border(1.dp, Brush.linearGradient(listOf(Color(0x80FFFFFF), Color(0x20FFFFFF))), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
                Text(timeText, color = Color.White, fontSize = 18.sp, fontFamily = OutfitTvFont, fontWeight = FontWeight.SemiBold)
                if (config.showDate) {
                    Text(dateText, color = dateColor, fontSize = 13.sp, fontFamily = OutfitTvFont)
                }
                if (config.showSystemStrip && systemStrip != null) {
                    Text("| ${systemStrip.formatSummary()}", color = Color(0xFFA9B7C6), fontSize = 11.sp)
                }
            }
        }

        LauncherClockStyle.MONO_TABULAR -> {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = timeText,
                        color = Color.White,
                        fontSize = 26.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium
                    )
                    if (config.showGreeting) {
                        Text(
                            text = greeting,
                            color = accent,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.4.sp
                        )
                    }
                }
                if (config.showDate) {
                    Text(dateText, color = dateColor, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
                if (config.showSystemStrip && systemStrip != null) {
                    Text(systemStrip.formatSummary(), color = Color(0xFF94A3B8), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        LauncherClockStyle.EDITORIAL_LARGE -> {
            Column {
                if (config.showGreeting) {
                    Text(
                        text = greeting,
                        color = accent,
                        fontSize = 11.sp,
                        fontFamily = OutfitTvFont,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = timeText,
                    color = Color.White,
                    fontSize = 36.sp,
                    fontFamily = OutfitTvFont,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1).sp
                )
                if (config.showDate) {
                    Text(
                        text = dateText,
                        color = dateColor,
                        fontSize = 13.sp,
                        fontFamily = OutfitTvFont,
                        fontWeight = FontWeight.Normal
                    )
                }
                if (config.showSystemStrip && systemStrip != null) {
                    Text(
                        text = systemStrip.formatSummary(),
                        color = Color(0xFFA9B7C6),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TvBrandPill(accent: Color, label: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x36FFFFFF))
            .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontFamily = OutfitTvFont,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun TvActionPill(
    label: String,
    iconOnly: Boolean,
    icon: ImageVector,
    accent: Color,
    glassStyle: LauncherGlassStyle,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    customDrawableRes: Int? = null
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && !reducedMotion) 1.07f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(),
        label = "pill_scale"
    )
    val shape = RoundedCornerShape(50)
    val fillBrush = when {
        focused -> Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.85f)))
        glassStyle == LauncherGlassStyle.MATTE_SLATE -> Brush.linearGradient(listOf(Color(0xD9151B23), Color(0xC00E1319)))
        else -> Brush.linearGradient(listOf(Color(0x58121A24), Color(0x380B1016)))
    }
    val rimBrush = if (focused) {
        Brush.linearGradient(listOf(Color.White, Color.White.copy(alpha = 0.7f)))
    } else {
        Brush.linearGradient(listOf(Color(0x80FFFFFF), Color(0x20FFFFFF)))
    }

    Surface(
        modifier = Modifier
            .scale(scale)
            .clip(shape)
            .background(fillBrush, shape)
            .border(1.dp, rimBrush, shape)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        color = Color.Transparent,
        shape = shape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (iconOnly) 10.dp else 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (customDrawableRes != null) {
                Image(
                    painter = painterResource(id = customDrawableRes),
                    contentDescription = label,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (focused) Color(0xFF04140D) else Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
            if (!iconOnly) {
                Text(
                    text = label,
                    color = if (focused) Color(0xFF04140D) else Color.White,
                    fontSize = 12.sp,
                    fontFamily = OutfitTvFont,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassDockWrapper(
    config: TvLauncherConfig,
    accent: Color,
    corner: Dp,
    content: @Composable () -> Unit
) {
    if (!config.showDockBand || (config.glassStyle == LauncherGlassStyle.MATTE_SLATE && !config.glassSurface)) {
        content()
        return
    }
    val alphaFactor = (config.dockOpacityPercent / 100f).coerceIn(0.15f, 0.90f)
    val bandShape = RoundedCornerShape(corner + 6.dp)
    val surfaceTint = Color(config.theme.surfaceHex)
    val fillBrush = when (config.glassStyle) {
        LauncherGlassStyle.CRYSTAL_RIM -> Brush.linearGradient(listOf(Color(0x2AFFFFFF), surfaceTint.copy(alpha = 0.45f)))
        LauncherGlassStyle.MATTE_SLATE -> Brush.linearGradient(
            listOf(surfaceTint.copy(alpha = alphaFactor), surfaceTint.copy(alpha = (alphaFactor + 0.1f).coerceAtMost(0.95f)))
        )
        else -> Brush.linearGradient(
            listOf(
                surfaceTint.copy(alpha = 0.58f * alphaFactor + 0.22f),
                Color.White.copy(alpha = 0.10f * alphaFactor + 0.04f)
            )
        )
    }
    val rimBrush = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.62f),
            accent.copy(alpha = 0.36f),
            Color.White.copy(alpha = 0.14f)
        )
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(bandShape)
            .background(fillBrush, bandShape)
            .border(1.2.dp, rimBrush, bandShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(Brush.verticalGradient(listOf(Color(0x1CFFFFFF), Color.Transparent)))
        )
        Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            content()
        }
    }
}

@Composable
private fun FocusDockLayout(
    config: TvLauncherConfig,
    dockApps: List<TvInstalledApp>,
    gridApps: List<TvInstalledApp>,
    focusedApp: TvInstalledApp?,
    movingPackage: String?,
    accent: Color,
    corner: Dp,
    onFocusApp: (TvInstalledApp) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenContext: (TvInstalledApp) -> Unit,
    onReorder: (String, Int) -> Unit
) {
    if (!config.dockRow) {
        AtelierGridLayout(
            config = config,
            apps = gridApps,
            movingPackage = movingPackage,
            accent = accent,
            corner = corner,
            onFocusApp = onFocusApp,
            onLaunchApp = onLaunchApp,
            onOpenContext = onOpenContext,
            onReorder = onReorder
        )
        return
    }
    val cfgHeight = LocalConfiguration.current.screenHeightDp
    val baseTileWidth = (cfgHeight * 0.30f).coerceIn(124f, 182f)
    val tileWidth = (baseTileWidth * (config.tileScalePercent / 100f)).dp
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = if (config.dockPosition == LauncherDockPosition.TOP_SHELF) {
            Arrangement.Top
        } else {
            Arrangement.SpaceBetween
        }
    ) {
        if (config.dockPosition == LauncherDockPosition.BOTTOM) {
            Spacer(Modifier.weight(1f))
        }
        if (config.featuredSectionEnabled && focusedApp != null) {
            Column(modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)) {
                Text(
                    text = focusedApp.label,
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (focusedApp.isLeanback) "TV Application" else "Installed App",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        LiquidGlassDockWrapper(config = config, accent = accent, corner = corner) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(config.gridSpacingDp.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(dockApps, key = { it.packageName }) { app ->
                    TvAppTile(
                        app = app,
                        config = config,
                        isMoving = movingPackage == app.packageName,
                        dimmedForMove = movingPackage != null && movingPackage != app.packageName,
                        accent = accent,
                        corner = corner,
                        modifier = Modifier.width(tileWidth),
                        onFocus = { onFocusApp(app) },
                        onClick = { onLaunchApp(app.packageName) },
                        onLongClick = { onOpenContext(app) },
                        onMoveStep = { delta -> onReorder(app.packageName, delta) }
                    )
                }
            }
        }
        if (config.dockPosition != LauncherDockPosition.BOTTOM && gridApps.size > dockApps.size) {
            Spacer(Modifier.height(14.dp))
            AtelierGridLayout(
                config = config,
                apps = gridApps,
                movingPackage = movingPackage,
                accent = accent,
                corner = corner,
                onFocusApp = onFocusApp,
                onLaunchApp = onLaunchApp,
                onOpenContext = onOpenContext,
                onReorder = onReorder
            )
        } else if (config.dockPosition == LauncherDockPosition.FLOATING_CENTER) {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun AtelierGridLayout(
    config: TvLauncherConfig,
    apps: List<TvInstalledApp>,
    movingPackage: String?,
    accent: Color,
    corner: Dp,
    onFocusApp: (TvInstalledApp) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenContext: (TvInstalledApp) -> Unit,
    onReorder: (String, Int) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(config.columnsCount.coerceIn(1, 8)),
        horizontalArrangement = Arrangement.spacedBy(config.gridSpacingDp.dp),
        verticalArrangement = Arrangement.spacedBy(config.gridSpacingDp.dp),
        contentPadding = PaddingValues(vertical = 6.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(apps, key = { it.packageName }) { app ->
            TvAppTile(
                app = app,
                config = config,
                isMoving = movingPackage == app.packageName,
                dimmedForMove = movingPackage != null && movingPackage != app.packageName,
                accent = accent,
                corner = corner,
                modifier = Modifier.fillMaxWidth(),
                onFocus = { onFocusApp(app) },
                onClick = { onLaunchApp(app.packageName) },
                onLongClick = { onOpenContext(app) },
                onMoveStep = { delta -> onReorder(app.packageName, delta) }
            )
        }
    }
}

@Composable
private fun CinemaHorizonLayout(
    config: TvLauncherConfig,
    apps: List<TvInstalledApp>,
    focusedApp: TvInstalledApp?,
    movingPackage: String?,
    accent: Color,
    corner: Dp,
    onFocusApp: (TvInstalledApp) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenContext: (TvInstalledApp) -> Unit,
    onReorder: (String, Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val stageShape = RoundedCornerShape(corner + 4.dp)
        val stageTint = Color(config.theme.surfaceHex)
        val stageFill = if (config.glassSurface && config.glassStyle != LauncherGlassStyle.MATTE_SLATE) {
            Brush.linearGradient(listOf(stageTint.copy(alpha = 0.72f), Color(0x480A0E14)))
        } else {
            Brush.linearGradient(listOf(stageTint.copy(alpha = 0.90f), Color(0xDF0B1016)))
        }
        val stageRim = Brush.linearGradient(listOf(Color(0x88FFFFFF), accent.copy(alpha = 0.48f), Color(0x20FFFFFF)))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(stageShape)
                .background(stageFill, stageShape)
                .border(1.2.dp, stageRim, stageShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "READY TO WATCH",
                        color = accent,
                        fontSize = 11.sp,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = focusedApp?.label ?: "Select an Application",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = focusedApp?.packageName ?: "Clean TV home without sponsored rows.",
                        color = Color(0xFFD0D9E2),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    focusedApp?.let { target ->
                        TvActionPill(
                            label = "Launch App",
                            iconOnly = false,
                            icon = Icons.Rounded.PlayArrow,
                            accent = accent,
                            glassStyle = config.glassStyle,
                            reducedMotion = config.reducedMotion,
                            onClick = { onLaunchApp(target.packageName) }
                        )
                    }
                }
                focusedApp?.banner?.let { bannerImg ->
                    Image(
                        bitmap = bannerImg,
                        contentDescription = focusedApp.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(232.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(corner))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(corner))
                    )
                }
            }
        }

        LiquidGlassDockWrapper(config = config, accent = accent, corner = corner) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    TvAppTile(
                        app = app,
                        config = config,
                        isMoving = movingPackage == app.packageName,
                        dimmedForMove = movingPackage != null && movingPackage != app.packageName,
                        accent = accent,
                        corner = corner,
                        modifier = Modifier.width(156.dp),
                        onFocus = { onFocusApp(app) },
                        onClick = { onLaunchApp(app.packageName) },
                        onLongClick = { onOpenContext(app) },
                        onMoveStep = { delta -> onReorder(app.packageName, delta) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SideRailLayout(
    config: TvLauncherConfig,
    apps: List<TvInstalledApp>,
    railSection: Int,
    movingPackage: String?,
    accent: Color,
    corner: Dp,
    onSelectSection: (Int) -> Unit,
    onOpenOptimizer: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenTvSettings: () -> Unit,
    onFocusApp: (TvInstalledApp) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenContext: (TvInstalledApp) -> Unit,
    onReorder: (String, Int) -> Unit
) {
    val railShape = RoundedCornerShape(corner)
    val railBrush = if (config.glassSurface && config.glassStyle != LauncherGlassStyle.MATTE_SLATE) {
        Brush.linearGradient(listOf(Color(0xAE0D151F), Color(0x90080D14)))
    } else {
        Brush.linearGradient(listOf(Color(0xE011161D), Color(0xE00C1016)))
    }
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Box(
            modifier = Modifier
                .width(214.dp)
                .fillMaxHeight()
                .clip(railShape)
                .background(railBrush, railShape)
                .border(1.dp, Brush.linearGradient(listOf(Color(0x70FFFFFF), Color(0x18FFFFFF))), railShape)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple(0, "All Apps", Icons.Rounded.Apps),
                    Triple(1, "Favorites", Icons.Rounded.Star),
                    Triple(2, "TV Apps", Icons.Rounded.Tv)
                ).forEach { (idx, label, icon) ->
                    RailNavItem(
                        label = label,
                        icon = icon,
                        selected = railSection == idx,
                        accent = accent,
                        onClick = { onSelectSection(idx) }
                    )
                }
                Spacer(Modifier.weight(1f))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                RailNavItem("Optimize TV", Icons.Rounded.CleaningServices, false, accent, onOpenOptimizer)
                RailNavItem("App Library", Icons.Rounded.PhotoLibrary, false, accent, onOpenLibrary)
                RailNavItem("Customize", Icons.Rounded.Tune, false, accent, onOpenCustomize)
                RailNavItem("TV Settings", Icons.Rounded.Settings, false, accent, onOpenTvSettings)
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            AtelierGridLayout(
                config = config.copy(columnsCount = (config.columnsCount - 1).coerceAtLeast(3)),
                apps = apps,
                movingPackage = movingPackage,
                accent = accent,
                corner = corner,
                onFocusApp = onFocusApp,
                onLaunchApp = onLaunchApp,
                onOpenContext = onOpenContext,
                onReorder = onReorder
            )
        }
    }
}

@Composable
private fun RailNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        focused -> accent
        selected -> Color(0xAA0C1722)
        else -> Color.Transparent
    }
    val fg = when {
        focused -> Color(0xFF04140D)
        selected -> Color.White
        else -> Color(0xFFE2E8F0)
    }
    val iconTint = when {
        focused -> Color(0xFF04140D)
        selected -> accent
        else -> Color(0xFFE2E8F0)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        color = bg,
        border = if (selected && !focused) BorderStroke(1.dp, accent.copy(alpha = 0.55f)) else null,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            Text(label, color = fg, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
        }
    }
}

@Composable
private fun CompactBarLayout(
    config: TvLauncherConfig,
    pinnedApps: List<TvInstalledApp>,
    allApps: List<TvInstalledApp>,
    movingPackage: String?,
    accent: Color,
    corner: Dp,
    onFocusApp: (TvInstalledApp) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenContext: (TvInstalledApp) -> Unit,
    onReorder: (String, Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Pinned Favorites",
            color = accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        LiquidGlassDockWrapper(config = config, accent = accent, corner = corner) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(pinnedApps, key = { "pin_${it.packageName}" }) { app ->
                    TvAppTile(
                        app = app,
                        config = config,
                        isMoving = movingPackage == app.packageName,
                        dimmedForMove = movingPackage != null && movingPackage != app.packageName,
                        accent = accent,
                        corner = corner,
                        modifier = Modifier.width(142.dp),
                        onFocus = { onFocusApp(app) },
                        onClick = { onLaunchApp(app.packageName) },
                        onLongClick = { onOpenContext(app) },
                        onMoveStep = { delta -> onReorder(app.packageName, delta) }
                    )
                }
            }
        }
        Text(
            text = "All Installed Apps (${allApps.size})",
            color = Color(0xFFD0D9E2),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(modifier = Modifier.weight(1f)) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(config.columnsCount.coerceAtLeast(4)),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(allApps, key = { "all_${it.packageName}" }) { app ->
                    TvAppTile(
                        app = app,
                        config = config,
                        isMoving = movingPackage == app.packageName,
                        dimmedForMove = movingPackage != null && movingPackage != app.packageName,
                        accent = accent,
                        corner = corner,
                        modifier = Modifier.fillMaxWidth(),
                        onFocus = { onFocusApp(app) },
                        onClick = { onLaunchApp(app.packageName) },
                        onLongClick = { onOpenContext(app) },
                        onMoveStep = { delta -> onReorder(app.packageName, delta) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvAppTile(
    app: TvInstalledApp,
    config: TvLauncherConfig,
    isMoving: Boolean,
    dimmedForMove: Boolean,
    accent: Color,
    corner: Dp,
    modifier: Modifier = Modifier,
    onFocus: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoveStep: (Int) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val activeHighlight = focused || isMoving
    val scale by animateFloatAsState(
        targetValue = when {
            config.reducedMotion -> 1f
            isMoving -> 1.11f
            focused -> 1.07f
            else -> 1f
        },
        animationSpec = if (config.reducedMotion) snap() else spring(),
        label = "tile_scale"
    )
    val tileShape = RoundedCornerShape(corner)
    val baseFill = Brush.linearGradient(
        listOf(Color(0xD91A222E), Color(0xD90E131B))
    )
    val activeAccent = if (isMoving) accent else accent
    val borderWidth = if (activeHighlight) {
        when (config.focusStyle) {
            LauncherFocusStyle.BOLD_RING -> 3.dp
            LauncherFocusStyle.UNDERLINE_BAR -> 1.dp
            LauncherFocusStyle.HALO_GLOW -> 2.dp
        }
    } else {
        1.dp
    }
    val borderColor = when {
        isMoving -> activeAccent
        !focused -> Color(0x28FFFFFF)
        config.focusStyle == LauncherFocusStyle.UNDERLINE_BAR -> Color(0x45FFFFFF)
        else -> activeAccent
    }
    val isFav = app.packageName in config.favoritePackages

    Column(
        modifier = modifier
            .alpha(if (dimmedForMove) 0.42f else 1f)
            .scale(scale)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (keyEvent.key == Key.Menu || keyEvent.key == Key.Bookmark) {
                    onLongClick()
                    return@onPreviewKeyEvent true
                }
                if (isMoving) {
                    when (keyEvent.key) {
                        Key.DirectionLeft -> {
                            onMoveStep(-1)
                            return@onPreviewKeyEvent true
                        }
                        Key.DirectionRight -> {
                            onMoveStep(1)
                            return@onPreviewKeyEvent true
                        }
                    }
                }
                false
            }
            .focusable()
            .combinedClickable(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            ),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(tileShape)
                .background(baseFill, tileShape)
                .border(borderWidth, borderColor, tileShape),
            contentAlignment = Alignment.Center
        ) {
            when {
                app.banner != null -> {
                    Image(
                        bitmap = app.banner,
                        contentDescription = app.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                app.icon != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.Tv,
                        contentDescription = app.label,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            if (activeHighlight && config.focusStyle == LauncherFocusStyle.HALO_GLOW) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(activeAccent.copy(alpha = 0.24f), Color.Transparent, activeAccent.copy(alpha = 0.14f))
                            )
                        )
                )
            }

            if (isFav) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(0x99080E14)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Favorite",
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        if (activeHighlight && config.focusStyle == LauncherFocusStyle.UNDERLINE_BAR) {
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent)
            )
        }

        if (config.showAppLabels || activeHighlight) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = app.label,
                color = if (activeHighlight) Color.White else Color(0xFFBDC8D4),
                fontSize = 12.sp,
                fontWeight = if (activeHighlight) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun InputsModalOverlay(
    inputs: List<TvHardwareInput>,
    accent: Color,
    onSelectInput: (String) -> Unit,
    onOpenTvSettings: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        TvLiquidGlassBox(
            modifier = Modifier
                .width(540.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            shape = RoundedCornerShape(22.dp),
            accentRim = accent,
            elevated = true
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TV Hardware Inputs", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    TvActionPill("Close", false, Icons.Rounded.Close, accent, LauncherGlassStyle.LIQUID_FROST, false, onClose)
                }

                if (inputs.isEmpty()) {
                    Text(
                        text = "No HDMI, AV, or Tuner passthrough inputs were reported by this device's TvInputManager service. Standard TV boxes and virtual environments do not expose external ports.",
                        color = Color(0xFFB8C4D0),
                        fontSize = 13.sp
                    )
                    OutlinedButton(onClick = onOpenTvSettings) {
                        Text("Open Android TV Settings", color = Color.White)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(260.dp)
                    ) {
                        items(inputs, key = { it.id }) { input ->
                            Surface(
                                onClick = { onSelectInput(input.id) },
                                color = Color(0x1CFFFFFF),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (input.isConnected) accent.copy(alpha = 0.65f) else Color(0x28FFFFFF)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(input.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                        Text(input.kind, color = Color(0xFF9FB0C2), fontSize = 12.sp)
                                    }
                                    Text(
                                        text = input.stateLabel,
                                        color = if (input.isConnected) accent else Color(0xFF9FB0C2),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TileContextMenuOverlay(
    app: TvInstalledApp,
    isFavorite: Boolean,
    accent: Color,
    onMove: () -> Unit,
    onToggleFavorite: () -> Unit,
    onHideFromHome: () -> Unit,
    onAppInfo: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.66f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        TvLiquidGlassBox(
            modifier = Modifier
                .width(420.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            shape = RoundedCornerShape(22.dp),
            accentRim = accent,
            elevated = true
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(app.label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(app.packageName, color = Color(0xFF9FB0C2), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                HorizontalDivider(color = Color(0x28FFFFFF))
                ContextActionRow("Move tile (Use D-pad Left/Right)", Icons.Rounded.OpenWith, accent, onMove)
                ContextActionRow(
                    if (isFavorite) "Remove from Favorites" else "Pin to Favorites",
                    if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    accent,
                    onToggleFavorite
                )
                ContextActionRow("Remove from Home (Keep app installed)", Icons.Rounded.VisibilityOff, Color(0xFFF59E0B), onHideFromHome)
                ContextActionRow("App Info & Storage", Icons.Rounded.Info, Color(0xFF94A3B8), onAppInfo)
            }
        }
    }
}

@Composable
private fun ContextActionRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        color = if (focused) tint.copy(alpha = 0.25f) else Color(0x16FFFFFF),
        border = BorderStroke(1.dp, if (focused) tint else Color(0x22FFFFFF)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AllAppsLibraryOverlay(
    apps: List<TvInstalledApp>,
    config: TvLauncherConfig,
    accent: Color,
    corner: Dp,
    onClose: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onToggleHidden: (String, Boolean) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onOpenAppInfo: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Favorites, 2=Hidden
    var sortRecent by remember { mutableStateOf(false) }

    val filtered = remember(apps, query, filterTab, sortRecent, config.hiddenPackages, config.favoritePackages, config.recentPackages) {
        val base = apps.filter { app ->
            val matchesQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val isHidden = app.packageName in config.hiddenPackages
            val isFav = app.packageName in config.favoritePackages
            val matchesTab = when (filterTab) {
                1 -> isFav && !isHidden
                2 -> isHidden
                else -> !isHidden
            }
            matchesQuery && matchesTab
        }
        if (sortRecent) {
            base.sortedWith(
                compareBy<TvInstalledApp> {
                    val idx = config.recentPackages.indexOf(it.packageName)
                    if (idx < 0) Int.MAX_VALUE else idx
                }.thenByDescending { it.lastUpdateTime }
            )
        } else {
            base.sortedBy { it.label.lowercase() }
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = Color(0x1EFFFFFF),
        labelColor = Color(0xFFE2E8F0),
        selectedContainerColor = accent.copy(alpha = 0.28f),
        selectedLabelColor = Color.White
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEC070A0F))
            .padding(32.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "App Library (${filtered.size})",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Hide apps safely from Home or restore them with one click. Nothing is uninstalled.",
                        color = Color(0xFF9FB0C2),
                        fontSize = 12.sp
                    )
                }
                TvActionPill("Close", false, Icons.Rounded.Close, accent, LauncherGlassStyle.LIQUID_FROST, config.reducedMotion, onClose)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter apps...", color = Color(0xFF8A99AA)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color(0x38FFFFFF)
                    ),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = filterTab == 0,
                    onClick = { filterTab = 0 },
                    label = { Text("Home (${apps.count { it.packageName !in config.hiddenPackages }})") },
                    colors = chipColors
                )
                FilterChip(
                    selected = filterTab == 1,
                    onClick = { filterTab = 1 },
                    label = { Text("Favorites (${config.favoritePackages.size})") },
                    colors = chipColors
                )
                FilterChip(
                    selected = filterTab == 2,
                    onClick = { filterTab = 2 },
                    label = { Text("Hidden (${config.hiddenPackages.size})") },
                    colors = chipColors
                )
                FilterChip(
                    selected = sortRecent,
                    onClick = { sortRecent = !sortRecent },
                    label = { Text(if (sortRecent) "Sort: Recent" else "Sort: A-Z") },
                    colors = chipColors
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { "lib_${it.packageName}" }) { app ->
                    val isHidden = app.packageName in config.hiddenPackages
                    val isFav = app.packageName in config.favoritePackages
                    Surface(
                        color = Color(0x1EFFFFFF),
                        shape = RoundedCornerShape(corner),
                        border = BorderStroke(1.dp, Color(0x28FFFFFF))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvAppTile(
                                app = app,
                                config = config.copy(showAppLabels = true),
                                isMoving = false,
                                dimmedForMove = false,
                                accent = accent,
                                corner = corner,
                                modifier = Modifier.fillMaxWidth(),
                                onFocus = {},
                                onClick = { onLaunchApp(app.packageName) },
                                onLongClick = { onOpenAppInfo(app.packageName) },
                                onMoveStep = {}
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleHidden(app.packageName, !isHidden) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isHidden) "Restore" else "Hide", color = Color.White, fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = { onToggleFavorite(app.packageName, !isFav) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnTvCustomizeDrawer(
    config: TvLauncherConfig,
    apps: List<TvInstalledApp>,
    upstreamThemes: List<UpstreamThemeEntry>,
    activeUpstream: UpstreamThemeEntry?,
    accent: Color,
    onUpdateConfig: (TvLauncherConfig) -> Unit,
    onPickLocalPhoto: () -> Unit,
    onClearLocalPhoto: () -> Unit,
    onOpenSystemHomeChooser: () -> Unit,
    onResetDefault: () -> Unit,
    onClose: () -> Unit
) {
    val drawerShape = RoundedCornerShape(24.dp)
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = Color(0x1EFFFFFF),
        labelColor = Color(0xFFE2E8F0),
        selectedContainerColor = accent.copy(alpha = 0.28f),
        selectedLabelColor = Color.White
    )
    var drawerCat by remember { mutableStateOf(UpstreamThemeCategory.ALL) }
    val shownUpstream = remember(upstreamThemes, drawerCat) {
        if (drawerCat == UpstreamThemeCategory.ALL || drawerCat == UpstreamThemeCategory.TVORA_ORIGINALS || drawerCat == UpstreamThemeCategory.FAVORITES) {
            upstreamThemes
        } else {
            upstreamThemes.filter { it.category == drawerCat }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.50f)),
        contentAlignment = Alignment.CenterEnd
    ) {
        TvLiquidGlassBox(
            modifier = Modifier
                .width(500.dp)
                .fillMaxHeight()
                .padding(18.dp),
            shape = drawerShape,
            accentRim = accent,
            elevated = true
        ) {
            LazyColumn(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Customize TVORA Home", color = Color.White, fontSize = 20.sp, fontFamily = OutfitTvFont, fontWeight = FontWeight.Bold)
                            Text("${TvNightTheme.entries.size + upstreamThemes.size} themes · ${activeUpstream?.license ?: "TVORA Original"}", color = Color(0xFF9FB0C2), fontSize = 11.sp)
                        }
                        TvActionPill("Done", false, Icons.Rounded.Close, accent, config.glassStyle, config.reducedMotion, onClose)
                    }
                }

                item {
                    Text("TVORA Obsidian Originals (10)", color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TvNightTheme.entries) { nt ->
                            FilterChip(
                                selected = config.theme == nt && config.upstreamThemeSlug == null,
                                onClick = { onUpdateConfig(nt.applyPresetTo(config)) },
                                label = { Text(nt.title) },
                                colors = chipColors
                            )
                        }
                    }
                }

                item {
                    Text("CleanYourTV Themes (${upstreamThemes.size})", color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(UpstreamThemeCategory.entries.filter { it != UpstreamThemeCategory.FAVORITES && it != UpstreamThemeCategory.TVORA_ORIGINALS }) { cat ->
                            FilterChip(
                                selected = drawerCat == cat,
                                onClick = { drawerCat = cat },
                                label = { Text(cat.title, fontSize = 11.sp) },
                                colors = chipColors
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(shownUpstream, key = { it.id }) { ut ->
                            FilterChip(
                                selected = config.upstreamThemeSlug == ut.slug,
                                onClick = { onUpdateConfig(ut.applyTo(config)) },
                                label = { Text(ut.title) },
                                colors = chipColors
                            )
                        }
                    }
                    if (activeUpstream != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${activeUpstream.tagline} · By ${activeUpstream.author} (${activeUpstream.license})",
                            color = Color(0xFFB6C2CE),
                            fontSize = 11.sp
                        )
                        if (activeUpstream.wallpapers.size > 1) {
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(activeUpstream.wallpapers.indices.toList()) { idx ->
                                    val path = activeUpstream.wallpapers[idx]
                                    FilterChip(
                                        selected = config.upstreamWallpaperFile == path,
                                        onClick = { onUpdateConfig(config.copy(upstreamWallpaperFile = path, customWallpaperUri = null)) },
                                        label = { Text("Scene ${idx + 1}", fontSize = 11.sp) },
                                        colors = chipColors
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Launcher Layout", color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LauncherLayoutStyle.entries) { style ->
                            FilterChip(
                                selected = config.layoutStyle == style,
                                onClick = { onUpdateConfig(config.copy(layoutStyle = style)) },
                                label = { Text(style.title) },
                                colors = chipColors
                            )
                        }
                    }
                }

                item {
                    Text("Wallpaper Studio (12 + Custom Photo)", color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LauncherWallpaperTheme.entries) { wp ->
                            FilterChip(
                                selected = config.wallpaperTheme == wp && config.customWallpaperUri == null,
                                onClick = { onUpdateConfig(config.copy(wallpaperTheme = wp, customWallpaperUri = null)) },
                                label = { Text(wp.title) },
                                colors = chipColors
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onPickLocalPhoto) {
                            Text("Choose Photo", color = Color.White, fontSize = 12.sp)
                        }
                        if (config.customWallpaperUri != null) {
                            OutlinedButton(onClick = onClearLocalPhoto) {
                                Text("Clear Photo", color = Color(0xFFF59E0B), fontSize = 12.sp)
                            }
                        }
                    }
                }

                item {
                    Text("Surface Optics & Accent", color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LauncherGlassStyle.entries) { gs ->
                            FilterChip(
                                selected = config.glassStyle == gs,
                                onClick = { onUpdateConfig(config.copy(glassStyle = gs)) },
                                label = { Text(gs.title) },
                                colors = chipColors
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(LauncherAccentColor.entries) { acc ->
                            val selected = config.accentColor == acc
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(acc.argbHex))
                                    .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color.Transparent, CircleShape)
                                    .clickable { onUpdateConfig(config.copy(accentColor = acc)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LauncherCardRadius.entries) { rad ->
                            FilterChip(
                                selected = config.cardRadius == rad,
                                onClick = { onUpdateConfig(config.copy(cardRadius = rad)) },
                                label = { Text(rad.title) },
                                colors = chipColors
                            )
                        }
                    }
                }

                item {
                    Text("Focus Indicator & Clock", color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LauncherFocusStyle.entries) { fs ->
                            FilterChip(
                                selected = config.focusStyle == fs,
                                onClick = { onUpdateConfig(config.copy(focusStyle = fs)) },
                                label = { Text(fs.title) },
                                colors = chipColors
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LauncherClockStyle.entries) { cs ->
                            FilterChip(
                                selected = config.clockStyle == cs,
                                onClick = { onUpdateConfig(config.copy(clockStyle = cs)) },
                                label = { Text(cs.title) },
                                colors = chipColors
                            )
                        }
                    }
                }

                item {
                    DrawerSwitch("Floating Dock Band", config.showDockBand) { onUpdateConfig(config.copy(showDockBand = it)) }
                    DrawerSwitch("Unified App Grid (No Separate Dock)", !config.dockRow) { onUpdateConfig(config.copy(dockRow = !it)) }
                    DrawerSwitch("Wallpaper Attributions & Captions", config.wallpaperCaptions) { onUpdateConfig(config.copy(wallpaperCaptions = it)) }
                    DrawerSwitch("Back Button Opens Clock Screensaver", config.backOpensClock) { onUpdateConfig(config.copy(backOpensClock = it)) }
                    DrawerSwitch("Artwork Ambient Glow", config.ambientArtworkGlow) { onUpdateConfig(config.copy(ambientArtworkGlow = it)) }
                    DrawerSwitch("24-Hour Clock Format", config.clock24Hour) { onUpdateConfig(config.copy(clock24Hour = it)) }
                    DrawerSwitch("Greeting Header", config.showGreeting) { onUpdateConfig(config.copy(showGreeting = it)) }
                    DrawerSwitch("Compact RAM / Storage Line", config.showSystemStrip) { onUpdateConfig(config.copy(showSystemStrip = it)) }
                    DrawerSwitch("Minimal Icon-Only Top Bar", config.iconOnlyControls) { onUpdateConfig(config.copy(iconOnlyControls = it)) }
                    DrawerSwitch("Reduced Motion Mode", config.reducedMotion) { onUpdateConfig(config.copy(reducedMotion = it)) }
                    if (Build.VERSION.SDK_INT >= 31) {
                        DrawerSwitch("Hardware Backdrop Blur", config.wallpaperBlurEnabled) { onUpdateConfig(config.copy(wallpaperBlurEnabled = it)) }
                    }

                    Text("Columns: ${config.columnsCount} per row", color = Color(0xFFA9B7C6), fontSize = 12.sp)
                    Slider(
                        value = config.columnsCount.toFloat(),
                        onValueChange = { onUpdateConfig(config.copy(columnsCount = it.toInt())) },
                        valueRange = 3f..8f,
                        steps = 4,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )
                    Text("Wallpaper Dimming (${config.backdropDimPercent}%)", color = Color(0xFFA9B7C6), fontSize = 12.sp)
                    Slider(
                        value = config.backdropDimPercent.toFloat(),
                        onValueChange = { onUpdateConfig(config.copy(backdropDimPercent = it.toInt())) },
                        valueRange = 0f..90f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )
                    Text("Time-of-Day Sky Blend (${config.skyIntensity}%)", color = Color(0xFFA9B7C6), fontSize = 12.sp)
                    Slider(
                        value = config.skyIntensity.toFloat(),
                        onValueChange = { onUpdateConfig(config.copy(skyIntensity = it.toInt())) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onOpenSystemHomeChooser, modifier = Modifier.fillMaxWidth()) {
                        Text("Default Home Chooser / Restore Stock Launcher", color = Color.White, fontSize = 12.sp)
                    }
                }

                if (apps.isNotEmpty()) {
                    item {
                        Text("Pin Favorite Apps", color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    items(apps.take(10), key = { "toggle_${it.packageName}" }) { app ->
                        val isPinned = app.packageName in config.pinnedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = if (isPinned) config.pinnedPackages - app.packageName else config.pinnedPackages + app.packageName
                                    onUpdateConfig(config.copy(pinnedPackages = next))
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(app.label, color = Color.White, fontSize = 13.sp)
                            Switch(checked = isPinned, onCheckedChange = { checked ->
                                val next = if (checked) config.pinnedPackages + app.packageName else config.pinnedPackages - app.packageName
                                onUpdateConfig(config.copy(pinnedPackages = next))
                            })
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onResetDefault,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x30F43F5E), contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset to Obsidian Cinema")
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
