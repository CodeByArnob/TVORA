package com.codebyarnob.tvora.core.analyzer.scan

import com.codebyarnob.tvora.core.model.DuplicateFileGroup
import com.codebyarnob.tvora.core.model.LargeFileEntry
import java.io.File
import java.security.MessageDigest

data class AccessibleStorageFilesSnapshot(
    val largeFiles: List<LargeFileEntry>,
    val tempFiles: List<LargeFileEntry>,
    val emptyDirectoryPaths: List<String>,
    val duplicateFileGroups: List<DuplicateFileGroup>
)

/**
 * Shared pure-Kotlin file & verified SHA-256 duplicate scanner for user-accessible directories.
 * Never claims duplicates without exact byte-length + SHA-256 verification.
 */
object AccessibleStorageScanner {

    private const val LARGE_FILE_THRESHOLD_BYTES = 25L * 1024L * 1024L
    private const val OLD_DOWNLOAD_DAYS_MS = 30L * 24L * 60L * 60L * 1000L
    private const val MAX_HASH_SIZE_BYTES = 80L * 1024L * 1024L

    fun scanDirectories(
        roots: List<File>,
        nowMs: Long = System.currentTimeMillis()
    ): AccessibleStorageFilesSnapshot {
        val largeFiles = mutableListOf<LargeFileEntry>()
        val tempFiles = mutableListOf<LargeFileEntry>()
        val emptyDirs = mutableListOf<String>()
        val candidateFilesBySize = mutableMapOf<Long, MutableList<Pair<File, String>>>()

        roots.distinctBy { it.absolutePath }.forEach { root ->
            if (!root.exists() || !root.canRead()) return@forEach
            val rootIsDownloads = root.name.equals("Download", ignoreCase = true) ||
                root.name.equals("Downloads", ignoreCase = true)

            runCatching {
                root.walkTopDown().maxDepth(4).forEach { entry ->
                    if (entry.isDirectory && entry != root) {
                        val children = entry.listFiles()
                        if (children != null && children.isEmpty()) {
                            emptyDirs += entry.absolutePath
                        }
                    } else if (entry.isFile) {
                        val size = entry.length()
                        val lower = entry.name.lowercase()
                        val category = classifyFileCategory(
                            lowerName = lower,
                            size = size,
                            isDownloadsFolder = rootIsDownloads,
                            ageMs = (nowMs - entry.lastModified()).coerceAtLeast(0L)
                        )
                        when {
                            lower.endsWith(".tmp") || lower.endsWith(".log") || lower.endsWith(".bak") -> {
                                tempFiles += LargeFileEntry(entry.absolutePath, size, entry.name, "Temp / Log")
                            }
                            size >= LARGE_FILE_THRESHOLD_BYTES || lower.endsWith(".apk") ||
                                (rootIsDownloads && size >= 5L * 1024L * 1024L) -> {
                                largeFiles += LargeFileEntry(entry.absolutePath, size, entry.name, category)
                            }
                        }
                        if (size in 1024L..MAX_HASH_SIZE_BYTES && candidateFilesBySize.size < 400) {
                            candidateFilesBySize.getOrPut(size) { mutableListOf() } += entry to category
                        }
                    }
                }
            }
        }

        val duplicateGroups = mutableListOf<DuplicateFileGroup>()
        for ((size, group) in candidateFilesBySize) {
            if (group.size < 2) continue
            val byHash = mutableMapOf<String, MutableList<LargeFileEntry>>()
            for ((file, category) in group) {
                val hash = computeSha256(file) ?: continue
                byHash.getOrPut(hash) { mutableListOf() } += LargeFileEntry(
                    path = file.absolutePath,
                    sizeBytes = size,
                    name = file.name,
                    category = "$category (Verified Duplicate)"
                )
            }
            byHash.forEach { (hash, matches) ->
                if (matches.size >= 2) {
                    duplicateGroups += DuplicateFileGroup(
                        sha256Prefix = hash.take(12),
                        sizeEachBytes = size,
                        files = matches
                    )
                }
            }
        }

        return AccessibleStorageFilesSnapshot(
            largeFiles = largeFiles.sortedByDescending { it.sizeBytes }.take(35),
            tempFiles = tempFiles.sortedByDescending { it.sizeBytes }.take(35),
            emptyDirectoryPaths = emptyDirs.distinct().take(30),
            duplicateFileGroups = duplicateGroups.sortedByDescending { it.sizeEachBytes * (it.files.size - 1) }.take(15)
        )
    }

    private fun classifyFileCategory(
        lowerName: String,
        size: Long,
        isDownloadsFolder: Boolean,
        ageMs: Long
    ): String = when {
        lowerName.endsWith(".apk") -> "Installer APK"
        lowerName.endsWith(".mp4") || lowerName.endsWith(".mkv") || lowerName.endsWith(".mov") ||
            lowerName.endsWith(".avi") || lowerName.endsWith(".mp3") || lowerName.endsWith(".flac") -> "Media File"
        isDownloadsFolder && ageMs >= OLD_DOWNLOAD_DAYS_MS -> "Old Download (>30d)"
        isDownloadsFolder -> "Download"
        size >= LARGE_FILE_THRESHOLD_BYTES -> "Large File (>25 MB)"
        else -> "Accessible File"
    }

    private fun computeSha256(file: File): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16_384)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()
}
