package com.codebyarnob.tvora.core.analyzer

import com.codebyarnob.tvora.core.model.RecoveryBundleExport
import com.codebyarnob.tvora.core.model.RestorePoint
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates portable JSON recovery bundles and human-readable ADB rollback shell scripts
 * so users can recover their TV from either TVORA or any computer with `adb`.
 */
object RecoveryScriptBuilder {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    const val RECOVERY_DISCLAIMER =
        "Restore points record package enable/disable states and previous default launcher components captured by TVORA prior to execution. " +
            "They cannot undo factory resets, firmware OTA updates from your TV manufacturer, or apps uninstalled without a system image copy."

    fun buildShellRollbackScript(restorePoint: RestorePoint): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            .format(Date(restorePoint.createdAtMillis))
        return buildString {
            appendLine("#!/usr/bin/env sh")
            appendLine("# TVORA Recovery Rollback Script")
            appendLine("# Device: ${restorePoint.deviceName} (${restorePoint.deviceModel}) | Android ${restorePoint.androidVersion}")
            appendLine("# Snapshot ID: ${restorePoint.id} | Captured: $dateStr")
            appendLine("# Note: Connect via adb connect <TV_IP>:<PORT> before running.")
            appendLine()
            for (item in restorePoint.items) {
                if (item.wasEnabled) {
                    appendLine("adb shell pm enable --user 0 ${item.packageName}")
                } else {
                    appendLine("adb shell pm disable-user --user 0 ${item.packageName}")
                }
            }
            if (!restorePoint.previousDefaultLauncher.isNullOrBlank()) {
                appendLine()
                appendLine("# Restore previous default launcher:")
                appendLine("adb shell cmd package set-home-activity --user 0 ${restorePoint.previousDefaultLauncher}")
            }
        }
    }

    fun exportBundleJson(
        deviceId: String,
        deviceModel: String,
        androidVersion: String,
        restorePoints: List<RestorePoint>
    ): String {
        val script = restorePoints.firstOrNull()?.let { buildShellRollbackScript(it) }
            ?: "# No restore points available."
        val bundle = RecoveryBundleExport(
            formatVersion = 1,
            exportedAtMillis = System.currentTimeMillis(),
            deviceId = deviceId,
            deviceModel = deviceModel,
            androidVersion = androidVersion,
            disclaimer = RECOVERY_DISCLAIMER,
            restorePoints = restorePoints,
            shellRollbackScript = script
        )
        return json.encodeToString(bundle)
    }

    fun importBundleJson(rawJson: String): Result<RecoveryBundleExport> = runCatching {
        json.decodeFromString<RecoveryBundleExport>(rawJson)
    }
}
