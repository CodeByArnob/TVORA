package com.codebyarnob.tvora.core.security

import com.codebyarnob.tvora.core.model.AdbError
import com.codebyarnob.tvora.core.model.AdbOutcome
import com.codebyarnob.tvora.core.model.OperationType
import com.codebyarnob.tvora.core.model.TvLauncherConfig

/**
 * Validates every TV command against strict package/component naming rules,
 * blocks shell injection metacharacters, and guards critical Android TV packages.
 */
object CommandAllowlistValidator {

    const val TVORA_LAUNCHER_PACKAGE = "com.codebyarnob.tvora.launcher"
    const val TVORA_LAUNCHER_COMPONENT = "com.codebyarnob.tvora.launcher/.MainActivity"
    const val ACTION_APPLY_LAUNCHER_CONFIG = "com.codebyarnob.tvora.launcher.APPLY_CONFIG"
    const val TVORA_LAUNCHER_RECEIVER = "com.codebyarnob.tvora.launcher/.LauncherConfigReceiver"

    private val PACKAGE_REGEX = Regex("""^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z0-9_]+)+$""")
    private val COMPONENT_REGEX = Regex("""^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z0-9_]+)+/(\.)?[a-zA-Z0-9_$.]+$""")
    private val SETTINGS_ACTION_ALLOWLIST = setOf(
        "android.settings.SETTINGS",
        "android.settings.APPLICATION_DEVELOPMENT_SETTINGS",
        "android.settings.WIFI_SETTINGS",
        "android.settings.DEVICE_INFO_SETTINGS",
        "android.settings.DISPLAY_SETTINGS",
        "android.settings.SOUND_SETTINGS",
        "android.settings.INTERNAL_STORAGE_SETTINGS",
        "android.settings.MANAGE_APPLICATIONS_SETTINGS",
        "android.settings.HOME_SETTINGS"
    )

    val SYSTEM_CRITICAL_PACKAGES: Set<String> = setOf(
        "android",
        "android.ext.services",
        "android.ext.shared",
        "com.android.systemui",
        "com.android.settings",
        "com.android.tv.settings",
        "com.android.providers.settings",
        "com.android.providers.tv",
        "com.android.providers.media",
        "com.android.providers.media.module",
        "com.android.providers.downloads",
        "com.android.keychain",
        "com.android.networkstack",
        "com.google.android.networkstack",
        "com.android.wifi.resources",
        "com.android.connectivity.resources",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.shell",
        "com.android.phone",
        "com.android.sdksandbox",
        "com.google.android.sdksandbox",
        "com.android.location.fused",
        "com.android.modulemetadata",
        "com.google.android.modulemetadata",
        "com.android.inputdevices",
        "com.android.bluetooth",
        "com.android.webview",
        "com.google.android.webview",
        "com.android.externalstorage",
        "com.android.documentsui",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.vending",
        "com.google.android.ext.services",
        "com.google.android.ext.shared",
        "com.cltv.mal",
        "com.mediatek.tis",
        "com.mediatek.tv.service",
        "com.mediatek.tv.agent"
    )

    private val NON_CRITICAL_OPTIONAL_PROVIDERS: Set<String> = setOf(
        "com.android.providers.calendar",
        "com.android.providers.contacts",
        "com.android.providers.userdictionary",
        "com.android.providers.blockednumber"
    )

    fun isValidPackageName(packageName: String): Boolean {
        if (packageName.isBlank() || packageName.length > 255) return false
        if (containsShellMetacharacters(packageName)) return false
        return PACKAGE_REGEX.matches(packageName)
    }

    fun isValidComponentName(component: String): Boolean {
        if (component.isBlank() || component.length > 350) return false
        if (containsShellMetacharacters(component)) return false
        return COMPONENT_REGEX.matches(component)
    }

    fun isSystemCriticalPackage(packageName: String): Boolean {
        if (packageName in SYSTEM_CRITICAL_PACKAGES) return true
        if (packageName.startsWith("com.google.android.overlay.modules")) return true
        if (packageName.startsWith("com.android.providers.") && packageName !in NON_CRITICAL_OPTIONAL_PROVIDERS) {
            return true
        }
        return false
    }

