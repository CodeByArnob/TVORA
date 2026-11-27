package com.codebyarnob.tvora.core.analyzer

import com.codebyarnob.tvora.core.compatibility.TvCompatibilityEngine
import com.codebyarnob.tvora.core.model.ConnectionMethod
import com.codebyarnob.tvora.core.model.OperationType
import com.codebyarnob.tvora.core.model.PackageRiskLevel
import com.codebyarnob.tvora.core.model.RestorePoint
import com.codebyarnob.tvora.core.model.RestorePointItem
import com.codebyarnob.tvora.core.model.TvDeviceInfo
import com.codebyarnob.tvora.core.model.TvOsFlavor
import com.codebyarnob.tvora.core.model.TvPackageInfo
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AnalyzerAndRecoveryTest {

    private val compat = TvCompatibilityEngine()
    private val analyzer = SmartTvAnalyzerEngine()

    private fun sampleDevice() = TvDeviceInfo(
        id = "tv_sony",
        brand = "Sony",
        manufacturer = "Sony",
        model = "BRAVIA 4K",
        product = "BRAVIA",
        board = "mt5895",
        deviceName = "Living Room Sony",
        androidVersion = "10",
        sdkInt = 29,
        buildFingerprint = "sony/bravia",
        securityPatch = "2024-01-05",
        osFlavor = TvOsFlavor.ANDROID_TV,
        ipAddress = "192.168.1.20",
        adbPort = 5555,
        connectionMethod = ConnectionMethod.LEGACY_TCP,
        bootId = "boot-1",
        installedAppCount = 5,
        userAppCount = 2,
        disabledAppCount = 0,
        storage = null,
        currentHomeComponent = "com.google.android.tvlauncher/.MainActivity",
        capabilities = emptyList()
    )

    @Test
    fun `analyzer classifies critical, profile-safe, caution, and unknown packages accurately`() {
        val dev = sampleDevice()
        val assessment = compat.assess(dev.id, dev.manufacturer, dev.brand, dev.model, dev.product, dev.sdkInt, dev.osFlavor)

        val pkgs = listOf(
            TvPackageInfo("com.android.systemui", "System UI", null, null, true, true, true, "/system/priv-app/SystemUI.apk", null),
            TvPackageInfo("com.sony.dtv.promotions", "Sony Promotions", null, null, true, true, true, "/vendor/app/Promos.apk", null),
            TvPackageInfo("com.google.android.tvrecommendations", "Recommendations", null, null, true, true, true, "/system/app/Rec.apk", null),
            TvPackageInfo("com.unknown.vendor.daemon", "Unknown Daemon", null, null, true, true, true, "/vendor/app/Unknown.apk", null),
            TvPackageInfo("com.custom.browser", "Custom Browser", null, null, false, true, true, "/data/app/browser.apk", 110L * 1024L * 1024L),
            TvPackageInfo("com.second.browser", "Second Browser", null, null, false, true, true, "/data/app/browser2.apk", 30L * 1024L * 1024L)
        )

        val report = analyzer.analyze(dev, pkgs, assessment, conservativeMode = true)
        val byPkg = report.findings.associateBy { it.packageInfo.packageName }

        assertThat(byPkg["com.android.systemui"]!!.riskLevel).isEqualTo(PackageRiskLevel.SYSTEM_CRITICAL)
        assertThat(byPkg["com.android.systemui"]!!.selectedForPlan).isFalse()

        assertThat(byPkg["com.sony.dtv.promotions"]!!.riskLevel).isEqualTo(PackageRiskLevel.SAFE_TO_REVIEW)
        assertThat(byPkg["com.sony.dtv.promotions"]!!.selectedForPlan).isTrue()

        assertThat(byPkg["com.google.android.tvrecommendations"]!!.riskLevel).isEqualTo(PackageRiskLevel.CAUTION)
        assertThat(byPkg["com.google.android.tvrecommendations"]!!.selectedForPlan).isFalse()

        // Unknown system packages must never be auto-selected
        assertThat(byPkg["com.unknown.vendor.daemon"]!!.riskLevel).isEqualTo(PackageRiskLevel.UNKNOWN)
        assertThat(byPkg["com.unknown.vendor.daemon"]!!.selectedForPlan).isFalse()

        // Duplicates & storage-heavy checks
        assertThat(report.duplicateGroups).isNotEmpty()
        assertThat(report.storageHeavyPackages.map { it.packageName }).contains("com.custom.browser")

        // Plan excludes system critical even if passed
        val plan = analyzer.buildCleanupPlan(dev, listOf(byPkg["com.android.systemui"]!!, byPkg["com.sony.dtv.promotions"]!!), assessment)
        assertThat(plan.items.map { it.packageName }).containsExactly("com.sony.dtv.promotions")
    }

    @Test
    fun `recovery script builder exports and imports roundtrip cleanly`() {
        val point = RestorePoint(
            id = "rp-1",
            deviceId = "tv_sony",
            deviceName = "Living Room Sony",
            deviceModel = "Sony BRAVIA",
            androidVersion = "10",
            createdAtMillis = 1700000000000L,
            summary = "Pre-cleanup snapshot",
            previousDefaultLauncher = "com.google.android.tvlauncher/.MainActivity",
            items = listOf(
                RestorePointItem(
                    packageName = "com.sony.dtv.promotions",
                    appLabel = "Sony Promotions",
                    wasEnabled = true,
                    wasInstalledForUser0 = true,
                    operationApplied = OperationType.DISABLE_FOR_USER
                )
            )
        )

        val script = RecoveryScriptBuilder.buildShellRollbackScript(point)
        assertThat(script).contains("adb shell pm enable --user 0 com.sony.dtv.promotions")
        assertThat(script).contains("adb shell cmd package set-home-activity --user 0 com.google.android.tvlauncher/.MainActivity")

        val json = RecoveryScriptBuilder.exportBundleJson("tv_sony", "Sony BRAVIA", "10", listOf(point))
        val imported = RecoveryScriptBuilder.importBundleJson(json).getOrThrow()
        assertThat(imported.restorePoints).hasSize(1)
        assertThat(imported.restorePoints.first().items.first().packageName).isEqualTo("com.sony.dtv.promotions")
        assertThat(imported.disclaimer).contains("factory resets")
    }
}
