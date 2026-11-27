package com.codebyarnob.tvora.ui.launcher

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codebyarnob.tvora.R
import com.codebyarnob.tvora.core.model.CompatibilityAssessment
import com.codebyarnob.tvora.core.model.CustomLauncherTheme
import com.codebyarnob.tvora.core.model.LauncherAccentColor
import com.codebyarnob.tvora.core.model.LauncherCandidate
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
import com.codebyarnob.tvora.core.model.TvPackageInfo
import com.codebyarnob.tvora.core.model.UpstreamThemeCategory
import com.codebyarnob.tvora.core.model.UpstreamThemeEntry
import com.codebyarnob.tvora.core.security.CommandAllowlistValidator
import java.util.zip.ZipFile
import com.codebyarnob.tvora.data.ConnectionUiState
import com.codebyarnob.tvora.ui.components.CompatibilityBadge
import com.codebyarnob.tvora.ui.components.SectionHeader
import com.codebyarnob.tvora.ui.components.StatusPill
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.components.TvoraGroupedSurface
import com.codebyarnob.tvora.ui.theme.TvoraColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@DrawableRes
internal fun studioWallpaperRes(theme: LauncherWallpaperTheme): Int? = when (theme) {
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
fun LauncherStudioScreen(
    connectionState: ConnectionUiState,
    compatibility: CompatibilityAssessment?,
    candidates: List<LauncherCandidate>,
    installedPackages: List<TvPackageInfo>,
    draftConfig: TvLauncherConfig,
    appliedConfig: TvLauncherConfig,
    hasDraftChanges: Boolean,
    customThemes: List<CustomLauncherTheme>,
    upstreamThemes: List<UpstreamThemeEntry>,
    favoriteThemeIds: Set<String>,
    onToggleFavoriteTheme: (String) -> Unit,
    onPreviewConfig: (TvLauncherConfig) -> Unit,
    onRevertDraft: () -> Unit,
    onApplyDraft: () -> Unit,
    onResetDefault: () -> Unit,
    onSaveCustomTheme: (String) -> Unit,
    onApplyCustomTheme: (CustomLauncherTheme) -> Unit,
    onRenameCustomTheme: (String, String) -> Unit,
    onDuplicateCustomTheme: (String) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onImportThemeJson: (String) -> Unit,
    onExportThemeJson: () -> String,
    onPickLocalPhoto: (Uri) -> Unit,
    onDeployTvoraHome: (TvLauncherConfig, Boolean) -> Unit,
    onSyncTvoraHome: (TvLauncherConfig) -> Unit,
    onInstallLauncherApk: (Uri) -> Unit,
    onSetDefaultLauncher: (String) -> Unit,
    onVerifyReboot: () -> Unit,
    onOpenTvSettings: (String) -> Unit,
    onOpenRecovery: () -> Unit
) {
    val colors = TvoraColors.current
    val context = LocalContext.current
    val isConnected = connectionState is ConnectionUiState.Connected
    val connectedDevice = (connectionState as? ConnectionUiState.Connected)?.device
    val launcherEligible = compatibility?.launcherEligible == true
    val tvoraHomeInstalled = isConnected && (
        installedPackages.any { it.packageName == CommandAllowlistValidator.TVORA_LAUNCHER_PACKAGE } ||
            candidates.any { it.packageName == CommandAllowlistValidator.TVORA_LAUNCHER_PACKAGE }
        )

    var confirmComponent by remember { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CustomLauncherTheme?>(null) }
    var creditsTarget by remember { mutableStateOf<UpstreamThemeEntry?>(null) }
    var studioTab by remember { mutableIntStateOf(0) } // 0=Themes, 1=Wallpaper, 2=Layout, 3=Dock & Library, 4=Install
    var setAsDefaultOnDeploy by remember(launcherEligible) { mutableStateOf(launcherEligible) }
    val totalThemeCount = TvNightTheme.entries.size + upstreamThemes.size

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onInstallLauncherApk(uri)
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPickLocalPhoto(uri)
    }
    val themeImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { onImportThemeJson(it) }
        }
    }
    val themeExportSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportThemeJson().toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val previewAppLabels = remember(isConnected, installedPackages, draftConfig.pinnedPackages, draftConfig.hiddenPackages) {
        if (isConnected && installedPackages.isNotEmpty()) {
            val enabledApps = installedPackages.filter {
                it.isEnabled &&
                    it.packageName != CommandAllowlistValidator.TVORA_LAUNCHER_PACKAGE &&
                    it.packageName !in draftConfig.hiddenPackages
            }
            val byPkg = enabledApps.associateBy { it.packageName }
            val pinned = draftConfig.pinnedPackages.mapNotNull { byPkg[it]?.appLabel }
            val remaining = enabledApps.filter { it.packageName !in draftConfig.pinnedPackages }.map { it.appLabel }
            (pinned + remaining).take(6)
        } else {
            emptyList()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "TVORA Launcher Studio",
                    subtitle = "$totalThemeCount themes (10 TVORA Obsidian + ${upstreamThemes.size} CleanYourTV), wallpapers & live TV sync"
                )
            }

            item {
                TvStudioLivePreview(
                    config = draftConfig,
                    isConnected = isConnected,
                    isDraftPreview = hasDraftChanges,
                    previewAppLabels = previewAppLabels
                )
            }

            item {
                val tabs = listOf(
                    "Themes ($totalThemeCount)",
                    "Wallpapers",
                    "Layout & Clock",
                    "Dock & Library",
                    "TV Install"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tabs.forEachIndexed { idx, label ->
                        item {
                            FilterChip(
                                selected = studioTab == idx,
                                onClick = { studioTab = idx },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.emeraldContainer,
                                    selectedLabelColor = colors.emerald
                                )
                            )
                        }
                    }
                }
            }

            item {
                when (studioTab) {
                    0 -> NightThemesGallerySection(
                        config = draftConfig,
                        appliedConfig = appliedConfig,
                        customThemes = customThemes,
                        upstreamThemes = upstreamThemes,
                        favoriteThemeIds = favoriteThemeIds,
                        onToggleFavoriteTheme = onToggleFavoriteTheme,
                        onShowCredits = { creditsTarget = it },
                        onSelectTheme = { nt -> onPreviewConfig(nt.applyPresetTo(draftConfig)) },
                        onSelectUpstreamTheme = { ut -> onPreviewConfig(ut.applyTo(draftConfig)) },
                        onOpenSaveDialog = { showSaveDialog = true },
                        onApplyCustom = onApplyCustomTheme,
                        onRenameCustom = { renameTarget = it },
                        onDuplicateCustom = { onDuplicateCustomTheme(it.id) },
                        onDeleteCustom = { onDeleteCustomTheme(it.id) },
                        onImportJson = { themeImportPicker.launch(arrayOf("application/json", "text/plain")) },
                        onExportJson = {
                            val slug = draftConfig.themeName.lowercase().replace(" ", "_")
                            themeExportSaver.launch("tvora_$slug.json")
                        },
                        onRequestReset = { confirmReset = true }
                    )

                    1 -> WallpaperStudioSection(
                        config = draftConfig,
                        onUpdate = onPreviewConfig,
                        onPickLocalPhoto = { photoPicker.launch(arrayOf("image/*")) }
                    )

                    2 -> LayoutAndOpticsSection(
                        config = draftConfig,
                        onUpdate = onPreviewConfig
                    )

                    3 -> DockAndAppLibrarySection(
                        isConnected = isConnected,
                        installedPackages = installedPackages,
                        config = draftConfig,
                        onUpdate = onPreviewConfig
                    )

                    else -> TvInstallAndRecoverySection(
                        isConnected = isConnected,
                        launcherEligible = launcherEligible,
                        tvoraHomeInstalled = tvoraHomeInstalled,
                        compatibility = compatibility,
                        connectedDeviceHost = connectedDevice?.currentHomeComponent,
                        candidates = candidates,
                        setAsDefaultOnDeploy = setAsDefaultOnDeploy,
                        onToggleSetDefault = { setAsDefaultOnDeploy = it },
                        onDeployTvoraHome = { onDeployTvoraHome(draftConfig, setAsDefaultOnDeploy) },
                        onSyncTvoraHome = { onSyncTvoraHome(draftConfig) },
                        onPickCustomApk = { apkPicker.launch(arrayOf("application/vnd.android.package-archive")) },
                        onSetDefaultComponent = { confirmComponent = it },
                        onVerifyReboot = onVerifyReboot,
                        onOpenTvSettings = onOpenTvSettings,
                        onOpenRecovery = onOpenRecovery
                    )
                }
            }
        }

        if (hasDraftChanges) {
            Surface(
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Previewing Unsaved Changes", style = MaterialTheme.typography.labelLarge, color = colors.emerald)
                        Text(
                            text = "${draftConfig.themeName} (${draftConfig.layoutStyle.title})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(onClick = onRevertDraft, shape = RoundedCornerShape(50)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onApplyDraft,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.emerald,
                            contentColor = Color(0xFF032117)
                        )
                    ) {
                        Text(if (isConnected) "Apply & Sync" else "Apply Theme")
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        var nameInput by remember { mutableStateOf("${draftConfig.themeName} Custom") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Theme") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Theme name") },
                    singleLine = true
                )
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomTheme(nameInput)
                        showSaveDialog = false
                    }
                ) { Text("Save") }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Theme") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Theme name") },
                    singleLine = true
                )
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameCustomTheme(target.id, newName)
                        renameTarget = null
                    }
                ) { Text("Rename") }
            }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset Launcher Defaults?") },
            text = {
                Text("This resets layout, wallpaper, colors, and dock preferences back to TVORA's default Obsidian Cinema theme.")
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onResetDefault()
                        confirmReset = false
                    }
                ) { Text("Restore Defaults") }
            }
        )
    }

    confirmComponent?.let { component ->
        AlertDialog(
            onDismissRequest = { confirmComponent = null },
            title = { Text("Change Default TV Launcher?") },
            text = {
                Text(
                    "TVORA will save a Restore Point first, then execute cmd package set-home-activity --user 0 $component. " +
                        "TVORA never disables your stock manufacturer launcher automatically."
                )
            },
            dismissButton = { TextButton(onClick = { confirmComponent = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onSetDefaultLauncher(component)
                        confirmComponent = null
                    }
                ) { Text("Confirm Switch") }
            }
        )
    }

    creditsTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { creditsTarget = null },
            title = { Text("${entry.title} Attribution") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Upstream slug: themes/${entry.slug}/", style = MaterialTheme.typography.labelMedium, color = colors.cyan)
                    Text("Author: ${entry.author}", style = MaterialTheme.typography.bodyMedium)
                    Text("License: ${entry.license}", style = MaterialTheme.typography.labelMedium, color = colors.emerald)
                    HorizontalDivider()
                    Text(
                        text = entry.credits.ifBlank { "Released under the CleanYourTV MIT License." },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { creditsTarget = null }) { Text("Close") }
            }
        )
    }
}

