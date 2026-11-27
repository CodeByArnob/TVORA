/*
 * SkyPaletteEngine, WallpaperMoodEngine, and FestivalSkinEngine are adapted in Kotlin
 * from CleanYourTV (https://github.com/Gathin23/cleanyourtv), MIT License, Copyright (c) 2026 Gathin.
 * Preserved under MIT License alongside THIRD_PARTY_NOTICES.md.
 */
package com.codebyarnob.tvora.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.service.dreams.DreamService
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.codebyarnob.tvora.core.model.UpstreamThemeEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale

/**
 * Pure-Kotlin port of CleanYourTV Sky.java:
 * Interpolates dark time-of-day gradient stops so Ambient/Sky backdrops transition
 * cleanly without washing out white typography or Glass bands.
 */
object SkyPaletteEngine {

    data class Stop(
        val minute: Int,
        val top: Int,
        val mid: Int,
        val bottom: Int,
        val sunAlpha: Int,
        val sunX: Float
    )

    data class Palette(
        val topArgb: Int,
        val midArgb: Int,
        val bottomArgb: Int,
        val sunAlpha: Int,
        val sunX: Float
    )

    private const val NIGHT_TOP = 0xFF04060E.toInt()
    private const val NIGHT_MID = 0xFF070C1A.toInt()
    private const val NIGHT_BOTTOM = 0xFF0B1326.toInt()

    private val STOPS = arrayOf(
        Stop(0, NIGHT_TOP, NIGHT_MID, NIGHT_BOTTOM, 0, 0.30f),
        Stop(320, NIGHT_TOP, NIGHT_MID, NIGHT_BOTTOM, 0, 0.30f),
        Stop(390, 0xFF160F2E.toInt(), 0xFF3B2352.toInt(), 0xFF8A4A6B.toInt(), 100, 0.24f),
        Stop(450, 0xFF12203F.toInt(), 0xFF5C3A63.toInt(), 0xFFD3674F.toInt(), 160, 0.30f),
        Stop(570, 0xFF0E1A33.toInt(), 0xFF1F3557.toInt(), 0xFF43648B.toInt(), 90, 0.38f),
        Stop(780, 0xFF0B1524.toInt(), 0xFF17304F.toInt(), 0xFF31587F.toInt(), 60, 0.50f),
        Stop(1020, 0xFF0D1526.toInt(), 0xFF20395C.toInt(), 0xFF4C5470.toInt(), 90, 0.62f),
        Stop(1140, 0xFF1B1030.toInt(), 0xFF6C2E52.toInt(), 0xFFE2704A.toInt(), 190, 0.76f),
        Stop(1185, 0xFF140C27.toInt(), 0xFF4A2049.toInt(), 0xFFA54A5C.toInt(), 130, 0.82f),
        Stop(1260, 0xFF0A0A1C.toInt(), 0xFF191230.toInt(), 0xFF3A1F49.toInt(), 60, 0.86f),
        Stop(1350, NIGHT_TOP, NIGHT_MID, NIGHT_BOTTOM, 0, 0.30f),
        Stop(1440, NIGHT_TOP, NIGHT_MID, NIGHT_BOTTOM, 0, 0.30f)
    )

    fun atMinute(minuteOfDay: Int): Palette {
        val m = minuteOfDay.coerceIn(0, 1440)
        var a = STOPS[0]
        var b = STOPS.last()
        for (i in 0 until STOPS.lastIndex) {
            if (m in STOPS[i].minute..STOPS[i + 1].minute) {
                a = STOPS[i]
                b = STOPS[i + 1]
                break
            }
        }
        val t = if (b.minute == a.minute) 0f else (m - a.minute).toFloat() / (b.minute - a.minute).toFloat()
        return Palette(
            topArgb = lerpColor(a.top, b.top, t),
            midArgb = lerpColor(a.mid, b.mid, t),
            bottomArgb = lerpColor(a.bottom, b.bottom, t),
            sunAlpha = Math.round(a.sunAlpha + (b.sunAlpha - a.sunAlpha) * t),
            sunX = a.sunX + (b.sunX - a.sunX) * t
        )
    }

    private fun lerpColor(from: Int, to: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val a = Math.round(((from ushr 24) and 0xFF) + (((to ushr 24) and 0xFF) - ((from ushr 24) and 0xFF)) * f)
        val r = Math.round(((from ushr 16) and 0xFF) + (((to ushr 16) and 0xFF) - ((from ushr 16) and 0xFF)) * f)
        val g = Math.round(((from ushr 8) and 0xFF) + (((to ushr 8) and 0xFF) - ((from ushr 8) and 0xFF)) * f)
        val b = Math.round((from and 0xFF) + ((to and 0xFF) - (from and 0xFF)) * f)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}

/**
 * Pure-Kotlin port of CleanYourTV WallpaperMood.java:
 * Selects "morning", "evening", or "night" wallpaper subset based on time of day.
 */
object WallpaperMoodEngine {
    fun currentMood(nowMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val minute = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return when {
            minute in (6 * 60)..(12 * 60 - 1) -> "morning"
            minute in (12 * 60)..(19 * 60 - 1) -> "evening"
            else -> "night"
        }
    }

