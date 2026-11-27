package com.codebyarnob.tvora.launcher

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import com.codebyarnob.tvora.core.analyzer.scan.AccessibleStorageScanner
import com.codebyarnob.tvora.core.analyzer.scan.DeviceScanSummary
import com.codebyarnob.tvora.core.analyzer.scan.PackageInspectionInput
import com.codebyarnob.tvora.core.analyzer.scan.ScanPlatformDataSource
import com.codebyarnob.tvora.core.compatibility.TvCompatibilityEngine
import com.codebyarnob.tvora.core.model.CleanupActionKind
import com.codebyarnob.tvora.core.model.CleanupItemStatus
import com.codebyarnob.tvora.core.model.LargeFileEntry
import com.codebyarnob.tvora.core.model.LocalCleanupQueueItem
import com.codebyarnob.tvora.core.model.PackageSafetyTier
import com.codebyarnob.tvora.core.model.StorageScanResult
import com.codebyarnob.tvora.core.model.TvOsFlavor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class TvCleanupHistoryRecord(
    val id: String,
    val timestampMs: Long,
    val title: String,
    val packageName: String?,
    val actionLabel: String,
    val statusLabel: String,
    val detail: String,
    val reversible: Boolean
)

/**
 * Persists user-protected packages & cleanup audit history locally on the Android TV device.
 */
object TvOptimizationStore {
    private const val PREFS = "tvora_tv_optimizer_prefs"
    private const val KEY_PROTECTED = "protected_pkgs_json"
    private const val KEY_HISTORY = "cleanup_history_json"
    private val json = Json { ignoreUnknownKeys = true }

    private val _protectedPackages = MutableStateFlow<Set<String>>(emptySet())
    val protectedPackages: StateFlow<Set<String>> = _protectedPackages.asStateFlow()

    private val _history = MutableStateFlow<List<TvCleanupHistoryRecord>>(emptyList())
    val history: StateFlow<List<TvCleanupHistoryRecord>> = _history.asStateFlow()

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val prot = prefs.getString(KEY_PROTECTED, null)?.let {
            runCatching { json.decodeFromString<Set<String>>(it) }.getOrNull()
        } ?: emptySet()
        val hist = prefs.getString(KEY_HISTORY, null)?.let {
            runCatching { json.decodeFromString<List<TvCleanupHistoryRecord>>(it) }.getOrNull()
        } ?: emptyList()
        _protectedPackages.value = prot
        _history.value = hist
    }

    fun toggleProtected(context: Context, packageName: String): Boolean {
        val next = _protectedPackages.value.toMutableSet()
        val nowProtected = if (packageName in next) {
            next.remove(packageName)
            false
        } else {
            next.add(packageName)
            true
        }
        _protectedPackages.value = next
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PROTECTED, json.encodeToString(next)).apply()
        return nowProtected
    }

    fun appendHistory(context: Context, entry: TvCleanupHistoryRecord) {
        val next = (listOf(entry) + _history.value).take(60)
        _history.value = next
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_HISTORY, json.encodeToString(next)).apply()
    }
}

/**
 * Real Android TV system data source and legitimate cleanup executor.
 */