    fun buildPackageOperationCommand(
        operationType: OperationType,
        target: String,
        isSystemApp: Boolean = false,
        extraProtectedPackages: Set<String> = emptySet()
    ): AdbOutcome<String> {
        if (containsShellMetacharacters(target)) {
            return AdbOutcome.Failure(
                AdbError.CommandRejected(
                    command = operationType.name,
                    reason = "Target contains disallowed characters."
                )
            )
        }

        return when (operationType) {
            OperationType.DISABLE_FOR_USER -> {
                if (!isValidPackageName(target)) {
                    return invalidPackageFailure(operationType, target)
                }
                if (isSystemCriticalPackage(target) || target in extraProtectedPackages) {
                    return AdbOutcome.Failure(
                        AdbError.CommandRejected(
                            command = "pm disable-user --user 0 $target",
                            reason = "$target is marked critical for TV stability and cannot be disabled automatically."
                        )
                    )
                }
                AdbOutcome.Success("pm disable-user --user 0 $target")
            }

            OperationType.ENABLE_PACKAGE -> {
                if (!isValidPackageName(target)) {
                    return invalidPackageFailure(operationType, target)
                }
                AdbOutcome.Success("pm enable --user 0 $target")
            }

            OperationType.UNINSTALL_USER_APP -> {
                if (!isValidPackageName(target)) {
                    return invalidPackageFailure(operationType, target)
                }
                if (isSystemApp || isSystemCriticalPackage(target) || target in extraProtectedPackages) {
                    return AdbOutcome.Failure(
                        AdbError.CommandRejected(
                            command = "pm uninstall --user 0 $target",
                            reason = "System applications cannot be uninstalled by TVORA. Use reversible disable only for optional packages."
                        )
                    )
                }
                AdbOutcome.Success("pm uninstall --user 0 $target")
            }

            OperationType.SET_HOME_ACTIVITY -> {
                if (!isValidComponentName(target)) {
                    return AdbOutcome.Failure(
                        AdbError.CommandRejected(
                            command = "cmd package set-home-activity $target",
                            reason = "Invalid home component syntax: $target"
                        )
                    )
                }
                AdbOutcome.Success("cmd package set-home-activity --user 0 $target")
            }

            OperationType.CLEAR_HOME_PREFERENCE -> {
                if (!isValidPackageName(target)) {
                    return invalidPackageFailure(operationType, target)
                }
                AdbOutcome.Success("pm clear-preferred-activities $target")
            }

            OperationType.LAUNCH_APP -> {
                if (!isValidPackageName(target)) {
                    return invalidPackageFailure(operationType, target)
                }
                AdbOutcome.Success(
                    "monkey -p $target -c android.intent.category.LEANBACK_LAUNCHER 1 || monkey -p $target -c android.intent.category.LAUNCHER 1"
                )
            }

            OperationType.OPEN_TV_SETTINGS -> {
                val action = target.trim()
                if (action !in SETTINGS_ACTION_ALLOWLIST) {
                    return AdbOutcome.Failure(
                        AdbError.CommandRejected(
                            command = "am start -a $action",
                            reason = "Settings action is outside TVORA's allowlist."
                        )
                    )
                }
                AdbOutcome.Success("am start -a $action")
            }

            OperationType.CONFIGURE_TVORA_LAUNCHER -> AdbOutcome.Failure(
                AdbError.CommandRejected(
                    command = operationType.name,
                    reason = "Use typed buildLauncherConfigCommand() for TVORA launcher configuration."
                )
            )
        }
    }

