package com.codebyarnob.tvora.launcher

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var installedApps by mutableStateOf<List<TvInstalledApp>>(emptyList())
    private var hardwareInputs by mutableStateOf<List<TvHardwareInput>>(emptyList())
    private var networkSnapshot by mutableStateOf(TvNetworkSnapshot("Checking...", false, false))
    private var systemStrip by mutableStateOf<TvSystemStrip?>(null)

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshCatalogAndSystem()
    }

    private fun openOfficialHomeChooser() {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                runCatching {
                    roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                }
            }
        }
        runCatching {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            TvAppCatalogLoader.openTvSettings(this)
        }
    }

    private val photoPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = TvSystemBridge.saveResizedCustomWallpaper(this@MainActivity, uri)
                if (savedPath != null) {
                    val current = LauncherConfigRepository.load(this@MainActivity)
                    LauncherConfigRepository.update(
                        this@MainActivity,
                        current.copy(customWallpaperUri = savedPath)
                    )
                }
            }
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshCatalogAndSystem()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LauncherConfigRepository.applyIntentConfig(this, intent)
        refreshCatalogAndSystem()

        setContent {
            val config by LauncherConfigRepository.config.collectAsState()
            TvLauncherHomeScreen(
                config = config,
                apps = installedApps,
                hardwareInputs = hardwareInputs,
                networkSnapshot = networkSnapshot,
                systemStrip = systemStrip,
                onLaunchApp = { pkg ->
                    val updatedRecent = (listOf(pkg) + config.recentPackages).distinct().take(12)
                    if (updatedRecent != config.recentPackages) {
                        LauncherConfigRepository.update(this, config.copy(recentPackages = updatedRecent))
                    }
                    TvAppCatalogLoader.launchApp(this, pkg)
                },
                onOpenAppInfo = { pkg -> TvAppCatalogLoader.openAppInfo(this, pkg) },
                onLaunchHardwareInput = { id -> TvSystemBridge.launchHardwareInput(this, id) },
                onOpenNetworkSettings = { TvAppCatalogLoader.openNetworkSettings(this) },
                onOpenTvSettings = { TvAppCatalogLoader.openTvSettings(this) },
                onOpenSystemHomeChooser = { openOfficialHomeChooser() },
                onPickLocalWallpaper = {
                    runCatching { photoPicker.launch(arrayOf("image/*")) }
                },
                onClearLocalWallpaper = {
                    LauncherConfigRepository.update(this, config.copy(customWallpaperUri = null))
                },
                onUpdateConfig = { updated -> LauncherConfigRepository.update(this, updated) },
                onResetConfig = { LauncherConfigRepository.resetToDefault(this) }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        LauncherConfigRepository.applyIntentConfig(this, intent)
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(packageReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(packageReceiver, filter)
        }
        refreshCatalogAndSystem()
    }

    override fun onStop() {
        runCatching { unregisterReceiver(packageReceiver) }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshCatalogAndSystem()
    }

    private fun refreshCatalogAndSystem() {
        scope.launch {
            val loadedApps = TvAppCatalogLoader.loadInstalledTvApps(this@MainActivity)
            val inputs = TvSystemBridge.loadHardwareInputs(this@MainActivity)
            val net = TvSystemBridge.readNetworkSnapshot(this@MainActivity)
            val stats = TvSystemBridge.readSystemStrip(this@MainActivity)
            installedApps = loadedApps
            hardwareInputs = inputs
            networkSnapshot = net
            systemStrip = stats
        }
    }
}