@Composable
internal fun TvStudioLivePreview(
    config: TvLauncherConfig,
    isConnected: Boolean,
    isDraftPreview: Boolean,
    previewAppLabels: List<String>
) {
    val context = LocalContext.current
    val colors = TvoraColors.current
    val accent = Color(config.accentColor.argbHex)
    val canvasColor = Color(config.theme.canvasHex)
    val primaryGlow = Color(config.theme.primaryHex)
    val secondaryGlow = Color(config.theme.secondaryHex)
    val tileShape = RoundedCornerShape((config.cardRadius.cornerDp / 2f).dp)
    val wpRes = studioWallpaperRes(config.wallpaperTheme)

    val customPhoto by produceState<Bitmap?>(
        initialValue = null,
        config.customWallpaperUri,
        config.upstreamThemeSlug,
        config.upstreamWallpaperFile
    ) {
        value = withContext(Dispatchers.IO) {
            val path = config.customWallpaperUri
            if (path != null) {
                val f = File(path)
                if (f.exists()) return@withContext runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
            }
            val slug = config.upstreamThemeSlug
            val wpFile = config.upstreamWallpaperFile
            if (!slug.isNullOrBlank() && !wpFile.isNullOrBlank()) {
                return@withContext loadUpstreamWallpaperPreviewFromBundledApk(context, slug, wpFile)
            }
            null
        }
    }

    val labels = if (previewAppLabels.isNotEmpty()) {
        previewAppLabels
    } else {
        listOf("Streaming 1", "Live TV", "Media Player", "Browser", "Apps", "Settings")
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.65f), Color(0x38FFFFFF)))
            )
        ) {
            val bgModifier = if (config.wallpaperBlurEnabled && Build.VERSION.SDK_INT >= 31) {
                Modifier.fillMaxSize().blur(12.dp)
            } else {
                Modifier.fillMaxSize()
            }

            Box(modifier = Modifier.fillMaxSize().background(canvasColor)) {
                when {
                    customPhoto != null -> {
                        Image(
                            bitmap = customPhoto!!.asImageBitmap(),
                            contentDescription = "Custom Wallpaper Preview",
                            contentScale = ContentScale.Crop,
                            modifier = bgModifier
                        )
                    }
                    wpRes != null -> {
                        Image(
                            painter = painterResource(id = wpRes),
                            contentDescription = config.wallpaperTheme.title,
                            contentScale = ContentScale.Crop,
                            modifier = bgModifier
                        )
                    }
                    else -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(color = canvasColor)
                            if (config.wallpaperTheme != LauncherWallpaperTheme.PURE_OLED) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(primaryGlow.copy(alpha = 0.28f), Color.Transparent),
                                        center = Offset(size.width * 0.22f, size.height * 0.24f),
                                        radius = size.maxDimension * 0.6f
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(secondaryGlow.copy(alpha = 0.22f), Color.Transparent),
                                        center = Offset(size.width * 0.85f, size.height * 0.8f),
                                        radius = size.maxDimension * 0.55f
                                    )
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.40f),
                                0.5f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.64f)
                            )
                        )
                )

                val dim = (config.backdropDimPercent / 100f).coerceIn(0f, 0.75f)
                if (dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = when (config.clockAlign) {
                            LauncherClockAlign.START -> Arrangement.SpaceBetween
                            LauncherClockAlign.CENTER -> Arrangement.Center
                            LauncherClockAlign.END -> Arrangement.End
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (config.clockStyle != LauncherClockStyle.HIDDEN) {
                            val nowCal = remember { Calendar.getInstance() }
                            val use24h = config.clock24Hour || config.clockStyle == LauncherClockStyle.MONO_TABULAR
                            val timeText = remember(use24h, nowCal.timeInMillis) {
                                SimpleDateFormat(if (use24h) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(nowCal.timeInMillis))
                            }
                            val dateText = remember(nowCal.timeInMillis) {
                                SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowCal.timeInMillis))
                            }
                            val greetingText = remember(nowCal.timeInMillis) {
                                when (nowCal.get(Calendar.HOUR_OF_DAY)) {
                                    in 5..11 -> "GOOD MORNING"
                                    in 12..16 -> "GOOD AFTERNOON"
                                    in 17..21 -> "GOOD EVENING"
                                    else -> "NIGHT MODE"
                                }
                            }
                            Column {
                                if (config.showGreeting) {
                                    Text(greetingText, color = accent, fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                }
                                Text(
                                    text = timeText,
                                    color = if (config.clockStyle == LauncherClockStyle.MONO_TABULAR) accent else Color.White,
                                    fontSize = if (config.clockStyle == LauncherClockStyle.EDITORIAL_LARGE) 19.sp else 12.sp,
                                    fontFamily = if (config.clockStyle == LauncherClockStyle.MONO_TABULAR) FontFamily.Monospace else FontFamily.SansSerif,
                                    fontWeight = FontWeight.Light
                                )
                                if (config.showDate) {
                                    Text(dateText, color = Color(0xFFD0D9E2), fontSize = 8.sp)
                                }
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }

                        if (config.clockAlign == LauncherClockAlign.START) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (!config.iconOnlyControls) {
                                    MiniHeaderPill("Inputs", Color.White)
                                    MiniHeaderPill("Wi-Fi", Color.White)
                                }
                                MiniHeaderPill(config.themeName, accent)
                            }
                        }
                    }

                    val dockMod = if (config.showDockBand && config.glassStyle != LauncherGlassStyle.MATTE_SLATE) {
                        val bandAlpha = (config.dockOpacityPercent / 100f).coerceIn(0.15f, 0.90f)
                        val bandShape = RoundedCornerShape(12.dp)
                        Modifier
                            .fillMaxWidth()
                            .clip(bandShape)
                            .background(Color(config.theme.surfaceHex).copy(alpha = 0.55f * bandAlpha + 0.20f), bandShape)
                            .border(0.9.dp, Brush.linearGradient(listOf(Color(0x88FFFFFF), Color(0x18FFFFFF))), bandShape)
                            .padding(8.dp)
                    } else {
                        Modifier.fillMaxWidth()
                    }

                    when (config.layoutStyle) {
                        LauncherLayoutStyle.FOCUS_DOCK -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (config.featuredSectionEnabled) {
                                    Text(labels.firstOrNull() ?: "TVORA Home", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Box(modifier = dockMod) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        labels.take(config.columnsCount).forEachIndexed { idx, lbl ->
                                            PreviewMiniTile(lbl, idx == 0, config, accent, tileShape, Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        LauncherLayoutStyle.ATELIER_GRID -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                labels.take(config.columnsCount).forEachIndexed { idx, lbl ->
                                    PreviewMiniTile(lbl, idx == 0, config, accent, tileShape, Modifier.weight(1f))
                                }
                            }
                        }

                        LauncherLayoutStyle.CINEMA_HORIZON -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clip(tileShape)
                                        .background(Brush.linearGradient(listOf(Color(0x450E1622), Color(0x28090D14))), tileShape)
                                        .border(1.dp, Brush.linearGradient(listOf(Color(0x88FFFFFF), accent.copy(alpha = 0.5f))), tileShape)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("READY TO WATCH", color = accent, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                            Text(labels.first(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Box(modifier = dockMod) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        labels.take(config.columnsCount).forEachIndexed { idx, lbl ->
                                            PreviewMiniTile(lbl, idx == 0, config, accent, tileShape, Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        LauncherLayoutStyle.SIDE_RAIL -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(64.dp)
                                        .clip(tileShape)
                                        .background(Color(0x900C151F), tileShape)
                                        .border(0.8.dp, Color(0x55FFFFFF), tileShape)
                                ) {
                                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("All", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        Text("Favorites", color = Color.White.copy(alpha = 0.8f), fontSize = 8.sp)
                                        Text("Library", color = Color.White.copy(alpha = 0.8f), fontSize = 8.sp)
                                    }
                                }
                                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    labels.take((config.columnsCount - 1).coerceAtLeast(3)).forEachIndexed { idx, lbl ->
                                        PreviewMiniTile(lbl, idx == 0, config, accent, tileShape, Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        LauncherLayoutStyle.COMPACT_BAR -> {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Pinned & All Apps", color = accent, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                                Box(modifier = dockMod) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        labels.take(config.columnsCount).forEachIndexed { idx, lbl ->
                                            PreviewMiniTile(lbl, idx == 0, config, accent, tileShape, Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val statusSuffix = when {
            isDraftPreview -> "Draft preview (tap Apply to save)"
            isConnected -> "Synced live with TV"
            else -> "Sample tiles on OLED preview (connect TV to load real apps)"
        }
        Text(
            text = "${config.themeName} | ${config.layoutStyle.title} | $statusSuffix",
            style = MaterialTheme.typography.labelMedium,
            color = if (isDraftPreview) colors.amber else colors.textMuted
        )
    }
}

@Composable
private fun MiniHeaderPill(text: String, textColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x660B121B))
            .border(0.8.dp, Color(0x55FFFFFF), RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(text = text, color = textColor, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun PreviewMiniTile(
    label: String,
    focused: Boolean,
    config: TvLauncherConfig,
    accent: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    val fillBrush = when {
        !config.glassSurface || config.glassStyle == LauncherGlassStyle.MATTE_SLATE ->
            Brush.linearGradient(listOf(Color(0xDC161E28), Color(0xDC0E141B)))
        focused ->
            Brush.linearGradient(listOf(Color(0x52FFFFFF), accent.copy(alpha = 0.24f)))
        else ->
            Brush.linearGradient(listOf(Color(0x45121B24), Color(0x280A0E14)))
    }
    val rimColor = when {
        !focused -> Brush.linearGradient(listOf(Color(0x55FFFFFF), Color(0x18FFFFFF)))
        config.focusStyle == LauncherFocusStyle.UNDERLINE_BAR -> Brush.linearGradient(listOf(Color(0x55FFFFFF), Color(0x55FFFFFF)))
        else -> Brush.linearGradient(listOf(Color.White, accent))
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(fillBrush, shape)
                .border(if (focused) 1.4.dp else 0.75.dp, rimColor, shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Tv,
                contentDescription = null,
                tint = if (focused) accent else Color.White.copy(alpha = 0.75f),
                modifier = Modifier.size(13.dp)
            )
        }
        if (focused && config.focusStyle == LauncherFocusStyle.UNDERLINE_BAR) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent)
            )
        }
        if (config.showAppLabels) {
            Text(
                text = label,
                color = if (focused) Color.White else Color(0xFFD0D9E2),
                fontSize = 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NightThemesGallerySection(
    config: TvLauncherConfig,
    appliedConfig: TvLauncherConfig,
    customThemes: List<CustomLauncherTheme>,
    upstreamThemes: List<UpstreamThemeEntry>,
    favoriteThemeIds: Set<String>,
    onToggleFavoriteTheme: (String) -> Unit,
    onShowCredits: (UpstreamThemeEntry) -> Unit,
    onSelectTheme: (TvNightTheme) -> Unit,
    onSelectUpstreamTheme: (UpstreamThemeEntry) -> Unit,
    onOpenSaveDialog: () -> Unit,
    onApplyCustom: (CustomLauncherTheme) -> Unit,
    onRenameCustom: (CustomLauncherTheme) -> Unit,
    onDuplicateCustom: (CustomLauncherTheme) -> Unit,
    onDeleteCustom: (CustomLauncherTheme) -> Unit,
    onImportJson: () -> Unit,
    onExportJson: () -> Unit,
    onRequestReset: () -> Unit
) {
    val colors = TvoraColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(UpstreamThemeCategory.ALL) }

    val filteredOriginals = remember(selectedCategory, searchQuery, favoriteThemeIds) {
        if (selectedCategory != UpstreamThemeCategory.ALL &&
            selectedCategory != UpstreamThemeCategory.TVORA_ORIGINALS &&
            selectedCategory != UpstreamThemeCategory.FAVORITES
        ) {
            emptyList()
        } else {
            TvNightTheme.entries.filter { nt ->
                val favOk = selectedCategory != UpstreamThemeCategory.FAVORITES || nt.id in favoriteThemeIds
                val qOk = searchQuery.isBlank() ||
                    nt.title.contains(searchQuery, true) ||
                    nt.tagline.contains(searchQuery, true)
                favOk && qOk
            }
        }
    }

    val filteredUpstream = remember(upstreamThemes, selectedCategory, searchQuery, favoriteThemeIds) {
        if (selectedCategory == UpstreamThemeCategory.TVORA_ORIGINALS) {
            emptyList()
        } else {
            upstreamThemes.filter { ut ->
                val catOk = when (selectedCategory) {
                    UpstreamThemeCategory.ALL -> true
                    UpstreamThemeCategory.FAVORITES -> ut.id in favoriteThemeIds
                    else -> ut.category == selectedCategory
                }
                val qOk = searchQuery.isBlank() ||
                    ut.title.contains(searchQuery, true) ||
                    ut.slug.contains(searchQuery, true) ||
                    ut.tagline.contains(searchQuery, true) ||
                    ut.author.contains(searchQuery, true)
                catOk && qOk
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TvoraCard {
            Text("Complete Theme Studio (${TvNightTheme.entries.size + upstreamThemes.size} Themes)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Includes all ${upstreamThemes.size} imported CleanYourTV themes with attribution & licenses, plus TVORA's 10 Obsidian OLED originals.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search themes, layouts, or authors...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(UpstreamThemeCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                if (cat == UpstreamThemeCategory.FAVORITES) "Favorites (${favoriteThemeIds.size})"
                                else cat.title
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldContainer,
                            selectedLabelColor = colors.emerald
                        )
                    )
                }
            }
        }

        if (filteredOriginals.isNotEmpty()) {
            TvoraCard {
                Text("TVORA Obsidian Originals (${filteredOriginals.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredOriginals.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { nt ->
                                val isSelected = config.theme == nt && config.upstreamThemeSlug == null
                                val isApplied = appliedConfig.theme == nt && appliedConfig.upstreamThemeSlug == null && config == appliedConfig
                                val isFav = nt.id in favoriteThemeIds
                                val accentC = Color(nt.primaryHex)
                                val canvasC = Color(nt.canvasHex)
                                val secC = Color(nt.secondaryHex)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Brush.linearGradient(listOf(canvasC, Color(nt.surfaceHex), secC.copy(alpha = 0.25f))))
                                        .border(if (isSelected) 2.dp else 1.dp, if (isSelected) accentC else colors.border, RoundedCornerShape(16.dp))
                                        .clickable { onSelectTheme(nt) }
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(Modifier.size(10.dp).clip(CircleShape).background(accentC))
                                                Box(Modifier.size(8.dp).clip(CircleShape).background(secC))
                                                if (nt == TvNightTheme.OBSIDIAN_CINEMA) {
                                                    Text("DEFAULT", color = accentC, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    contentDescription = "Favorite theme",
                                                    tint = if (isFav) accentC else Color(0xFF94A3B8),
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clickable { onToggleFavoriteTheme(nt.id) }
                                                )
                                                if (isApplied) {
                                                    Spacer(Modifier.width(4.dp))
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accentC, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                        }
                                        Text(nt.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${nt.defaultLayout.title} | ${nt.defaultClock.title}", color = accentC, fontSize = 11.sp, maxLines = 1)
                                        Text(nt.tagline, color = Color(0xFFB6C2CE), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (filteredUpstream.isNotEmpty()) {
            TvoraCard {
                Text("CleanYourTV Ecosystem (${filteredUpstream.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Preserves each upstream theme's columns, dock geometry, wallpapers, captions, seasonal skins, and author/asset licenses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredUpstream.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { ut ->
                                val isSelected = config.upstreamThemeSlug == ut.slug
                                val isFav = ut.id in favoriteThemeIds
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF0A1118), Color(0xFF121C26))))
                                        .border(if (isSelected) 2.dp else 1.dp, if (isSelected) colors.emerald else colors.border, RoundedCornerShape(16.dp))
                                        .clickable { onSelectUpstreamTheme(ut) }
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = ut.category.title.uppercase(),
                                                color = colors.cyan,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Info,
                                                    contentDescription = "Credits & License",
                                                    tint = colors.textMuted,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clickable { onShowCredits(ut) }
                                                )
                                                Icon(
                                                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    contentDescription = "Favorite",
                                                    tint = if (isFav) colors.emerald else Color(0xFF94A3B8),
                                                    modifier = Modifier
                                                        .size(17.dp)
                                                        .clickable { onToggleFavoriteTheme(ut.id) }
                                                )
                                            }
                                        }
                                        Text(ut.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(ut.tagline, color = colors.emerald, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("By ${ut.author}", color = Color(0xFFB6C2CE), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(ut.license, color = Color(0xFF8DA0B4), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        TvoraCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Custom Themes (${customThemes.size})", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Save your own custom setup, rename, duplicate, or share JSON theme bundles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                OutlinedButton(onClick = onOpenSaveDialog, shape = RoundedCornerShape(50)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save")
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onImportJson, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import JSON")
                }
                OutlinedButton(onClick = onExportJson, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export JSON")
                }
            }
            if (customThemes.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                TvoraGroupedSurface {
                    customThemes.forEachIndexed { idx, ct ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onApplyCustom(ct) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(Color(ct.config.accentColor.argbHex)))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ct.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${ct.config.theme.title} | ${ct.config.layoutStyle.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                            IconButton(onClick = { onRenameCustom(ct) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = colors.textSecondary)
                            }
                            IconButton(onClick = { onDuplicateCustom(ct) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = colors.textSecondary)
                            }
                            IconButton(onClick = { onDeleteCustom(ct) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.critical)
                            }
                        }
                        if (idx < customThemes.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = colors.border.copy(alpha = 0.4f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onRequestReset, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Launcher to Obsidian Cinema")
            }
        }
    }
}

@Composable
private fun WallpaperStudioSection(
    config: TvLauncherConfig,
    onUpdate: (TvLauncherConfig) -> Unit,
    onPickLocalPhoto: () -> Unit
) {
    val context = LocalContext.current
    val colors = TvoraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TvoraCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Local Photo Wallpaper", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (config.customWallpaperUri != null) {
                            "Custom photo active in preview. Automatically scaled to 1080p for memory safety."
                        } else {
                            "Choose an image from your device gallery to preview behind TVORA Home."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPickLocalPhoto,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF032117)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Choose Local Photo")
                }
                if (config.customWallpaperUri != null) {
                    OutlinedButton(
                        onClick = { onUpdate(config.copy(customWallpaperUri = null)) },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Clear Photo")
                    }
                }
            }
        }

        TvoraCard {
            Text("Built-In Scenic & OLED Backdrops (12)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LauncherWallpaperTheme.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { wp ->
                            val selected = config.wallpaperTheme == wp && config.customWallpaperUri == null
                            val resId = studioWallpaperRes(wp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(68.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(wp.baseHex))
                                    .border(if (selected) 2.dp else 1.dp, if (selected) colors.emerald else colors.border, RoundedCornerShape(14.dp))
                                    .clickable { onUpdate(config.copy(wallpaperTheme = wp, customWallpaperUri = null)) }
                            ) {
                                if (resId != null) {
                                    Image(
                                        painter = painterResource(id = resId),
                                        contentDescription = wp.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC060A0F))))
                                    )
                                } else {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawRect(
                                            brush = Brush.radialGradient(
                                                listOf(Color(wp.primaryGlowHex).copy(alpha = 0.35f), Color.Transparent),
                                                center = Offset(size.width * 0.3f, size.height * 0.3f),
                                                radius = size.maxDimension
                                            )
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(wp.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    if (selected) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        TvoraCard {
            Text("Wallpaper Contrast, Rotation & Burn-In Protection", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Text("Background Dimming (${config.backdropDimPercent}%)", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = config.backdropDimPercent.toFloat(),
                onValueChange = { onUpdate(config.copy(backdropDimPercent = it.toInt())) },
                valueRange = 0f..75f,
                colors = SliderDefaults.colors(thumbColor = colors.emerald, activeTrackColor = colors.emerald)
            )
            Text("Auto-Rotate Scenic Wallpapers", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(0 to "Off", 5 to "5 min", 15 to "15 min", 30 to "30 min", 60 to "60 min")) { (mins, label) ->
                    FilterChip(
                        selected = config.rotationMinutes == mins,
                        onClick = { onUpdate(config.copy(rotationMinutes = mins)) },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("OLED Clock Screensaver Timeout (${if (config.idleScreensaverMinutes == 0) "Off" else "${config.idleScreensaverMinutes} min"})", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = config.idleScreensaverMinutes.toFloat(),
                onValueChange = { onUpdate(config.copy(idleScreensaverMinutes = it.toInt())) },
                valueRange = 0f..30f,
                colors = SliderDefaults.colors(thumbColor = colors.emerald, activeTrackColor = colors.emerald)
            )
            StudioSwitchRow("Focus-Responsive Artwork Glow", config.ambientArtworkGlow) {
                onUpdate(config.copy(ambientArtworkGlow = it))
            }
            StudioSwitchRow("Reduced Motion Mode", config.reducedMotion) {
                onUpdate(config.copy(reducedMotion = it))
            }
            if (Build.VERSION.SDK_INT >= 31) {
                StudioSwitchRow("Hardware Wallpaper Blur (Android 12+)", config.wallpaperBlurEnabled) {
                    onUpdate(config.copy(wallpaperBlurEnabled = it))
                }
            }
        }
    }
}

@Composable
private fun LayoutAndOpticsSection(
    config: TvLauncherConfig,
    onUpdate: (TvLauncherConfig) -> Unit
) {
    val context = LocalContext.current
    val colors = TvoraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TvoraGroupedSurface {
            LauncherLayoutStyle.entries.forEachIndexed { idx, style ->
                val selected = config.layoutStyle == style
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdate(config.copy(layoutStyle = style)) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LayoutSchematicThumb(style = style, selected = selected, accent = Color(config.accentColor.argbHex))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(style.title, style = MaterialTheme.typography.titleMedium, color = if (selected) colors.emerald else colors.textPrimary)
                        Text(style.summary, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                    if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.emerald)
                    }
                }
                if (idx < LauncherLayoutStyle.entries.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.border.copy(alpha = 0.45f))
                }
            }
        }

        TvoraCard {
            Text("Surface Optics & Highlight Colors", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LauncherGlassStyle.entries) { gs ->
                    FilterChip(
                        selected = config.glassStyle == gs,
                        onClick = { onUpdate(config.copy(glassStyle = gs)) },
                        label = { Text(gs.title) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(LauncherAccentColor.entries) { acc ->
                    val selected = config.accentColor == acc
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(acc.argbHex))
                            .border(if (selected) 3.dp else 1.dp, if (selected) colors.textPrimary else colors.border, CircleShape)
                            .clickable { onUpdate(config.copy(accentColor = acc)) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LauncherCardRadius.entries) { rad ->
                    FilterChip(
                        selected = config.cardRadius == rad,
                        onClick = { onUpdate(config.copy(cardRadius = rad)) },
                        label = { Text(rad.title) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LauncherFocusStyle.entries) { fs ->
                    FilterChip(
                        selected = config.focusStyle == fs,
                        onClick = { onUpdate(config.copy(focusStyle = fs)) },
                        label = { Text(fs.title) }
                    )
                }
            }
        }

        TvoraCard {
            Text("Grid, Dock & Clock Ergonomics", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("Dock Placement", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LauncherDockPosition.entries) { dp ->
                    FilterChip(
                        selected = config.dockPosition == dp,
                        onClick = { onUpdate(config.copy(dockPosition = dp)) },
                        label = { Text(dp.title) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(3, 4, 5, 6, 7, 8).forEach { count ->
                    FilterChip(
                        selected = config.columnsCount == count,
                        onClick = { onUpdate(config.copy(columnsCount = count)) },
                        label = { Text("$count") }
                    )
                }
            }
            Text("Grid Spacing (${config.gridSpacingDp} dp)", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = config.gridSpacingDp.toFloat(),
                onValueChange = { onUpdate(config.copy(gridSpacingDp = it.toInt())) },
                valueRange = 10f..24f,
                colors = SliderDefaults.colors(thumbColor = colors.emerald, activeTrackColor = colors.emerald)
            )
            Text("Tile Scale (${config.tileScalePercent}%)", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = config.tileScalePercent.toFloat(),
                onValueChange = { onUpdate(config.copy(tileScalePercent = it.toInt())) },
                valueRange = 85f..120f,
                colors = SliderDefaults.colors(thumbColor = colors.emerald, activeTrackColor = colors.emerald)
            )
            Text("Max Dock Capacity (${config.dockMaxSize} apps)", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = config.dockMaxSize.toFloat(),
                onValueChange = { onUpdate(config.copy(dockMaxSize = it.toInt())) },
                valueRange = 4f..8f,
                steps = 3,
                colors = SliderDefaults.colors(thumbColor = colors.emerald, activeTrackColor = colors.emerald)
            )
            Text("Dock Glass Opacity (${config.dockOpacityPercent}%)", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = config.dockOpacityPercent.toFloat(),
                onValueChange = { onUpdate(config.copy(dockOpacityPercent = it.toInt())) },
                valueRange = 15f..90f,
                colors = SliderDefaults.colors(thumbColor = colors.emerald, activeTrackColor = colors.emerald)
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LauncherClockStyle.entries) { cs ->
                    FilterChip(
                        selected = config.clockStyle == cs,
                        onClick = { onUpdate(config.copy(clockStyle = cs)) },
                        label = { Text(cs.title) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LauncherClockAlign.entries.forEach { al ->
                    FilterChip(
                        selected = config.clockAlign == al,
                        onClick = { onUpdate(config.copy(clockAlign = al)) },
                        label = { Text(al.title) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            StudioSwitchRow("24-Hour Clock Format", config.clock24Hour) { onUpdate(config.copy(clock24Hour = it)) }
            StudioSwitchRow("Floating Glass Dock Container", config.showDockBand) { onUpdate(config.copy(showDockBand = it)) }
            StudioSwitchRow("Featured Active App Headline", config.featuredSectionEnabled) { onUpdate(config.copy(featuredSectionEnabled = it)) }
            StudioSwitchRow("Dynamic Recent Dock Order", config.dynamicDockMode) { onUpdate(config.copy(dynamicDockMode = it)) }
            StudioSwitchRow("Show Greeting Banner", config.showGreeting) { onUpdate(config.copy(showGreeting = it)) }
            StudioSwitchRow("Show Date Under Clock", config.showDate) { onUpdate(config.copy(showDate = it)) }
            StudioSwitchRow("Optional RAM / Storage Header Line", config.showSystemStrip) { onUpdate(config.copy(showSystemStrip = it)) }
            StudioSwitchRow("Minimal Icon-Only Top Bar", config.iconOnlyControls) { onUpdate(config.copy(iconOnlyControls = it)) }
            StudioSwitchRow("Show App Labels Under Tiles", config.showAppLabels) { onUpdate(config.copy(showAppLabels = it)) }
            StudioSwitchRow("Unified Grid Mode (Hide Separate Dock Row)", !config.dockRow) { onUpdate(config.copy(dockRow = !it)) }
            StudioSwitchRow("Back Button Opens Clock Screensaver", config.backOpensClock) { onUpdate(config.copy(backOpensClock = it)) }
            StudioSwitchRow("Show Wallpaper Attribution Captions", config.wallpaperCaptions) { onUpdate(config.copy(wallpaperCaptions = it)) }
            Text("Time-of-Day Sky Blend (${config.skyIntensity}%)", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = config.skyIntensity.toFloat(),
                onValueChange = { onUpdate(config.copy(skyIntensity = it.toInt())) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(thumbColor = colors.emerald, activeTrackColor = colors.emerald)
            )
        }
    }
}

@Composable
private fun DockAndAppLibrarySection(
    isConnected: Boolean,
    installedPackages: List<TvPackageInfo>,
    config: TvLauncherConfig,
    onUpdate: (TvLauncherConfig) -> Unit
) {
    val context = LocalContext.current
    val colors = TvoraColors.current
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableIntStateOf(0) } // 0=Visible, 1=Favorites, 2=Hidden
    var sortByRecent by remember { mutableStateOf(false) }

    if (!isConnected) {
        TvoraCard {
            Text("Connect to a TV to Manage Installed Apps", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Once connected to your Android TV or Google TV, real installed applications appear here for dock ordering, pinning favorites, and restoring hidden apps without fabricating sample apps.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        return
    }

    val eligible = remember(installedPackages) {
        installedPackages.filter {
            it.isEnabled && it.packageName != CommandAllowlistValidator.TVORA_LAUNCHER_PACKAGE
        }
    }
    val byPkg = remember(eligible) { eligible.associateBy { it.packageName } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TvoraCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pinned Dock Order (${config.pinnedPackages.size}/12)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Reorder apps shown inside the primary Home dock.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                if (config.pinnedPackages.isNotEmpty()) {
                    TextButton(onClick = { onUpdate(config.copy(pinnedPackages = emptyList())) }) {
                        Text("Restore Default")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (config.pinnedPackages.isEmpty()) {
                Text(
                    "Using automatic order from TV applications. Pin apps below to customize dock slots.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            } else {
                TvoraGroupedSurface {
                    config.pinnedPackages.forEachIndexed { idx, pkgName ->
                        val info = byPkg[pkgName]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("${idx + 1}.", style = MaterialTheme.typography.labelMedium, color = colors.emerald)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(info?.appLabel ?: pkgName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pkgName, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val mutable = config.pinnedPackages.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx - 1, item)
                                    onUpdate(config.copy(pinnedPackages = mutable))
                                }
                            ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up") }
                            IconButton(
                                enabled = idx < config.pinnedPackages.lastIndex,
                                onClick = {
                                    val mutable = config.pinnedPackages.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx + 1, item)
                                    onUpdate(config.copy(pinnedPackages = mutable))
                                }
                            ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down") }
                            IconButton(
                                onClick = { onUpdate(config.copy(pinnedPackages = config.pinnedPackages - pkgName)) }
                            ) { Icon(Icons.Rounded.Delete, contentDescription = "Unpin", tint = colors.critical) }
                        }
                        if (idx < config.pinnedPackages.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp), color = colors.border.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }

        TvoraCard {
            Text("TV App Library (${eligible.size} installed)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Hiding an app removes its Home tile cleanly without uninstalling it from your TV.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search installed TV apps...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = filterTab == 0, onClick = { filterTab = 0 }, label = { Text("On Home") })
                }
                item {
                    FilterChip(selected = filterTab == 1, onClick = { filterTab = 1 }, label = { Text("Favorites (${config.favoritePackages.size})") })
                }
                item {
                    FilterChip(selected = filterTab == 2, onClick = { filterTab = 2 }, label = { Text("Hidden (${config.hiddenPackages.size})") })
                }
                item {
                    FilterChip(
                        selected = sortByRecent,
                        onClick = { sortByRecent = !sortByRecent },
                        label = { Text(if (sortByRecent) "Sort: Recent" else "Sort: Name") }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val list = remember(eligible, query, filterTab, sortByRecent, config.hiddenPackages, config.favoritePackages, config.recentPackages) {
                val base = eligible.filter { app ->
                    val matchesQ = query.isBlank() || app.appLabel.contains(query, true) || app.packageName.contains(query, true)
                    val hidden = app.packageName in config.hiddenPackages
                    val fav = app.packageName in config.favoritePackages
                    val matchesTab = when (filterTab) {
                        1 -> fav && !hidden
                        2 -> hidden
                        else -> !hidden
                    }
                    matchesQ && matchesTab
                }
                if (sortByRecent) {
                    base.sortedBy {
                        val i = config.recentPackages.indexOf(it.packageName)
                        if (i < 0) Int.MAX_VALUE else i
                    }
                } else {
                    base.sortedBy { it.appLabel.lowercase() }
                }
            }
            TvoraGroupedSurface {
                list.take(24).forEachIndexed { idx, pkg ->
                    val pinned = pkg.packageName in config.pinnedPackages
                    val fav = pkg.packageName in config.favoritePackages
                    val hidden = pkg.packageName in config.hiddenPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pkg.appLabel, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pkg.packageName, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(
                            onClick = {
                                val nextFav = if (fav) config.favoritePackages - pkg.packageName else config.favoritePackages + pkg.packageName
                                val nextPin = if (fav) config.pinnedPackages else (config.pinnedPackages + pkg.packageName).distinct().take(12)
                                onUpdate(config.copy(favoritePackages = nextFav, pinnedPackages = nextPin))
                            }
                        ) {
                            Icon(
                                imageVector = if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "Pin Favorite",
                                tint = if (fav) colors.emerald else colors.textMuted
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextHidden = if (hidden) config.hiddenPackages - pkg.packageName else config.hiddenPackages + pkg.packageName
                                onUpdate(config.copy(hiddenPackages = nextHidden))
                            }
                        ) {
                            Icon(
                                imageVector = if (hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (hidden) "Restore to Home" else "Hide from Home",
                                tint = if (hidden) colors.emerald else colors.textSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val next = if (pinned) config.pinnedPackages - pkg.packageName else (config.pinnedPackages + pkg.packageName).take(12)
                                onUpdate(config.copy(pinnedPackages = next))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(if (pinned) "Dock" else "Add", fontSize = 11.sp)
                        }
                    }
                    if (idx < list.take(24).lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp), color = colors.border.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TvInstallAndRecoverySection(
    isConnected: Boolean,
    launcherEligible: Boolean,
    tvoraHomeInstalled: Boolean,
    compatibility: CompatibilityAssessment?,
    connectedDeviceHost: String?,
    candidates: List<LauncherCandidate>,
    setAsDefaultOnDeploy: Boolean,
    onToggleSetDefault: (Boolean) -> Unit,
    onDeployTvoraHome: () -> Unit,
    onSyncTvoraHome: () -> Unit,
    onPickCustomApk: () -> Unit,
    onSetDefaultComponent: (String) -> Unit,
    onVerifyReboot: () -> Unit,
    onOpenTvSettings: (String) -> Unit,
    onOpenRecovery: () -> Unit
) {
    val context = LocalContext.current
    val colors = TvoraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TvoraCard(accentBorder = colors.emerald.copy(alpha = 0.55f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Install & Activate TVORA Home", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Deploys the bundled signed Android TV launcher over ADB and keeps your manufacturer Home intact for safe recovery.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                if (tvoraHomeInstalled) {
                    StatusPill("Installed", colors.emerald, colors.emeraldContainer, icon = Icons.Rounded.CheckCircle)
                }
            }
            Spacer(Modifier.height(10.dp))
            StudioSwitchRow(
                label = if (launcherEligible) "Set TVORA Home as default TV launcher" else "Default Home switching locked on this TV firmware",
                checked = setAsDefaultOnDeploy && launcherEligible,
                onCheckedChange = { if (launcherEligible) onToggleSetDefault(it) }
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onDeployTvoraHome,
                    enabled = isConnected,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF032117))
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (tvoraHomeInstalled) "Update & Launch" else "Install TVORA Home")
                }
                OutlinedButton(
                    onClick = onSyncTvoraHome,
                    enabled = isConnected && tvoraHomeInstalled,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sync Live")
                }
            }
        }

        TvoraCard(accentBorder = if (launcherEligible) colors.emerald.copy(alpha = 0.4f) else colors.amber.copy(alpha = 0.4f)) {
            Text("TV Compatibility & Default Chooser", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            if (compatibility != null) {
                CompatibilityBadge(compatibility.status)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = compatibility.launcherExplanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (launcherEligible) colors.textSecondary else colors.amber
                )
            } else {
                Text("Connect to a TV to inspect Home launcher compatibility.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
            if (!connectedDeviceHost.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Active Default Home: $connectedDeviceHost",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = colors.cyan
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPickCustomApk, enabled = isConnected && launcherEligible, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Custom APK")
                }
                OutlinedButton(onClick = onVerifyReboot, enabled = isConnected, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Verify Reboot")
                }
            }
        }

        candidates.forEach { cand ->
            TvoraCard(accentBorder = if (cand.isCurrentDefault) colors.emerald else null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cand.label, style = MaterialTheme.typography.titleMedium)
                        Text(cand.activityComponent, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = colors.textMuted)
                    }
                    if (cand.isCurrentDefault) StatusPill("Active", colors.emerald, colors.emeraldContainer)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onSetDefaultComponent(cand.activityComponent) },
                    enabled = isConnected && launcherEligible && !cand.isCurrentDefault,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(if (cand.isCurrentDefault) "Currently Active" else "Set as Default Home")
                }
            }
        }

        TvoraCard {
            Text("TV Settings & Safe Rollback", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            val shortcuts = listOf(
                "Home App Picker" to "android.settings.HOME_SETTINGS",
                "Developer Options" to "android.settings.APPLICATION_DEVELOPMENT_SETTINGS",
                "Wi-Fi Settings" to "android.settings.WIFI_SETTINGS",
                "Storage Settings" to "android.settings.INTERNAL_STORAGE_SETTINGS"
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shortcuts.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (label, action) ->
                            OutlinedButton(
                                onClick = { onOpenTvSettings(action) },
                                enabled = isConnected,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onOpenRecovery, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open Recovery Rollback Center")
            }
        }
    }
}

@Composable
private fun LayoutSchematicThumb(
    style: LauncherLayoutStyle,
    selected: Boolean,
    accent: Color
) {
    val context = LocalContext.current
    val colors = TvoraColors.current
    Box(
        modifier = Modifier
            .size(width = 64.dp, height = 40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0F14))
            .border(1.dp, if (selected) accent else colors.border, RoundedCornerShape(8.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (style) {
                LauncherLayoutStyle.FOCUS_DOCK -> {
                    drawRoundRect(accent.copy(alpha = 0.8f), Offset(6f, h - 14f), Size(w - 12f, 8f), CornerRadius(3f, 3f))
                }
                LauncherLayoutStyle.ATELIER_GRID -> {
                    repeat(3) { c ->
                        repeat(2) { r ->
                            drawRoundRect(
                                if (c == 0 && r == 0) accent else Color.White.copy(alpha = 0.3f),
                                Offset(6f + c * 18f, 6f + r * 14f),
                                Size(14f, 10f),
                                CornerRadius(2f, 2f)
                            )
                        }
                    }
                }
                LauncherLayoutStyle.CINEMA_HORIZON -> {
                    drawRoundRect(accent.copy(alpha = 0.4f), Offset(6f, 5f), Size(w - 12f, 16f), CornerRadius(3f, 3f))
                    drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(6f, h - 12f), Size(w - 12f, 7f), CornerRadius(2f, 2f))
                }
                LauncherLayoutStyle.SIDE_RAIL -> {
                    drawRoundRect(accent.copy(alpha = 0.75f), Offset(5f, 5f), Size(12f, h - 10f), CornerRadius(2f, 2f))
                    drawRoundRect(Color.White.copy(alpha = 0.3f), Offset(21f, 5f), Size(w - 26f, h - 10f), CornerRadius(2f, 2f))
                }
                LauncherLayoutStyle.COMPACT_BAR -> {
                    drawRoundRect(accent, Offset(6f, 6f), Size(w - 12f, 8f), CornerRadius(2f, 2f))
                    drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(6f, 18f), Size(w - 12f, 14f), CornerRadius(2f, 2f))
                }
            }
        }
    }
}

@Composable
private fun StudioSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private var cachedStudioApkFile: File? = null

private fun loadUpstreamWallpaperPreviewFromBundledApk(
    context: android.content.Context,
    slug: String,
    relativePath: String
): Bitmap? = runCatching {
    val apkCache = cachedStudioApkFile ?: File(context.cacheDir, "tvora_home_preview.apk").also { target ->
        if (!target.exists() || target.length() < 100_000L) {
            context.assets.open("tvora-home.apk").use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            }
        }
        cachedStudioApkFile = target
    }
    val entryName = "assets/themes/$slug/$relativePath"
    ZipFile(apkCache).use { zip ->
        val entry = zip.getEntry(entryName) ?: return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        zip.getInputStream(entry).use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 960 || bounds.outHeight / sample > 540) sample *= 2
        zip.getInputStream(entry).use {
            BitmapFactory.decodeStream(
                it,
                null,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
            )
        }
    }
}.getOrNull()