class TvLocalScanDataSource(
    private val context: Context,
    private val compatibilityEngine: TvCompatibilityEngine = TvCompatibilityEngine()
) : ScanPlatformDataSource {

    override suspend fun readDeviceSummary(): DeviceScanSummary = withContext(Dispatchers.IO) {
        val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTv = uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        DeviceScanSummary(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            isTvDevice = isTv,
            unsupportedStages = emptyMap(),
            unsupportedCapabilities = listOf(
                "Silent disabling of preinstalled system packages requires authorized ADB (connect from TVORA companion app) or tapping Disable in Android App Info.",
                "Universal clearing of third-party app caches is restricted on Android 11+ without privileged storage permissions."
            )
        )
    }

    @Suppress("DEPRECATION")
    override suspend fun loadInstalledPackages(): List<PackageInspectionInput> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val flags = PackageManager.GET_META_DATA or
            PackageManager.GET_PERMISSIONS or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.MATCH_DISABLED_COMPONENTS or
            PackageManager.MATCH_UNINSTALLED_PACKAGES

        val packages: List<PackageInfo> = if (Build.VERSION.SDK_INT >= 33) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getInstalledPackages(flags)
        }

        val running = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.runningAppProcesses?.flatMap { it.pkgList?.toList().orEmpty() }?.toSet().orEmpty()
        }.getOrDefault(emptySet())

        val compat = compatibilityEngine.assess(
            deviceId = Build.MODEL,
            manufacturer = Build.MANUFACTURER,
            brand = Build.BRAND,
            model = Build.MODEL,
            product = Build.PRODUCT,
            sdkInt = Build.VERSION.SDK_INT,
            osFlavor = TvOsFlavor.ANDROID_TV
        )
        val compatProtected = compat.matchedProfile?.protectedBrandPackages?.toSet().orEmpty()
        val compatSafe = compat.matchedProfile?.safeCleanupPackages?.toSet().orEmpty()
        val leanbackSet = queryCategoryPackages(pm, Intent.CATEGORY_LEANBACK_LAUNCHER)
        val launcherSet = queryCategoryPackages(pm, Intent.CATEGORY_LAUNCHER)

        packages.mapNotNull { pkg ->
            val appInfo = pkg.applicationInfo ?: return@mapNotNull null
            if (pkg.packageName == context.packageName) return@mapNotNull null
            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrNull()?.takeIf { it.isNotBlank() } ?: pkg.packageName
            val installer = runCatching {
                if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(pkg.packageName).installingPackageName
                else pm.getInstallerPackageName(pkg.packageName)
            }.getOrNull()
            val apkSize = runCatching {
                appInfo.sourceDir?.let { File(it).takeIf(File::exists)?.length() } ?: 0L
            }.getOrDefault(0L)

            PackageInspectionInput(
                packageName = pkg.packageName,
                appLabel = label,
                versionName = pkg.versionName ?: "—",
                versionCode = if (Build.VERSION.SDK_INT >= 28) pkg.longVersionCode else pkg.versionCode.toLong(),
                isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                isUpdatedSystemApp = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0,
                isPersistent = (appInfo.flags and ApplicationInfo.FLAG_PERSISTENT) != 0,
                isEnabled = appInfo.enabled,
                hasLaunchIntent = pkg.packageName in launcherSet || pm.getLaunchIntentForPackage(pkg.packageName) != null,
                hasLeanbackIntent = pkg.packageName in leanbackSet || pm.getLeanbackLaunchIntentForPackage(pkg.packageName) != null,
                installerPackage = installer,
                sourceDir = appInfo.sourceDir.orEmpty(),
                dataDir = appInfo.dataDir.orEmpty(),
                firstInstallTimeMs = pkg.firstInstallTime,
                lastUpdateTimeMs = pkg.lastUpdateTime,
                estimatedApkBytes = apkSize,
                declaredServices = pkg.services?.mapNotNull { it.name }.orEmpty(),
                declaredReceivers = pkg.receivers?.mapNotNull { it.name }.orEmpty(),
                requestedPermissions = pkg.requestedPermissions?.toList().orEmpty(),
                isProcessReportedRunning = pkg.packageName in running,
                extraProtectedPackages = compatProtected,
                safeCleanupHints = compatSafe
            )
        }
    }

    override suspend fun scanAccessibleStorage(): StorageScanResult = withContext(Dispatchers.IO) {
        val internalStat = runCatching { StatFs(Environment.getDataDirectory().absolutePath) }.getOrNull()
        val extRoot = context.getExternalFilesDir(null)?.parentFile?.parentFile
        val extStat = extRoot?.let { runCatching { StatFs(it.absolutePath) }.getOrNull() }

        val ownCacheBytes = runCatching {
            context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)

        val roots = buildList {
            addAll(context.getExternalFilesDirs(null).filterNotNull())
            listOf(
                Environment.DIRECTORY_DOWNLOADS,
                Environment.DIRECTORY_MOVIES,
                Environment.DIRECTORY_DOCUMENTS
            ).forEach { dirType ->
                runCatching { Environment.getExternalStoragePublicDirectory(dirType) }
                    .getOrNull()?.let { add(it) }
            }
        }
        val scannedFiles = AccessibleStorageScanner.scanDirectories(roots)

        val internalTotal = internalStat?.totalBytes ?: 0L
        val internalFree = internalStat?.availableBytes ?: 0L

        StorageScanResult(
            internalTotalBytes = internalTotal,
            internalUsedBytes = (internalTotal - internalFree).coerceAtLeast(0L),
            internalFreeBytes = internalFree,
            externalTotalBytes = extStat?.totalBytes ?: 0L,
            externalFreeBytes = extStat?.availableBytes ?: 0L,
            appCacheSizeBytes = ownCacheBytes,
            largeFiles = scannedFiles.largeFiles,
            emptyDirectoryPaths = scannedFiles.emptyDirectoryPaths,
            tempFiles = scannedFiles.tempFiles,
            duplicateFileGroups = scannedFiles.duplicateFileGroups,
            totalRemovableFilesBytes = ownCacheBytes + scannedFiles.tempFiles.sumOf { it.sizeBytes },
            isExternalAvailable = extRoot != null && extStat != null,
            perAppCacheAccessible = false,
            measurementNote = "Measures accessible storage, Downloads, Movies & SHA-256 verified duplicates. Third-party app cache cleanup requires ADB/system privileges."
        )
    }

    @Suppress("DEPRECATION")
    private fun queryCategoryPackages(pm: PackageManager, category: String): Set<String> = runCatching {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        val resolved = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            pm.queryIntentActivities(intent, 0)
        }
        resolved.mapNotNull { it.activityInfo?.packageName }.toSet()
    }.getOrDefault(emptySet())
}

object TvSafeCleanupExecutor {

