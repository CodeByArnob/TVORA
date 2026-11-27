package com.codebyarnob.tvora.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class TvInstalledApp(
    val packageName: String,
    val label: String,
    val banner: ImageBitmap?,
    val icon: ImageBitmap?,
    val isLeanback: Boolean,
    val lastUpdateTime: Long,
    val ambientColorHex: Long?
)

object TvAppCatalogLoader {

    @Suppress("DEPRECATION")
    fun loadInstalledTvApps(context: Context): List<TvInstalledApp> {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val map = linkedMapOf<String, TvInstalledApp>()

        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val leanbackResolved = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(leanbackIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            pm.queryIntentActivities(leanbackIntent, 0)
        }
        val standardResolved = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            pm.queryIntentActivities(launcherIntent, 0)
        }

        fun resolveLastUpdated(pkg: String): Long = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L)).lastUpdateTime
            } else {
                pm.getPackageInfo(pkg, 0).lastUpdateTime
            }
        }.getOrDefault(0L)

        for (ri in leanbackResolved) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == selfPkg || pkg in map) continue
            val label = ri.loadLabel(pm)?.toString()?.ifBlank { pkg } ?: pkg
            val bannerDrawable = runCatching { ri.activityInfo?.loadBanner(pm) }.getOrNull()
                ?: runCatching { pm.getApplicationBanner(pkg) }.getOrNull()
            val iconDrawable = runCatching { ri.loadIcon(pm) }.getOrNull()
            val ambientHex = TvSystemBridge.sampleAmbientColorHex(bannerDrawable ?: iconDrawable)
            map[pkg] = TvInstalledApp(
                packageName = pkg,
                label = label,
                banner = bannerDrawable?.toImageBitmap(320, 180),
                icon = iconDrawable?.toImageBitmap(96, 96),
                isLeanback = true,
                lastUpdateTime = resolveLastUpdated(pkg),
                ambientColorHex = ambientHex
            )
        }

        for (ri in standardResolved) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == selfPkg || pkg in map) continue
            val label = ri.loadLabel(pm)?.toString()?.ifBlank { pkg } ?: pkg
            val iconDrawable = runCatching { ri.loadIcon(pm) }.getOrNull()
            val ambientHex = TvSystemBridge.sampleAmbientColorHex(iconDrawable)
            map[pkg] = TvInstalledApp(
                packageName = pkg,
                label = label,
                banner = null,
                icon = iconDrawable?.toImageBitmap(96, 96),
                isLeanback = false,
                lastUpdateTime = resolveLastUpdated(pkg),
                ambientColorHex = ambientHex
            )
        }

        return map.values.sortedWith(
            compareByDescending<TvInstalledApp> { it.isLeanback }.thenBy { it.label.lowercase() }
        )
    }

    fun launchApp(context: Context, packageName: String) {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openAppInfo(context: Context, packageName: String) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openTvSettings(context: Context) {
        val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openNetworkSettings(context: Context) {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val started = runCatching { context.startActivity(intent) }.isSuccess
        if (!started) openTvSettings(context)
    }

    private fun Drawable.toImageBitmap(maxWidth: Int, maxHeight: Int): ImageBitmap? = runCatching {
        if (this is BitmapDrawable && bitmap != null) {
            return bitmap.asImageBitmap()
        }
        val w = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxWidth) ?: maxWidth
        val h = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxHeight) ?: maxHeight
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bmp.asImageBitmap()
    }.getOrNull()
}
