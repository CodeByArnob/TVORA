package com.codebyarnob.tvora.launcher

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

data class TvHardwareInput(
    val id: String,
    val label: String,
    val kind: String,
    val stateLabel: String,
    val isConnected: Boolean
)

data class TvNetworkSnapshot(
    val label: String,
    val isConnected: Boolean,
    val isEthernet: Boolean
)

data class TvSystemStrip(
    val freeRamMb: Long,
    val totalRamMb: Long,
    val freeStorageGb: Double
) {
    fun formatSummary(): String {
        val gbText = String.format(Locale.US, "%.1f GB free", freeStorageGb)
        return "RAM ${freeRamMb}/${totalRamMb} MB | Storage $gbText"
    }
}

object TvSystemBridge {

    fun loadHardwareInputs(context: Context): List<TvHardwareInput> = runCatching {
        val mgr = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
            ?: return emptyList()
        mgr.tvInputList.mapNotNull { info ->
            if (info.isHidden(context)) return@mapNotNull null
            val rawLabel = info.loadCustomLabel(context)?.toString()?.takeIf { it.isNotBlank() }
                ?: info.loadLabel(context)?.toString()?.takeIf { it.isNotBlank() }
                ?: info.id
            val state = runCatching { mgr.getInputState(info.id) }.getOrDefault(TvInputManager.INPUT_STATE_DISCONNECTED)
            val (stateText, active) = when (state) {
                TvInputManager.INPUT_STATE_CONNECTED -> "Connected" to true
                TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> "Standby" to false
                else -> "Disconnected" to false
            }
            val kindLabel = when (info.type) {
                TvInputInfo.TYPE_HDMI -> "HDMI"
                TvInputInfo.TYPE_TUNER -> "Live TV"
                TvInputInfo.TYPE_COMPOSITE -> "AV / Composite"
                TvInputInfo.TYPE_COMPONENT -> "Component"
                TvInputInfo.TYPE_VGA -> "VGA"
                TvInputInfo.TYPE_DISPLAY_PORT -> "DisplayPort"
                else -> "Input"
            }
            TvHardwareInput(
                id = info.id,
                label = rawLabel,
                kind = kindLabel,
                stateLabel = stateText,
                isConnected = active
            )
        }.sortedByDescending { it.isConnected }
    }.getOrDefault(emptyList())

    fun launchHardwareInput(context: Context, inputId: String) {
        runCatching {
            val uri = TvContract.buildChannelUriForPassthroughInput(inputId)
            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun readNetworkSnapshot(context: Context): TvNetworkSnapshot = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return TvNetworkSnapshot("Network Unavailable", false, false)
        val active = cm.activeNetwork ?: return TvNetworkSnapshot("Offline", false, false)
        val caps = cm.getNetworkCapabilities(active) ?: return TvNetworkSnapshot("Offline", false, false)
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isEth = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        when {
            isEth -> TvNetworkSnapshot(if (validated) "Ethernet" else "Ethernet (Limited)", true, true)
            isWifi -> TvNetworkSnapshot(if (validated) "Wi-Fi" else "Wi-Fi (Limited)", true, false)
            validated -> TvNetworkSnapshot("Connected", true, false)
            else -> TvNetworkSnapshot("Offline", false, false)
        }
    }.getOrDefault(TvNetworkSnapshot("Offline", false, false))

    fun readSystemStrip(context: Context): TvSystemStrip? = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return null
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val freeMb = memInfo.availMem / (1024L * 1024L)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        TvSystemStrip(freeMb, totalMb, freeGb)
    }.getOrNull()

    fun sampleAmbientColorHex(drawable: Drawable?): Long? {
        if (drawable == null) return null
        return runCatching {
            val bmp = when {
                drawable is BitmapDrawable && drawable.bitmap != null ->
                    Bitmap.createScaledBitmap(drawable.bitmap, 12, 12, true)
                else -> {
                    val b = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
                    val c = android.graphics.Canvas(b)
                    drawable.setBounds(0, 0, 12, 12)
                    drawable.draw(c)
                    b
                }
            }
            var bestR = 0L
            var bestG = 0L
            var bestB = 0L
            var count = 0
            val hsv = FloatArray(3)
            for (y in 0 until bmp.height) {
                for (x in 0 until bmp.width) {
                    val px = bmp.getPixel(x, y)
                    if (AndroidColor.alpha(px) < 128) continue
                    AndroidColor.colorToHSV(px, hsv)
                    if (hsv[1] > 0.25f && hsv[2] in 0.18f..0.95f) {
                        bestR += AndroidColor.red(px)
                        bestG += AndroidColor.green(px)
                        bestB += AndroidColor.blue(px)
                        count++
                    }
                }
            }
            if (bmp != (drawable as? BitmapDrawable)?.bitmap) bmp.recycle()
            if (count == 0) return null
            val r = (bestR / count).toInt().coerceIn(0, 255)
            val g = (bestG / count).toInt().coerceIn(0, 255)
            val b = (bestB / count).toInt().coerceIn(0, 255)
            (0xFF000000L) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
        }.getOrNull()
    }

    fun saveResizedCustomWallpaper(context: Context, uri: Uri): String? = runCatching {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        var sample = 1
        while (srcW / sample > 1920 || srcH / sample > 1080) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = if (Build.VERSION.SDK_INT >= 26) Bitmap.Config.RGB_565 else Bitmap.Config.RGB_565
        }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val outFile = File(context.filesDir, "custom_tvora_wallpaper.jpg")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos)
        }
        bitmap.recycle()
        outFile.absolutePath
    }.getOrNull()

    fun loadCustomWallpaperBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }
}