    fun filterForMood(
        wallpapers: List<String>,
        moods: Map<String, List<String>>?,
        nowMillis: Long
    ): List<String> {
        if (wallpapers.isEmpty() || moods.isNullOrEmpty()) return wallpapers
        val targetNames = moods[currentMood(nowMillis)]?.toSet().orEmpty()
        if (targetNames.isEmpty()) return wallpapers
        val subset = wallpapers.filter { path ->
            val fileName = path.substringAfterLast('/')
            fileName in targetNames || path in targetNames
        }
        return subset.ifEmpty { wallpapers }
    }
}

/**
 * Pure-Kotlin port of CleanYourTV Festival.java:
 * Handles dussehra, diwali, and halloween skins with automatic expiration after festivalUntil.
 */
data class ActiveFestivalSkin(
    val name: String,
    val isActiveToday: Boolean,
    val isHalloween: Boolean,
    val greetingOverride: String?,
    val accentHexOverride: Long?
) {
    companion object {
        val NONE = ActiveFestivalSkin("", false, false, null, null)

        fun resolve(skinName: String, untilIso: String): ActiveFestivalSkin {
            val clean = skinName.trim().lowercase(Locale.ROOT)
            if (clean.isEmpty()) return NONE
            if (untilIso.isNotBlank()) {
                val endDate = runCatching { LocalDate.parse(untilIso.trim()) }.getOrNull() ?: return NONE
                if (LocalDate.now().isAfter(endDate)) return NONE
            }
            val greeting = when (clean) {
                "dussehra" -> "HAPPY DUSSEHRA"
                "diwali" -> "HAPPY DIWALI"
                "halloween" -> "HAPPY HALLOWEEN"
                else -> null
            }
            val accent = if (clean == "halloween") 0xFFFF7A1AL else 0xFFFFB23CL
            return ActiveFestivalSkin(
                name = clean,
                isActiveToday = true,
                isHalloween = clean == "halloween",
                greetingOverride = greeting,
                accentHexOverride = accent
            )
        }
    }
}

/**
 * Reads upstream CleanYourTV theme catalog & memory-bounded 1080p wallpaper bitmaps
 * from `assets/themes/` without leaking bitmaps across rapid theme switches.
 */
object ThemeAssetLoader {
    private val json = Json { ignoreUnknownKeys = true }
    @Volatile
    private var cachedCatalog: List<UpstreamThemeEntry>? = null

    private var lastCacheKey: String? = null
    private var lastBitmap: Bitmap? = null

    fun loadCatalog(context: Context): List<UpstreamThemeEntry> {
        cachedCatalog?.let { return it }
        val loaded = runCatching {
            context.assets.open("themes/cleanyourtv_themes.json").bufferedReader().use { r ->
                json.decodeFromString<List<UpstreamThemeEntry>>(r.readText())
            }
        }.getOrDefault(emptyList())
        cachedCatalog = loaded
        return loaded
    }

    fun findBySlug(context: Context, slug: String?): UpstreamThemeEntry? {
        if (slug.isNullOrBlank()) return null
        return loadCatalog(context).firstOrNull { it.slug == slug }
    }

    suspend fun loadThemeBitmap(
        context: Context,
        slug: String,
        relativePath: String,
        preferTrueColor: Boolean = false
    ): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$slug/$relativePath/$preferTrueColor"
        synchronized(this@ThemeAssetLoader) {
            if (lastCacheKey == key && lastBitmap?.isRecycled == false) {
                return@withContext lastBitmap
            }
        }
        val assetPath = "themes/$slug/$relativePath"
        val decoded = decodeSampledAsset(
            openStream = { context.assets.open(assetPath) },
            maxW = 1920,
            maxH = 1080,
            preferTrueColor = preferTrueColor
        ) ?: return@withContext null

        synchronized(this@ThemeAssetLoader) {
            lastCacheKey = key
            lastBitmap = decoded
        }
        decoded
    }

    private fun decodeSampledAsset(
        openStream: () -> InputStream,
        maxW: Int,
        maxH: Int,
        preferTrueColor: Boolean
    ): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream().use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > maxW * 2 || bounds.outHeight / sample > maxH * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = if (preferTrueColor) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
        }
        openStream().use { BitmapFactory.decodeStream(it, null, opts) }
    }.getOrNull()
}

/**
 * Official Android DreamService allowing Android TV Settings -> Screen Saver
 * to select TVORA's pure-black drifting clock screensaver.
 */
class TvClockDreamService : DreamService() {
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = false

        val cfg = LauncherConfigRepository.load(this)
        val outfitFace = runCatching { ResourcesCompat.getFont(this, R.font.outfit) }.getOrNull()

        val root = FrameLayout(this).apply {
            setBackgroundColor(0xFF000000.toInt())
        }
        val stack = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
            setPadding(84, 64, 84, 64)
        }
        val clockView = TextClock(this).apply {
            textSize = 72f
            setTextColor(0xFFF8FAFC.toInt())
            format12Hour = if (cfg.clock24Hour) "HH:mm" else "h:mm a"
            format24Hour = "HH:mm"
            outfitFace?.let { typeface = it }
        }
        val dateView = TextClock(this).apply {
            textSize = 20f
            setTextColor(cfg.accentColor.argbHex.toInt())
            format12Hour = "EEEE, MMMM d"
            format24Hour = "EEEE, MMMM d"
            outfitFace?.let { typeface = it }
        }
        val badgeView = TextView(this).apply {
            text = "TVORA · ${cfg.themeName}"
            textSize = 13f
            setTextColor(0xFF94A3B8.toInt())
            setPadding(0, 14, 0, 0)
        }
        stack.addView(clockView)
        stack.addView(dateView)
        stack.addView(badgeView)

        val lp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.START
        )
        root.addView(stack, lp)
        setContentView(root)
    }
}
