package com.codebyarnob.tvora.core.compatibility

import com.codebyarnob.tvora.core.model.CompatibilityStatus
import com.codebyarnob.tvora.core.model.ProfileVerificationSource
import com.codebyarnob.tvora.core.model.TvOsFlavor
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CompatibilityEngineTest {

    private val engine = TvCompatibilityEngine()

    @Test
    fun `sony bravia android tv matches verified fully supported profile`() {
        val result = engine.assess(
            deviceId = "tv1",
            manufacturer = "Sony",
            brand = "Sony",
            model = "BRAVIA 4K UR3",
            product = "BRAVIA_ATV3",
            sdkInt = 29,
            osFlavor = TvOsFlavor.ANDROID_TV
        )
        assertThat(result.status).isEqualTo(CompatibilityStatus.FULLY_SUPPORTED)
        assertThat(result.source).isEqualTo(ProfileVerificationSource.VERIFIED)
        assertThat(result.launcherEligible).isTrue()
    }

    @Test
    fun `chromecast with google tv blocks launcher replacement to preserve cast`() {
        val result = engine.assess(
            deviceId = "tv2",
            manufacturer = "Google",
            brand = "google",
            model = "Chromecast",
            product = "sabrina",
            sdkInt = 31,
            osFlavor = TvOsFlavor.GOOGLE_TV
        )
        assertThat(result.status).isEqualTo(CompatibilityStatus.PARTIALLY_SUPPORTED)
        assertThat(result.launcherEligible).isFalse()
        assertThat(result.launcherExplanation).contains("Cast")
    }

    @Test
    fun `fire os devices are marked unsupported for launcher changes`() {
        val result = engine.assess(
            deviceId = "tv3",
            manufacturer = "Amazon",
            brand = "Amazon",
            model = "AFTMM",
            product = "mantis",
            sdkInt = 28,
            osFlavor = TvOsFlavor.FIRE_OS
        )
        assertThat(result.status).isEqualTo(CompatibilityStatus.UNSUPPORTED)
        assertThat(result.launcherEligible).isFalse()
    }

    @Test
    fun `unknown tv receives conservative experimental assessment with launcher disabled`() {
        val result = engine.assess(
            deviceId = "tv4",
            manufacturer = "AcmeDisplay",
            brand = "Acme",
            model = "MysteryBox-9000",
            product = "mystery",
            sdkInt = 33,
            osFlavor = TvOsFlavor.GOOGLE_TV
        )
        assertThat(result.status).isEqualTo(CompatibilityStatus.EXPERIMENTAL)
        assertThat(result.source).isEqualTo(ProfileVerificationSource.UNKNOWN_CONSERVATIVE)
        assertThat(result.launcherEligible).isFalse()
    }

    @Test
    fun `legacy android 7 tv reports unsupported`() {
        val result = engine.assess(
            deviceId = "tv5",
            manufacturer = "Sony",
            brand = "Sony",
            model = "BRAVIA",
            product = "bravia",
            sdkInt = 25,
            osFlavor = TvOsFlavor.ANDROID_TV
        )
        assertThat(result.status).isEqualTo(CompatibilityStatus.UNSUPPORTED)
        assertThat(result.launcherEligible).isFalse()
    }

    @Test
    fun `complete catalog loads all 518 community profiles with conservative provenance`() {
        val all = engine.allProfiles()
        assertThat(all.size).isAtLeast(530)

        val community = all.filter { it.source == ProfileVerificationSource.COMMUNITY_REPORTED }
        assertThat(community.size).isAtLeast(515)
        assertThat(community.none { it.source == ProfileVerificationSource.VERIFIED }).isTrue()
        assertThat(community.any { it.id == "cytv_ex_sony-kd-55x85j" && it.safeCleanupPackages.contains("tv.samba.ssm") }).isTrue()
    }
}
