package com.codebyarnob.tvora.core.analyzer

import com.codebyarnob.tvora.core.model.AnalyzerFinding
import com.codebyarnob.tvora.core.model.CleanupPlan
import com.codebyarnob.tvora.core.model.CleanupPlanItem
import com.codebyarnob.tvora.core.model.CompatibilityAssessment
import com.codebyarnob.tvora.core.model.DuplicatePackageGroup
import com.codebyarnob.tvora.core.model.OperationType
import com.codebyarnob.tvora.core.model.PackageCategory
import com.codebyarnob.tvora.core.model.PackageRiskLevel
import com.codebyarnob.tvora.core.model.TvAnalysisReport
import com.codebyarnob.tvora.core.model.TvDeviceInfo
import com.codebyarnob.tvora.core.model.TvPackageInfo
import java.util.UUID

/**
 * Produces a deterministic, evidence-backed [TvAnalysisReport] from live TV packages
 * and compatibility rules, plus builds explicit user-reviewable [CleanupPlan]s.
 */
class SmartTvAnalyzerEngine {

    fun analyze(
        deviceInfo: TvDeviceInfo,
        packages: List<TvPackageInfo>,
        compatibility: CompatibilityAssessment,
        conservativeMode: Boolean = true
    ): TvAnalysisReport {
        val protectedByProfile = compatibility.matchedProfile?.protectedBrandPackages?.toSet().orEmpty()
        val safeCleanupByProfile = compatibility.matchedProfile?.safeCleanupPackages?.toSet().orEmpty()

        val findings = packages.map { pkg ->
            classifyPackage(
                pkg = pkg,
                protectedByProfile = protectedByProfile,
                safeCleanupByProfile = safeCleanupByProfile,
                conservativeMode = conservativeMode
            )
        }.sortedWith(
            compareBy<AnalyzerFinding>(
                { it.riskLevel.ordinal },
                { !(it.selectedForPlan) },
                { it.packageInfo.appLabel.lowercase() }
            )
        )

        val duplicates = detectDuplicateGroups(packages)
        val storageHeavy = packages
            .filter { (it.totalKnownSizeBytes ?: 0L) >= STORAGE_HEAVY_THRESHOLD_BYTES }
            .sortedByDescending { it.totalKnownSizeBytes ?: 0L }
            .take(15)

        return TvAnalysisReport(
            deviceId = deviceInfo.id,
            deviceTitle = "${deviceInfo.manufacturer} ${deviceInfo.model}".trim(),
            scannedAtMillis = System.currentTimeMillis(),
            totalPackages = packages.size,
            userPackages = packages.count { !it.isSystemApp },
            systemPackages = packages.count { it.isSystemApp },
            disabledPackages = packages.count { !it.isEnabled },
            storageInfo = deviceInfo.storage,
            findings = findings,
            duplicateGroups = duplicates,
            storageHeavyPackages = storageHeavy,
            compatibilityAssessment = compatibility
        )
    }

