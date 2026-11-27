package com.codebyarnob.tvora.core.analyzer.scan

import com.codebyarnob.tvora.core.model.LargeFileEntry
import com.codebyarnob.tvora.core.model.PackageSafetyTier
import com.codebyarnob.tvora.core.model.ScanStage
import com.codebyarnob.tvora.core.model.ScanStageStatus
import com.codebyarnob.tvora.core.model.StorageScanResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ScanEngineAndClassifierTest {

    @Test
    fun `classifier protects system critical, hardware tv input, user overrides, and unknown packages`() {
        val critical = PackageClassifier.classify(
            PackageInspectionInput(
                packageName = "com.android.systemui",
                appLabel = "System UI",
                isSystemApp = true,
                isPersistent = true
            )
        )
        assertThat(critical.tier).isEqualTo(PackageSafetyTier.SYSTEM_CRITICAL)
        assertThat(critical.canDisable).isFalse()
        assertThat(critical.canUninstall).isFalse()

        val hardwareTv = PackageClassifier.classify(
            PackageInspectionInput(
                packageName = "com.oem.custom.hdmi",
                appLabel = "HDMI Input",
                isSystemApp = true,
                declaredServices = listOf("com.oem.custom.HdmiTvInputService")
            )
        )
        assertThat(hardwareTv.tier).isEqualTo(PackageSafetyTier.SYSTEM_CRITICAL)
        assertThat(hardwareTv.canDisable).isFalse()

        val userProtected = PackageClassifier.classify(
            PackageInspectionInput(
                packageName = "com.example.optionalapp",
                appLabel = "Optional",
                isSystemApp = false,
                isProtectedByUser = true
            )
        )
        assertThat(userProtected.tier).isEqualTo(PackageSafetyTier.RECOMMENDED_TO_KEEP)
        assertThat(userProtected.canUninstall).isFalse()
        assertThat(userProtected.canDisable).isFalse()

        val unknown = PackageClassifier.classify(
            PackageInspectionInput(
                packageName = "com.unknown.oem.module",
                appLabel = "Unknown OEM Module",
                isSystemApp = true
            )
        )
        assertThat(unknown.tier).isEqualTo(PackageSafetyTier.UNKNOWN)
        assertThat(unknown.canDisable).isFalse()
        assertThat(unknown.canUninstall).isFalse()
    }

    @Test
    fun `scan engine emits all 10 stages accurately, counts boot receivers, and preserves user protections`() = runTest {
        val fakeDataSource = object : ScanPlatformDataSource {
            override suspend fun readDeviceSummary() = DeviceScanSummary(
                deviceModel = "Test Android TV",
                androidVersion = "Android 14 (API 34)",
                isTvDevice = true,
                unsupportedCapabilities = listOf("Third-party cache API restricted")
            )

            override suspend fun loadInstalledPackages() = listOf(
                PackageInspectionInput("com.android.systemui", "System UI", isSystemApp = true, isPersistent = true),
                PackageInspectionInput(
                    "com.xiaomi.mitv.advertise",
                    "Xiaomi Ads",
                    isSystemApp = true,
                    declaredReceivers = listOf("com.xiaomi.mitv.BootCompletedReceiver")
                ),
                PackageInspectionInput("com.example.sideload", "My Sideload App", isSystemApp = false, estimatedApkBytes = 12_000_000L)
            )

            override suspend fun scanAccessibleStorage() = StorageScanResult(
                internalTotalBytes = 16_000_000_000L,
                internalUsedBytes = 6_000_000_000L,
                internalFreeBytes = 10_000_000_000L,
                externalTotalBytes = 0L,
                externalFreeBytes = 0L,
                appCacheSizeBytes = 2_000_000L,
                largeFiles = listOf(LargeFileEntry("/sdcard/Download/test.apk", 60_000_000L, "test.apk", "Installer APK")),
                isExternalAvailable = false
            )
        }

        val engine = TvScanEngine(fakeDataSource)
        val emissions = engine.scan(protectedPackages = setOf("com.example.sideload")).toList()

        assertThat(emissions).isNotEmpty()
        assertThat(emissions.last().stage).isEqualTo(ScanStage.FINALIZING)
        assertThat(emissions.last().percentComplete).isEqualTo(1.0f)
        assertThat(emissions.last().stageStates.all { it.status == ScanStageStatus.COMPLETED }).isTrue()

        val result = engine.lastResult!!
        assertThat(result.packages).hasSize(3)
        assertThat(result.protectedPackages).containsExactly("com.android.systemui", "com.example.sideload")
        val adsPkg = result.safeToReview.single()
        assertThat(adsPkg.packageName).isEqualTo("com.xiaomi.mitv.advertise")
        assertThat(adsPkg.bootReceiversCount).isEqualTo(1)
        assertThat(result.recommendations).isNotEmpty()
    }

    @Test
    fun `accessible storage scanner detects only sha256-verified duplicates and empty folders`() {
        val root = Files.createTempDirectory("tvora_storage_test").toFile()
        try {
            val payload = ByteArray(2048) { (it % 127).toByte() }
            val copy1 = File(root, "movie_a.tmp").apply { writeBytes(payload) }
            val copy2 = File(root, "different_name.dat").apply { writeBytes(payload) }
            // Same size as payload, different bytes -> must NOT be flagged duplicate
            val nonDuplicateSameNameHint = File(root, "movie_a_copy.dat").apply {
                writeBytes(ByteArray(2048) { 42 })
            }
            val emptyDir = File(root, "EmptyCacheFolder").apply { mkdirs() }

            val snap = AccessibleStorageScanner.scanDirectories(listOf(root))
            assertThat(snap.tempFiles.map { it.name }).contains("movie_a.tmp")
            assertThat(snap.emptyDirectoryPaths).contains(emptyDir.absolutePath)
            assertThat(snap.duplicateFileGroups).hasSize(1)
            val dupNames = snap.duplicateFileGroups.single().files.map { it.name }
            assertThat(dupNames).containsExactly(copy1.name, copy2.name)
            assertThat(dupNames).doesNotContain(nonDuplicateSameNameHint.name)
        } finally {
            root.deleteRecursively()
        }
    }
}
