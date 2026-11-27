package com.codebyarnob.tvora.data

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.codebyarnob.tvora.core.analyzer.scan.AccessibleStorageScanner
import com.codebyarnob.tvora.core.analyzer.scan.DeviceScanSummary
import com.codebyarnob.tvora.core.analyzer.scan.PackageInspectionInput
import com.codebyarnob.tvora.core.analyzer.scan.ScanPlatformDataSource
import com.codebyarnob.tvora.core.compatibility.TvCompatibilityEngine
import com.codebyarnob.tvora.core.model.LargeFileEntry
import com.codebyarnob.tvora.core.model.ScanStage
import com.codebyarnob.tvora.core.model.StorageScanResult
import com.codebyarnob.tvora.core.model.TvOsFlavor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Real on-device Android scanner data source using PackageManager, StatFs, and ActivityManager.
 * Clearly documents platform restrictions (e.g., third-party app caches on Android 11+).
 */
class AndroidLocalScanDataSource(
    private val context: Context,
    private val compatibilityEngine: TvCompatibilityEngine = TvCompatibilityEngine()
) : ScanPlatformDataSource {

    override suspend fun readDeviceSummary(): DeviceScanSummary = withContext(Dispatchers.IO) {
        val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTv = uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        val unsupported = mutableListOf(
            "Third-party app cache cleanup requires system permissions or authorized ADB (pm trim-caches).",
            "Background process memory/CPU attribution for other apps is restricted on Android 7+ without ADB."
        )
        DeviceScanSummary(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            isTvDevice = isTv,
            unsupportedStages = emptyMap(),
            unsupportedCapabilities = unsupported
        )
    }

    @Suppress("DEPRECATION")
    override suspend fun loadInstalledPackages(): List<PackageInspectionInput> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val rawFlags = PackageManager.GET_META_DATA or
            PackageManager.GET_PERMISSIONS or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.MATCH_DISABLED_COMPONENTS or
            PackageManager.MATCH_UNINSTALLED_PACKAGES

        val packages: List<PackageInfo> = if (Build.VERSION.SDK_INT >= 33) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(rawFlags.toLong()))
        } else {
            pm.getInstalledPackages(rawFlags)
        }

        val runningPkgs = readReportedRunningPackages()
        val compat = compatibilityEngine.assess(
            deviceId = Build.MODEL,
            manufacturer = Build.MANUFACTURER,
            brand = Build.BRAND,
            model = Build.MODEL,
            product = Build.PRODUCT,
            sdkInt = Build.VERSION.SDK_INT,
            osFlavor = if (pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) TvOsFlavor.ANDROID_TV else TvOsFlavor.UNKNOWN
        )
        val protectedByProfile = compat.matchedProfile?.protectedBrandPackages?.toSet().orEmpty()
        val safeHints = compat.matchedProfile?.safeCleanupPackages?.toSet().orEmpty()

        val leanbackSet = queryCategoryPackages(pm, Intent.CATEGORY_LEANBACK_LAUNCHER)
        val launcherSet = queryCategoryPackages(pm, Intent.CATEGORY_LAUNCHER)

        packages.mapNotNull { pkg ->
            val appInfo = pkg.applicationInfo ?: return@mapNotNull null
            val pkgName = pkg.packageName
            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrNull()?.takeIf { it.isNotBlank() } ?: pkgName
            val isSys = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSys = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val isPersistent = (appInfo.flags and ApplicationInfo.FLAG_PERSISTENT) != 0
            val installer = runCatching {
                if (Build.VERSION.SDK_INT >= 30) {
                    pm.getInstallSourceInfo(pkgName).installingPackageName
                } else {
                    pm.getInstallerPackageName(pkgName)
                }
            }.getOrNull()

            val apkSize = runCatching {
                appInfo.sourceDir?.let { File(it).takeIf(File::exists)?.length() } ?: 0L
            }.getOrDefault(0L)

            val services = pkg.services?.mapNotNull { it.name }.orEmpty()
            val receivers = pkg.receivers?.mapNotNull { it.name }.orEmpty()
            val perms = pkg.requestedPermissions?.toList().orEmpty()

            PackageInspectionInput(
                packageName = pkgName,
                appLabel = label,
                versionName = pkg.versionName ?: "—",
                versionCode = if (Build.VERSION.SDK_INT >= 28) pkg.longVersionCode else pkg.versionCode.toLong(),
                isSystemApp = isSys,
                isUpdatedSystemApp = isUpdatedSys,
                isPersistent = isPersistent,
                isEnabled = appInfo.enabled,
                hasLaunchIntent = pkgName in launcherSet || pm.getLaunchIntentForPackage(pkgName) != null,
                hasLeanbackIntent = pkgName in leanbackSet || pm.getLeanbackLaunchIntentForPackage(pkgName) != null,
                installerPackage = installer,
                sourceDir = appInfo.sourceDir.orEmpty(),
                dataDir = appInfo.dataDir.orEmpty(),
                firstInstallTimeMs = pkg.firstInstallTime,
                lastUpdateTimeMs = pkg.lastUpdateTime,
                estimatedApkBytes = apkSize,
                declaredServices = services,
                declaredReceivers = receivers,
                requestedPermissions = perms,
                isProcessReportedRunning = pkgName in runningPkgs,
                extraProtectedPackages = protectedByProfile,
                safeCleanupHints = safeHints
            )
        }
    }

    override suspend fun scanAccessibleStorage(): StorageScanResult = withContext(Dispatchers.IO) {
        val internalStat = runCatching { StatFs(Environment.getDataDirectory().absolutePath) }.getOrNull()
        val extRoot = context.getExternalFilesDir(null)?.parentFile?.parentFile
        val externalStat = extRoot?.let { runCatching { StatFs(it.absolutePath) }.getOrNull() }

        val internalTotal = internalStat?.totalBytes ?: 0L
        val internalFree = internalStat?.availableBytes ?: 0L
        val internalUsed = (internalTotal - internalFree).coerceAtLeast(0L)

        val externalTotal = externalStat?.totalBytes ?: 0L
        val externalFree = externalStat?.availableBytes ?: 0L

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
        val removableBytes = ownCacheBytes + scannedFiles.tempFiles.sumOf { it.sizeBytes }

        StorageScanResult(
            internalTotalBytes = internalTotal,
            internalUsedBytes = internalUsed,
            internalFreeBytes = internalFree,
            externalTotalBytes = externalTotal,
            externalFreeBytes = externalFree,
            appCacheSizeBytes = ownCacheBytes,
            largeFiles = scannedFiles.largeFiles,
            emptyDirectoryPaths = scannedFiles.emptyDirectoryPaths,
            tempFiles = scannedFiles.tempFiles,
            duplicateFileGroups = scannedFiles.duplicateFileGroups,
            totalRemovableFilesBytes = removableBytes,
            isExternalAvailable = extRoot != null && externalStat != null,
            perAppCacheAccessible = false,
            measurementNote = "Scans app-accessible storage, Downloads, Movies & Documents. Duplicates are SHA-256 verified. Third-party app cache totals require system/ADB access."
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

    private fun readReportedRunningPackages(): Set<String> = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return emptySet()
        am.runningAppProcesses?.flatMap { it.pkgList?.toList().orEmpty() }?.toSet().orEmpty()
    }.getOrDefault(emptySet())
}