    fun executeItem(context: Context, item: LocalCleanupQueueItem): LocalCleanupQueueItem {
        if (item.tier == PackageSafetyTier.SYSTEM_CRITICAL) {
            return item.copy(
                status = CleanupItemStatus.SKIPPED,
                detail = "System-critical component protected by TVORA."
            )
        }

        return when (item.actionKind) {
            CleanupActionKind.CLEAR_OWN_CACHE -> {
                val cleared = runCatching {
                    val before = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                    before
                }
                cleared.fold(
                    onSuccess = { bytes ->
                        item.copy(
                            status = CleanupItemStatus.COMPLETED,
                            detail = "Cleared $bytes bytes from TVORA cache."
                        )
                    },
                    onFailure = { err ->
                        item.copy(status = CleanupItemStatus.FAILED, detail = err.message ?: "Cache clear failed")
                    }
                )
            }

            CleanupActionKind.DELETE_ACCESSIBLE_FILE -> {
                val path = item.filePath
                if (path.isNullOrBlank()) {
                    item.copy(status = CleanupItemStatus.FAILED, detail = "Invalid file path.")
                } else {
                    val f = File(path)
                    if (!f.exists()) {
                        item.copy(status = CleanupItemStatus.SKIPPED, detail = "File already absent.")
                    } else if (runCatching { f.delete() }.getOrDefault(false)) {
                        item.copy(status = CleanupItemStatus.COMPLETED, detail = "Deleted ${f.name}.")
                    } else {
                        item.copy(status = CleanupItemStatus.FAILED, detail = "OS denied write access to ${f.name}.")
                    }
                }
            }

            CleanupActionKind.UNINSTALL_USER_APP -> {
                val pkg = item.packageName ?: return item.copy(status = CleanupItemStatus.FAILED, detail = "Missing package.")
                val launched = runCatching {
                    val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", pkg, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }.isSuccess
                if (launched) {
                    item.copy(
                        status = CleanupItemStatus.REQUIRES_CONFIRMATION,
                        detail = "Opened Android TV system uninstall prompt for $pkg."
                    )
                } else {
                    item.copy(status = CleanupItemStatus.FAILED, detail = "System uninstall dialog unavailable.")
                }
            }

            CleanupActionKind.OPEN_APP_INFO,
            CleanupActionKind.DISABLE_VIA_ADB -> {
                val pkg = item.packageName ?: return item.copy(status = CleanupItemStatus.FAILED, detail = "Missing package.")
                val launched = runCatching {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }.isSuccess
                if (launched) {
                    item.copy(
                        status = CleanupItemStatus.REQUIRES_CONFIRMATION,
                        detail = "Opened TV App Info for $pkg (or use TVORA Phone Companion via ADB for batch pm disable-user)."
                    )
                } else {
                    item.copy(status = CleanupItemStatus.FAILED, detail = "Unable to open App Info screen.")
                }
            }

            CleanupActionKind.REMOVE_EMPTY_DIR -> {
                val path = item.filePath ?: return item.copy(status = CleanupItemStatus.FAILED, detail = "Invalid folder path.")
                val dir = File(path)
                if (!dir.exists()) {
                    item.copy(status = CleanupItemStatus.SKIPPED, detail = "Folder already removed.")
                } else if (dir.isDirectory && dir.listFiles()?.isEmpty() == true && runCatching { dir.delete() }.getOrDefault(false)) {
                    item.copy(status = CleanupItemStatus.COMPLETED, detail = "Removed empty folder ${dir.name}.")
                } else {
                    item.copy(status = CleanupItemStatus.FAILED, detail = "Folder is not empty or write access denied.")
                }
            }
        }
    }

    /**
     * Re-verifies pending system-confirmation items when the user returns from Android App Info / Uninstall dialog.
     * Never reports success unless PackageManager actually confirms package removal or disablement.
     */
    @Suppress("DEPRECATION")
    fun verifyPendingItem(context: Context, item: LocalCleanupQueueItem): LocalCleanupQueueItem {
        if (item.status != CleanupItemStatus.REQUIRES_CONFIRMATION) return item
        val pkg = item.packageName ?: return item
        val pm = context.packageManager
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
            } else {
                pm.getPackageInfo(pkg, 0)
            }
        }.getOrNull()

        return when (item.actionKind) {
            CleanupActionKind.UNINSTALL_USER_APP -> {
                if (info == null) {
                    item.copy(status = CleanupItemStatus.COMPLETED, detail = "Verified removed from device.")
                } else {
                    item.copy(status = CleanupItemStatus.SKIPPED, detail = "App still installed (cancelled at system prompt).")
                }
            }
            CleanupActionKind.OPEN_APP_INFO,
            CleanupActionKind.DISABLE_VIA_ADB -> {
                if (info?.applicationInfo?.enabled == false) {
                    item.copy(status = CleanupItemStatus.COMPLETED, detail = "Verified disabled in PackageManager.")
                } else {
                    item
                }
            }
            else -> item
        }
    }
}