    private fun classifyPackage(
        pkg: TvPackageInfo,
        protectedByProfile: Set<String>,
        safeCleanupByProfile: Set<String>,
        conservativeMode: Boolean
    ): AnalyzerFinding {
        val rule = TvPackageKnowledgeBase.matchRule(pkg.packageName)

        // 1. Hard critical guard from profile or knowledge base
        if (pkg.packageName in protectedByProfile ||
            rule?.riskLevel == PackageRiskLevel.SYSTEM_CRITICAL ||
            pkg.isCurrentDefaultLauncher
        ) {
            return AnalyzerFinding(
                packageInfo = pkg,
                riskLevel = PackageRiskLevel.SYSTEM_CRITICAL,
                categories = rule?.categories ?: setOf(PackageCategory.SYSTEM_CORE),
                reason = rule?.reason ?: if (pkg.isCurrentDefaultLauncher) {
                    "Currently active default Home launcher on this TV."
                } else {
                    "Protected by this TV's compatibility profile for hardware/input/Wi-Fi stability."
                },
                evidence = rule?.evidence ?: "Compatibility profile protection list.",
                expectedImpact = "Protected - TVORA never includes critical packages in cleanup plans.",
                potentialSideEffects = rule?.sideEffects ?: "Disabling could interrupt TV settings, Wi-Fi, or inputs.",
                recommendedOperation = null,
                selectedForPlan = false,
                restoreAvailable = false
            )
        }

        // 2. Profile-verified safe cleanup package (never downgrade a CAUTION rule)
        if (pkg.packageName in safeCleanupByProfile && rule?.riskLevel != PackageRiskLevel.CAUTION) {
            val cats = mutableSetOf<PackageCategory>()
            rule?.categories?.let { cats.addAll(it) }
            if (cats.isEmpty()) cats.add(PackageCategory.PARTNER_BLOAT)
            if (pkg.hasRunningService) cats.add(PackageCategory.TELEMETRY_TRACKING)
            if ((pkg.totalKnownSizeBytes ?: 0L) >= STORAGE_HEAVY_THRESHOLD_BYTES) {
                cats.add(PackageCategory.STORAGE_HEAVY)
            }

            return AnalyzerFinding(
                packageInfo = pkg,
                riskLevel = PackageRiskLevel.SAFE_TO_REVIEW,
                categories = cats,
                reason = rule?.reason
                    ?: "Listed as an optional manufacturer/partner component for this TV model profile.",
                evidence = rule?.evidence ?: "Matched against TV compatibility profile.",
                expectedImpact = rule?.expectedImpact
                    ?: "Disables this optional package for user 0 while keeping it reversible.",
                potentialSideEffects = rule?.sideEffects
                    ?: "Features specific to this partner app will be hidden until re-enabled.",
                recommendedOperation = if (pkg.isEnabled) OperationType.DISABLE_FOR_USER else null,
                selectedForPlan = pkg.isEnabled,
                restoreAvailable = true
            )
        }

        // 3. Known knowledge-base rule
        if (rule != null) {
            val cats = rule.categories.toMutableSet()
            if ((pkg.totalKnownSizeBytes ?: 0L) >= STORAGE_HEAVY_THRESHOLD_BYTES) {
                cats.add(PackageCategory.STORAGE_HEAVY)
            }
            val preselect = !conservativeMode &&
                rule.riskLevel == PackageRiskLevel.SAFE_TO_REVIEW &&
                pkg.isEnabled

            return AnalyzerFinding(
                packageInfo = pkg,
                riskLevel = rule.riskLevel,
                categories = cats,
                reason = rule.reason,
                evidence = rule.evidence,
                expectedImpact = rule.expectedImpact,
                potentialSideEffects = rule.sideEffects,
                recommendedOperation = if (pkg.isEnabled && rule.riskLevel != PackageRiskLevel.SYSTEM_CRITICAL) {
                    OperationType.DISABLE_FOR_USER
                } else {
                    null
                },
                selectedForPlan = preselect,
                restoreAvailable = true
            )
        }

        // 4. User-installed applications
        if (!pkg.isSystemApp) {
            val cats = mutableSetOf(PackageCategory.USER_INSTALLED)
            if ((pkg.totalKnownSizeBytes ?: 0L) >= STORAGE_HEAVY_THRESHOLD_BYTES) {
                cats.add(PackageCategory.STORAGE_HEAVY)
            }
            return AnalyzerFinding(
                packageInfo = pkg,
                riskLevel = PackageRiskLevel.LOW_RISK,
                categories = cats,
                reason = "User-installed application (not part of the factory system image).",
                evidence = "Installed under /data/app (isSystemApp=false).",
                expectedImpact = "Disabling stops launch and background wakeups; uninstalling a user app frees its /data storage.",
                potentialSideEffects = "You will lose access to this app unless reinstalled or re-enabled.",
                recommendedOperation = OperationType.DISABLE_FOR_USER,
                selectedForPlan = false,
                restoreAvailable = true
            )
        }

        // 5. Unknown system package -> UNKNOWN (never auto-disabled!)
        val unknownCats = mutableSetOf(PackageCategory.UNCLASSIFIED)
        if (pkg.hasRunningService) unknownCats.add(PackageCategory.TELEMETRY_TRACKING)
        if ((pkg.totalKnownSizeBytes ?: 0L) >= STORAGE_HEAVY_THRESHOLD_BYTES) {
            unknownCats.add(PackageCategory.STORAGE_HEAVY)
        }

        return AnalyzerFinding(
            packageInfo = pkg,
            riskLevel = PackageRiskLevel.UNKNOWN,
            categories = unknownCats,
            reason = "System package not present in TVORA's verified knowledge base or this TV's profile.",
            evidence = "Installed on system/vendor partition (${pkg.installPath ?: "system image"}).",
            expectedImpact = "TVORA never recommends disabling unclassified system packages automatically.",
            potentialSideEffects = "Disabling an unknown OEM system component could affect audio, HDMI inputs, CEC, or remote pairing.",
            recommendedOperation = null,
            selectedForPlan = false,
            restoreAvailable = true
        )
    }

