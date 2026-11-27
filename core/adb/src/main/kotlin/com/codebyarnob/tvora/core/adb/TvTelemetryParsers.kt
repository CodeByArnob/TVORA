package com.codebyarnob.tvora.core.adb

import com.codebyarnob.tvora.core.model.TvStorageInfo
import kotlin.math.roundToLong

/**
 * Pure parser helpers for structured TV shell outputs (`getprop`, `df`, `pm`, `dumpsys`).
 * Isolated so every parser rule is covered by deterministic JVM unit tests.
 */
object TvTelemetryParsers {

    fun parseGetPropOutput(stdout: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        val regex = Regex("""^\[([^\]]+)\]: \[(.*)]$""")
        for (line in stdout.lineSequence()) {
            val match = regex.matchEntire(line.trim()) ?: continue
            map[match.groupValues[1]] = match.groupValues[2]
        }
        return map
    }

    /**
     * Parses `df -k /data` output (in KiB blocks) into [TvStorageInfo], or null when inaccessible.
     */
    fun parseDfKilobytesOutput(stdout: String): TvStorageInfo? {
        val lines = stdout.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("Filesystem", ignoreCase = true) }
            .toList()
        if (lines.isEmpty()) return null

        // Handle wrapped filesystem names across two lines if present
        val tokens = lines.joinToString(" ").split(Regex("\\s+"))
        if (tokens.size < 6) return null
        val mount = tokens.last()
        // Typical columns: Filesystem 1K-blocks Used Available Use% Mounted-on
        val availKb = tokens[tokens.size - 3].toLongOrNull() ?: return null
        val usedKb = tokens[tokens.size - 4].toLongOrNull() ?: return null
        val totalKb = tokens[tokens.size - 5].toLongOrNull() ?: (usedKb + availKb)

        return TvStorageInfo(
            totalBytes = totalKb * 1024L,
            availableBytes = availKb * 1024L,
            usedBytes = usedKb * 1024L,
            mountPoint = mount
        )
    }

    /**
     * Parses `pm list packages -f` lines (`package:/system/app/Foo/Foo.apk=com.example.foo`).
     */
    fun parsePmListPackagesWithPath(stdout: String): Map<String, String?> {
        val result = LinkedHashMap<String, String?>()
        for (rawLine in stdout.lineSequence()) {
            val line = rawLine.trim()
            if (!line.startsWith("package:")) continue
            val body = line.removePrefix("package:")
            val eqIdx = body.lastIndexOf('=')
            if (eqIdx > 0 && eqIdx < body.length - 1) {
                val path = body.substring(0, eqIdx).trim()
                val pkg = body.substring(eqIdx + 1).trim()
                result[pkg] = path
            } else if (body.isNotBlank()) {
                result[body] = null
            }
        }
        return result
    }

    fun parsePackageSet(stdout: String): Set<String> =
        stdout.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").substringAfterLast('=').trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    /**
     * Parses `cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME`
     * or `dumpsys` output into a component string such as `com.google.android.tvlauncher/.MainActivity`.
     */
    fun parseResolvedHomeComponent(stdout: String): String? {
        for (line in stdout.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.contains('/') && !trimmed.startsWith("priority", ignoreCase = true) && !trimmed.contains(' ')) {
                return trimmed
            }
        }
        return null
    }

    fun formatBytesReadable(bytes: Long?): String {
        if (bytes == null || bytes < 0L) return "Unavailable"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "${kb.roundToLong()} KB"
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(java.util.Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(java.util.Locale.US, "%.2f GB", gb)
    }
}
