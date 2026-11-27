package com.codebyarnob.tvora.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class CompatibilityStatus(
    val title: String,
    val summary: String
) {
    FULLY_SUPPORTED(
        title = "Fully Supported",
        summary = "Verified cleanup workflow and launcher controls behave predictably on this TV profile."
    ),
    PARTIALLY_SUPPORTED(
        title = "Partially Supported",
        summary = "App inspection and safe package disabling work; launcher replacement is restricted or carries caveats."
    ),
    EXPERIMENTAL(
        title = "Experimental",
        summary = "Conservative brand-level or community-contributed profile. Review each item carefully before applying."
    ),
    UNSUPPORTED(
        title = "Unsupported",
        summary = "Platform restrictions prevent safe modification or custom launcher switching on this device."
    )
}

@Serializable
enum class ProfileVerificationSource(val label: String) {
    VERIFIED("Verified Reference Profile"),
    COMMUNITY_REPORTED("Community-Reported Profile"),
    BRAND_FALLBACK("Conservative Brand Fallback"),
    UNKNOWN_CONSERVATIVE("Conservative Unknown Profile")
}

@Serializable
data class TvCompatibilityProfile(
    val id: String,
    val brand: String,
    val displayTitle: String,
    val modelPatterns: List<String>,
    val productPatterns: List<String> = emptyList(),
    val minSdk: Int = 26,
    val maxSdk: Int = 36,
    val osFlavor: TvOsFlavor,
    val status: CompatibilityStatus,
    val source: ProfileVerificationSource,
    val testedFeatures: List<String>,
    val launcherReplacementEligible: Boolean,
    val launcherCaveats: List<String>,
    val safeCleanupPackages: List<String>,
    val protectedBrandPackages: List<String>,
    val knownIssues: List<String>,
    val riskNotes: String,
    val lastVerifiedDate: String,
    val contributorRef: String
)

@Serializable
data class CompatibilityAssessment(
    val deviceId: String,
    val matchedProfile: TvCompatibilityProfile?,
    val status: CompatibilityStatus,
    val source: ProfileVerificationSource,
    val statusExplanation: String,
    val launcherEligible: Boolean,
    val launcherExplanation: String,
    val capabilities: List<TvCapability>,
    val knownIssues: List<String>,
    val cautions: List<String>
)