    private fun detectDuplicateGroups(packages: List<TvPackageInfo>): List<DuplicatePackageGroup> {
        val enabled = packages.filter { it.isEnabled }
        val groups = mutableListOf<DuplicatePackageGroup>()

        val browsers = enabled.filter {
            val n = it.packageName.lowercase()
            n.contains("browser") || n.contains("chrome") || n.contains("firefox") || n.contains("puffin")
        }
        if (browsers.size > 1) {
            groups += DuplicatePackageGroup(
                groupTitle = "Multiple Web Browsers (${browsers.size})",
                packageNames = browsers.map { it.packageName },
                note = "Keep one preferred browser and optionally disable unused browsers."
            )
        }

        val fileManagers = enabled.filter {
            val n = it.packageName.lowercase()
            n.contains("filemanager") || n.contains("explorer") || n.contains("files") && !n.contains("documentsui")
        }
        if (fileManagers.size > 1) {
            groups += DuplicatePackageGroup(
                groupTitle = "Multiple File Managers (${fileManagers.size})",
                packageNames = fileManagers.map { it.packageName },
                note = "Redundant file manager apps detected."
            )
        }

        val stores = enabled.filter {
            val n = it.packageName.lowercase()
            n.contains("appmarket") || n.contains("appstore") || n.contains("vending") || n.contains("aptoide")
        }
        if (stores.size > 1) {
            groups += DuplicatePackageGroup(
                groupTitle = "Multiple App Stores (${stores.size})",
                packageNames = stores.map { it.packageName },
                note = "Keep Google Play Store (com.android.vending) enabled; OEM secondary stores can be reviewed."
            )
        }
        return groups
    }

    fun buildCleanupPlan(
        deviceInfo: TvDeviceInfo,
        selectedFindings: List<AnalyzerFinding>,
        compatibility: CompatibilityAssessment
    ): CleanupPlan {
        val items = selectedFindings
            .filter { it.riskLevel != PackageRiskLevel.SYSTEM_CRITICAL }
            .map { finding ->
                val op = finding.recommendedOperation ?: OperationType.DISABLE_FOR_USER
                val cmd = when (op) {
                    OperationType.DISABLE_FOR_USER -> "pm disable-user --user 0 ${finding.packageInfo.packageName}"
                    OperationType.ENABLE_PACKAGE -> "pm enable --user 0 ${finding.packageInfo.packageName}"
                    OperationType.UNINSTALL_USER_APP -> "pm uninstall --user 0 ${finding.packageInfo.packageName}"
                    else -> "pm disable-user --user 0 ${finding.packageInfo.packageName}"
                }
                CleanupPlanItem(
                    packageName = finding.packageInfo.packageName,
                    appLabel = finding.packageInfo.appLabel,
                    operationType = op,
                    riskLevel = finding.riskLevel,
                    reason = finding.reason,
                    expectedImpact = finding.expectedImpact,
                    sideEffects = finding.potentialSideEffects,
                    restoreInstructions = if (op == OperationType.UNINSTALL_USER_APP) {
                        "Reinstall via Play Store or APK backup (pm install-existing only restores preinstalled apps)."
                    } else {
                        "Restore via TVORA Recovery Center or run: adb shell pm enable --user 0 ${finding.packageInfo.packageName}"
                    },
                    commandPreview = cmd,
                    isIncluded = true
                )
            }

        return CleanupPlan(
            id = UUID.randomUUID().toString(),
            deviceId = deviceInfo.id,
            deviceModel = "${deviceInfo.manufacturer} ${deviceInfo.model}".trim(),
            createdAtMillis = System.currentTimeMillis(),
            items = items,
            compatibilityNotes = compatibility.cautions,
            launcherWarning = if (!compatibility.launcherEligible) compatibility.launcherExplanation else null,
            requiresExplicitConfirmation = true
        )
    }

    companion object {
        const val STORAGE_HEAVY_THRESHOLD_BYTES = 80L * 1024L * 1024L // 80 MB
    }
}
