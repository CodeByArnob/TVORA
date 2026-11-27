package com.codebyarnob.tvora.core.compatibility

import com.codebyarnob.tvora.core.model.CompatibilityAssessment
import com.codebyarnob.tvora.core.model.CompatibilityMatcher
import com.codebyarnob.tvora.core.model.CompatibilityStatus
import com.codebyarnob.tvora.core.model.ProfileVerificationSource
import com.codebyarnob.tvora.core.model.TvCapability
import com.codebyarnob.tvora.core.model.TvCompatibilityProfile
import com.codebyarnob.tvora.core.model.TvOsFlavor
import kotlinx.serialization.json.Json

/**
 * Extensible TV Compatibility Intelligence Engine.
 * Evaluates manufacturer, model, product, Android SDK level, and OS flavor against
 * verified profiles, community-reported profiles, brand fallbacks, and conservative rules.
 */
class TvCompatibilityEngine(
    private val customProfiles: List<TvCompatibilityProfile> = emptyList()
) : CompatibilityMatcher {

    private val profiles: List<TvCompatibilityProfile> by lazy {
        customProfiles + BuiltInCompatibilityProfiles.COMPLETE_CATALOG
    }

    override fun allProfiles(): List<TvCompatibilityProfile> = profiles

    override fun assess(
        deviceId: String,
        manufacturer: String,
        brand: String,
        model: String,
        product: String,
        sdkInt: Int,
        osFlavor: TvOsFlavor
    ): CompatibilityAssessment {
        val normBrand = brand.trim().lowercase()
        val normMfg = manufacturer.trim().lowercase()
        val normModel = model.trim().lowercase()
        val normProduct = product.trim().lowercase()

        // Fire OS explicit check first
        if (osFlavor == TvOsFlavor.FIRE_OS || normMfg.contains("amazon") || normBrand.contains("amazon")) {
            val fireProfile = profiles.first { it.id == "amazon-fire-tv" }
            return buildAssessment(deviceId, fireProfile, sdkInt, isFallback = false)
        }

        // Legacy Android < 8.0 unsupported check
        if (sdkInt in 1..25) {
            return CompatibilityAssessment(
                deviceId = deviceId,
                matchedProfile = null,
                status = CompatibilityStatus.UNSUPPORTED,
                source = ProfileVerificationSource.UNKNOWN_CONSERVATIVE,
                statusExplanation = "Android API $sdkInt (Android 7 or older) lacks modern package management consistency and TLS wireless debugging.",
                launcherEligible = false,
                launcherExplanation = "Launcher switching is blocked on Android 7 and older for stability.",
                capabilities = baseCapabilities(sdkInt, launcherEligible = false, tlsSupported = false),
                knownIssues = listOf("Older Android TV builds may reject cmd package subcommands."),
                cautions = listOf("Use manual Application Manager inspection only after reviewing each package.")
            )
        }

        // 1. Exact/Pattern model match within SDK range
        val exactMatch = profiles.firstOrNull { profile ->
            val brandOk = profile.brand.equals(brand, ignoreCase = true) ||
                profile.brand.equals(manufacturer, ignoreCase = true) ||
                normMfg.contains(profile.brand.lowercase()) ||
                normBrand.contains(profile.brand.lowercase())
            val modelOk = profile.modelPatterns.any { pat ->
                pat != "*" && (normModel.contains(pat.lowercase()) || normProduct.contains(pat.lowercase()))
            }
            val sdkOk = sdkInt in profile.minSdk..profile.maxSdk
            brandOk && modelOk && sdkOk
        }
        if (exactMatch != null) {
            return buildAssessment(deviceId, exactMatch, sdkInt, isFallback = false)
        }

        // 2. Brand + OS flavor profile match
        val brandFlavorMatch = profiles.firstOrNull { profile ->
            val brandOk = profile.brand.equals(brand, ignoreCase = true) ||
                profile.brand.equals(manufacturer, ignoreCase = true) ||
                normMfg.contains(profile.brand.lowercase()) ||
                normBrand.contains(profile.brand.lowercase())
            brandOk && profile.osFlavor == osFlavor && sdkInt in profile.minSdk..profile.maxSdk
        }
        if (brandFlavorMatch != null) {
            return buildAssessment(
                deviceId = deviceId,
                profile = brandFlavorMatch.copy(
                    status = if (brandFlavorMatch.status == CompatibilityStatus.FULLY_SUPPORTED) {
                        CompatibilityStatus.PARTIALLY_SUPPORTED
                    } else {
                        brandFlavorMatch.status
                    },
                    source = ProfileVerificationSource.BRAND_FALLBACK,
                    launcherReplacementEligible = false,
                    launcherCaveats = brandFlavorMatch.launcherCaveats +
                        "Unverified model variant: launcher switching stays conservative until this exact model is verified."
                ),
                sdkInt = sdkInt,
                isFallback = true
            )
        }

        // 3. Conservative Unknown TV Profile
        return CompatibilityAssessment(
            deviceId = deviceId,
            matchedProfile = null,
            status = CompatibilityStatus.EXPERIMENTAL,
            source = ProfileVerificationSource.UNKNOWN_CONSERVATIVE,
            statusExplanation = "No exact profile exists for $manufacturer $model (Android API $sdkInt). TVORA applies conservative rules: no system apps are auto-selected, and launcher replacement is disabled.",
            launcherEligible = false,
            launcherExplanation = "Launcher switching is locked for unverified TV models to prevent Wi-Fi setup wizard locks or home-button traps.",
            capabilities = baseCapabilities(sdkInt, launcherEligible = false, tlsSupported = sdkInt >= 30),
            knownIssues = listOf("Vendor-specific preinstalled packages may be classified as UNKNOWN until audited."),
            cautions = listOf(
                "Review every package carefully before disabling.",
                "Always keep a Restore Point exported before changing unfamiliar packages."
            )
        )
    }

    private fun buildAssessment(
        deviceId: String,
        profile: TvCompatibilityProfile,
        sdkInt: Int,
        isFallback: Boolean
    ): CompatibilityAssessment {
        val launcherAllowed = profile.launcherReplacementEligible &&
            profile.status != CompatibilityStatus.UNSUPPORTED
        val statusMsg = buildString {
            append(profile.status.summary)
            append(" Matched profile: ${profile.displayTitle} (${profile.source.label}).")
            if (isFallback) {
                append(" Brand-level conservative restrictions applied because exact model wasn't listed.")
            }
        }
        val launcherMsg = if (launcherAllowed) {
            "Compatible for verified launcher management. Review caveats before changing default home."
        } else {
            profile.launcherCaveats.firstOrNull()
                ?: "Launcher replacement is restricted on this TV profile to protect system stability."
        }

        return CompatibilityAssessment(
            deviceId = deviceId,
            matchedProfile = profile,
            status = profile.status,
            source = profile.source,
            statusExplanation = statusMsg,
            launcherEligible = launcherAllowed,
            launcherExplanation = launcherMsg,
            capabilities = baseCapabilities(sdkInt, launcherAllowed, tlsSupported = sdkInt >= 30),
            knownIssues = profile.knownIssues,
            cautions = profile.launcherCaveats + listOf(profile.riskNotes)
        )
    }

    private fun baseCapabilities(
        sdkInt: Int,
        launcherEligible: Boolean,
        tlsSupported: Boolean
    ): List<TvCapability> = listOf(
        TvCapability(
            id = "adb_tcp",
            label = "Network ADB (TCP)",
            supported = true,
            detail = "Supported when Developer Options -> Network/USB Debugging is enabled."
        ),
        TvCapability(
            id = "wireless_tls",
            label = "Wireless Debugging (TLS + Pairing)",
            supported = tlsSupported,
            detail = if (tlsSupported) "Android 11+ SPAKE2 pairing & TLS 1.3 supported."
            else "Requires Android 11+ (API 30); this TV uses TCP ADB."
        ),
        TvCapability(
            id = "reversible_disable",
            label = "Reversible Package Disable",
            supported = sdkInt >= 26,
            detail = "Supports pm disable-user --user 0 and pm enable recovery."
        ),
        TvCapability(
            id = "launcher_swap",
            label = "Launcher Management",
            supported = launcherEligible,
            detail = if (launcherEligible) "Supported with pre-check and rollback."
            else "Restricted by TV profile safety policy."
        )
    )

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun parseCustomProfilesJson(rawJson: String): Result<List<TvCompatibilityProfile>> =
            runCatching {
                json.decodeFromString<List<TvCompatibilityProfile>>(rawJson)
            }
    }
}
