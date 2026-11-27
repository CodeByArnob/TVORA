package com.codebyarnob.tvora.core.security

import com.codebyarnob.tvora.core.model.AdbError
import com.codebyarnob.tvora.core.model.AdbOutcome
import com.codebyarnob.tvora.core.model.LauncherLayoutStyle
import com.codebyarnob.tvora.core.model.OperationType
import com.codebyarnob.tvora.core.model.TvLauncherConfig
import com.codebyarnob.tvora.core.model.TvLauncherThemeCodec
import com.codebyarnob.tvora.core.model.TvNightTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SecurityAllowlistAndRedactionTest {

    @Test
    fun `allowlist blocks shell injection metacharacters`() {
        val badTargets = listOf(
            "com.example.app; rm -rf /",
            "com.example.app && id",
            "com.example.app|nc 1.2.3.4",
            "com.example.app$(whoami)",
            "com.example.app`reboot`",
            "not_a_package"
        )
        for (target in badTargets) {
            val res = CommandAllowlistValidator.buildPackageOperationCommand(
                OperationType.DISABLE_FOR_USER,
                target
            )
            assertThat(res).isInstanceOf(AdbOutcome.Failure::class.java)
            assertThat((res as AdbOutcome.Failure).error).isInstanceOf(AdbError.CommandRejected::class.java)
        }
    }

    @Test
    fun `allowlist protects system critical packages and blocks system uninstall`() {
        val sysDisable = CommandAllowlistValidator.buildPackageOperationCommand(
            OperationType.DISABLE_FOR_USER,
            "com.android.systemui",
            isSystemApp = true
        )
        assertThat(sysDisable).isInstanceOf(AdbOutcome.Failure::class.java)

        val sysUninstall = CommandAllowlistValidator.buildPackageOperationCommand(
            OperationType.UNINSTALL_USER_APP,
            "com.vendor.optional",
            isSystemApp = true
        )
        assertThat(sysUninstall).isInstanceOf(AdbOutcome.Failure::class.java)

        val profileProtected = CommandAllowlistValidator.buildPackageOperationCommand(
            OperationType.DISABLE_FOR_USER,
            "com.sony.dtv.tvplayer",
            extraProtectedPackages = setOf("com.sony.dtv.tvplayer")
        )
        assertThat(profileProtected).isInstanceOf(AdbOutcome.Failure::class.java)
    }

    @Test
    fun `allowlist permits valid package and settings actions`() {
        val disable = CommandAllowlistValidator.buildPackageOperationCommand(
            OperationType.DISABLE_FOR_USER,
            "com.xiaomi.mitv.advertise"
        )
        assertThat((disable as AdbOutcome.Success).value).isEqualTo("pm disable-user --user 0 com.xiaomi.mitv.advertise")

        val settings = CommandAllowlistValidator.buildPackageOperationCommand(
            OperationType.OPEN_TV_SETTINGS,
            "android.settings.WIFI_SETTINGS"
        )
        assertThat((settings as AdbOutcome.Success).value).isEqualTo("am start -a android.settings.WIFI_SETTINGS")

        val badSettings = CommandAllowlistValidator.buildPackageOperationCommand(
            OperationType.OPEN_TV_SETTINGS,
            "android.intent.action.FACTORY_RESET"
        )
        assertThat(badSettings).isInstanceOf(AdbOutcome.Failure::class.java)
    }

    @Test
    fun `redaction engine scrubs ips macs serials pairing codes and keys`() {
        val sample = """
            Connected to 192.168.1.42:37625 (fe80::1ff:fe23:4567:890a)
            MAC AA:BB:CC:DD:EE:FF
            [ro.serialno]: [ABC123456789]
            pairingCode=849201
            Key: AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA== tvora@android
            Fingerprint: 01:23:45:67:89:AB:CD:EF:01:23:45:67:89:AB:CD:EF:01:23:45:67
        """.trimIndent()

        val redacted = RedactionEngine.redact(sample)
        assertThat(redacted).doesNotContain("192.168.1.42")
        assertThat(redacted).doesNotContain("fe80::1ff:fe23:4567:890a")
        assertThat(redacted).doesNotContain("AA:BB:CC:DD:EE:FF")
        assertThat(redacted).doesNotContain("ABC123456789")
        assertThat(redacted).doesNotContain("849201")
        assertThat(redacted).doesNotContain("AAAAAAAAAAAA")
        assertThat(redacted).doesNotContain("01:23:45:67:89")
    }

    @Test
    fun `launcher config command allowlist validates pinned packages cleanly`() {
        val valid = CommandAllowlistValidator.buildLauncherConfigCommand(
            TvLauncherConfig(
                layoutStyle = LauncherLayoutStyle.CINEMA_HORIZON,
                pinnedPackages = listOf("com.google.android.youtube.tv", "com.netflix.ninja")
            )
        )
        assertThat(valid).isInstanceOf(AdbOutcome.Success::class.java)
        val cmd = (valid as AdbOutcome.Success).value
        assertThat(cmd).contains("am broadcast -a com.codebyarnob.tvora.launcher.APPLY_CONFIG")
        assertThat(cmd).contains("--es layout cinema_horizon")
        assertThat(cmd).contains("com.google.android.youtube.tv,com.netflix.ninja")

        val malicious = CommandAllowlistValidator.buildLauncherConfigCommand(
            TvLauncherConfig(pinnedPackages = listOf("com.netflix.ninja;reboot"))
        )
        assertThat(malicious).isInstanceOf(AdbOutcome.Failure::class.java)

        val badHidden = CommandAllowlistValidator.buildLauncherConfigCommand(
            TvLauncherConfig(hiddenPackages = listOf("com.bad|id"))
        )
        assertThat(badHidden).isInstanceOf(AdbOutcome.Failure::class.java)
    }

    @Test
    fun `ten night themes preset distinct defaults and roundtrip JSON cleanly`() {
        assertThat(TvNightTheme.entries.size).isEqualTo(10)
        assertThat(TvLauncherConfig.defaultObsidianCinema().theme).isEqualTo(TvNightTheme.OBSIDIAN_CINEMA)

        val base = TvLauncherConfig(pinnedPackages = listOf("com.android.vending"))
        val luxe = TvNightTheme.OBSIDIAN_LUXE.applyPresetTo(base)
        assertThat(luxe.theme).isEqualTo(TvNightTheme.OBSIDIAN_LUXE)
        assertThat(luxe.pinnedPackages).containsExactly("com.android.vending")

        val exported = TvLauncherThemeCodec.exportThemeJson("Theater Night", luxe)
        val imported = TvLauncherThemeCodec.importThemeJson(exported).getOrThrow()
        assertThat(imported.name).isEqualTo("Theater Night")
        assertThat(imported.config.theme).isEqualTo(TvNightTheme.OBSIDIAN_LUXE)
        assertThat(imported.config.accentColor).isEqualTo(luxe.accentColor)
    }

    @Test
    fun `allowlist blocks cleanyourtv boot-loop middleware while allowing optional providers`() {
        val blocked = listOf(
            "android.ext.services",
            "android.ext.shared",
            "com.android.sdksandbox",
            "com.google.android.sdksandbox",
            "com.android.location.fused",
            "com.android.modulemetadata",
            "com.google.android.overlay.modules.ext.services",
            "com.android.providers.media",
            "com.cltv.mal",
            "com.mediatek.tis",
            "com.mediatek.tv.service",
            "com.mediatek.tv.agent"
        )
        for (pkg in blocked) {
            val res = CommandAllowlistValidator.buildPackageOperationCommand(OperationType.DISABLE_FOR_USER, pkg)
            assertThat(res).isInstanceOf(AdbOutcome.Failure::class.java)
        }

        val optionalProvider = CommandAllowlistValidator.buildPackageOperationCommand(
            OperationType.DISABLE_FOR_USER,
            "com.android.providers.calendar"
        )
        assertThat(optionalProvider).isInstanceOf(AdbOutcome.Success::class.java)
    }
}