    fun buildLauncherConfigCommand(config: TvLauncherConfig): AdbOutcome<String> {
        val rawPackages = config.pinnedPackages + config.favoritePackages + config.hiddenPackages
        for (pkg in rawPackages) {
            if (!isValidPackageName(pkg)) {
                return invalidPackageFailure(OperationType.CONFIGURE_TVORA_LAUNCHER, pkg)
            }
        }
        val safe = config.sanitized()
        val pinnedCsv = safe.pinnedPackages.joinToString(",")
        val favCsv = safe.favoritePackages.joinToString(",")
        val hiddenCsv = safe.hiddenPackages.joinToString(",")
        return AdbOutcome.Success(
            buildString {
                append("am broadcast -a ").append(ACTION_APPLY_LAUNCHER_CONFIG)
                append(" -n ").append(TVORA_LAUNCHER_RECEIVER)
                append(" --user 0")
                append(" --es theme ").append(safe.theme.id)
                append(" --es layout ").append(safe.layoutStyle.id)
                append(" --es wallpaper ").append(safe.wallpaperTheme.id)
                append(" --es glass_style ").append(safe.glassStyle.id)
                append(" --es accent ").append(safe.accentColor.id)
                append(" --es card_radius ").append(safe.cardRadius.id)
                append(" --es focus_style ").append(safe.focusStyle.id)
                append(" --es clock_style ").append(safe.clockStyle.id)
                append(" --es clock_align ").append(safe.clockAlign.id)
                append(" --ez clock_24h ").append(safe.clock24Hour)
                append(" --es dock_pos ").append(safe.dockPosition.id)
                append(" --ei columns ").append(safe.columnsCount)
                append(" --ei rows ").append(safe.gridRows)
                append(" --ei grid_spacing ").append(safe.gridSpacingDp)
                append(" --ei tile_scale ").append(safe.tileScalePercent)
                append(" --ei dock_max ").append(safe.dockMaxSize)
                append(" --ez dynamic_dock ").append(safe.dynamicDockMode)
                append(" --ez featured ").append(safe.featuredSectionEnabled)
                append(" --ez show_labels ").append(safe.showAppLabels)
                append(" --ez show_date ").append(safe.showDate)
                append(" --ez show_greeting ").append(safe.showGreeting)
                append(" --ez dock_band ").append(safe.showDockBand)
                append(" --ei dock_opacity ").append(safe.dockOpacityPercent)
                append(" --ez icon_controls ").append(safe.iconOnlyControls)
                append(" --ez glass_surface ").append(safe.glassSurface)
                append(" --ez artwork_glow ").append(safe.ambientArtworkGlow)
                append(" --ez wp_blur ").append(safe.wallpaperBlurEnabled)
                append(" --ez reduced_motion ").append(safe.reducedMotion)
                append(" --ez system_strip ").append(safe.showSystemStrip)
                append(" --ei dimmer ").append(safe.backdropDimPercent)
                append(" --ei rotate_min ").append(safe.rotationMinutes)
                append(" --ei screensaver_min ").append(safe.idleScreensaverMinutes)
                append(" --es upstream_slug ").append(safe.upstreamThemeSlug ?: "__none__")
                append(" --ez dock_row ").append(safe.dockRow)
                append(" --ez fade_rows ").append(safe.fadeRows)
                append(" --es wp_order ").append(safe.wallpaperOrder)
                append(" --ez wp_captions ").append(safe.wallpaperCaptions)
                append(" --ei sky_intensity ").append(safe.skyIntensity)
                append(" --es festival ").append(safe.festivalSkin.ifEmpty { "__none__" })
                append(" --es festival_until ").append(safe.festivalUntil.ifEmpty { "__none__" })
                append(" --ez back_clock ").append(safe.backOpensClock)
                append(" --ez clock_wp ").append(safe.clockWallpaper)
                append(" --ei clock_wp_dim ").append(safe.clockWallpaperDim)
                append(" --ez header_white ").append(safe.headerWhite)
                append(" --ez icon_inputs ").append(safe.iconOnlyInputs)
                append(" --ez lib_btn ").append(safe.libraryButton)
                append(" --ez show_inputs ").append(safe.showInputsPill)
                append(" --ez show_net ").append(safe.showNetworkPill)
                append(" --es pinned ").append(if (pinnedCsv.isEmpty()) "__none__" else pinnedCsv)
                append(" --es favorites ").append(if (favCsv.isEmpty()) "__none__" else favCsv)
                append(" --es hidden ").append(if (hiddenCsv.isEmpty()) "__none__" else hiddenCsv)
            }
        )
    }

    fun buildPackageDetailsQuery(packageName: String): AdbOutcome<String> {
        if (!isValidPackageName(packageName)) {
            return invalidPackageFailure(OperationType.LAUNCH_APP, packageName)
        }
        return AdbOutcome.Success("dumpsys package $packageName")
    }

    private fun invalidPackageFailure(op: OperationType, target: String): AdbOutcome.Failure =
        AdbOutcome.Failure(
            AdbError.CommandRejected(
                command = op.name,
                reason = "Invalid Android package identifier: $target"
            )
        )

    private fun containsShellMetacharacters(input: String): Boolean {
        val forbidden = charArrayOf(';', '|', '&', '$', '`', '>', '<', '(', ')', '\n', '\r', '\u0000', '"', '\'', '\\', ' ')
        return input.any { it in forbidden }
    }
}
