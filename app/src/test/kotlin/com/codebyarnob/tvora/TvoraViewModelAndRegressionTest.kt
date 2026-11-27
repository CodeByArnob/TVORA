package com.codebyarnob.tvora

import android.content.Context
import com.codebyarnob.tvora.core.database.AppPreferencesStore
import com.codebyarnob.tvora.core.database.DiagnosticLogDao
import com.codebyarnob.tvora.core.database.OperationHistoryDao
import com.codebyarnob.tvora.core.database.RestorePointDao
import com.codebyarnob.tvora.core.database.SavedDeviceDao
import com.codebyarnob.tvora.core.model.AdbConnectionManager
import com.codebyarnob.tvora.core.model.AdbError
import com.codebyarnob.tvora.core.model.AdbKeyMaterial
import com.codebyarnob.tvora.core.model.AdbKeyStoreProvider
import com.codebyarnob.tvora.core.model.AdbOutcome
import com.codebyarnob.tvora.core.model.AdbSession
import com.codebyarnob.tvora.core.model.ConnectionMethod
import com.codebyarnob.tvora.core.model.DiscoveredTvDevice
import com.codebyarnob.tvora.core.model.NetworkStatus
import com.codebyarnob.tvora.core.model.OperationType
import com.codebyarnob.tvora.core.model.ShellCommandResult
import com.codebyarnob.tvora.core.model.ThemeMode
import com.codebyarnob.tvora.core.model.TvDiscoveryRepository
import com.codebyarnob.tvora.data.ConnectionUiState
import com.codebyarnob.tvora.data.TvSessionCoordinator
import com.codebyarnob.tvora.ui.TvoraViewModel
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.InputStream

@OptIn(ExperimentalCoroutinesApi::class)
class TvoraViewModelAndRegressionTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `connecting to refused port surfaces clear debugging-off error state without faking device info`() = runTest {
        val context = mockk<Context>(relaxed = true)
        val adbMgr = mockk<AdbConnectionManager>()
        val keyStore = mockk<AdbKeyStoreProvider>()
        val discovery = mockk<TvDiscoveryRepository>(relaxed = true)
        val savedDao = mockk<SavedDeviceDao>(relaxed = true)
        val restoreDao = mockk<RestorePointDao>(relaxed = true)
        val historyDao = mockk<OperationHistoryDao>(relaxed = true)
        val diagDao = mockk<DiagnosticLogDao>(relaxed = true)
        val prefsStore = mockk<AppPreferencesStore>(relaxed = true)

        every { savedDao.observeAll() } returns flowOf(emptyList())
        every { restoreDao.observeAllPoints() } returns flowOf(emptyList())
        every { historyDao.observeRecent(any()) } returns flowOf(emptyList())
        every { diagDao.observeRecent(any()) } returns flowOf(emptyList())
        every { prefsStore.preferences } returns flowOf(com.codebyarnob.tvora.core.model.AppPreferences())
        every { discovery.discoveredDevices } returns MutableStateFlow(emptyList())
        every { discovery.isScanning } returns MutableStateFlow(false)
        every { discovery.networkStatus } returns MutableStateFlow(
            NetworkStatus(true, false, "192.168.1.10", "Local Wi-Fi", 1L)
        )
        coEvery { keyStore.getPublicKeyFingerprintSha256() } returns "AA:BB:CC"
        coEvery { adbMgr.connect("192.168.1.99", 5555, false, any()) } returns
            AdbOutcome.Failure(AdbError.ConnectionRefused("192.168.1.99", 5555))

        val coordinator = TvSessionCoordinator(
            context, adbMgr, keyStore, discovery,
            savedDao, restoreDao, historyDao, diagDao, prefsStore,
            testDispatcher
        )
        val vm = TvoraViewModel(context, coordinator, discovery, keyStore)

        vm.connect("192.168.1.99", 5555, preferTls = false)
        advanceUntilIdle()

        val state = vm.connectionState.value
        assertThat(state).isInstanceOf(ConnectionUiState.Failed::class.java)
        val err = (state as ConnectionUiState.Failed).error
        assertThat(err).isInstanceOf(AdbError.ConnectionRefused::class.java)
        assertThat(err.remediation).contains("Developer Options")
    }

    @Test
    fun `successful adb session reads real telemetry, runs analyzer, and prevents critical disable`() = runTest {
        val context = mockk<Context>(relaxed = true)
        val adbMgr = mockk<AdbConnectionManager>()
        val keyStore = mockk<AdbKeyStoreProvider>()
        val discovery = mockk<TvDiscoveryRepository>(relaxed = true)
        val savedDao = mockk<SavedDeviceDao>(relaxed = true)
        val restoreDao = mockk<RestorePointDao>(relaxed = true)
        val historyDao = mockk<OperationHistoryDao>(relaxed = true)
        val diagDao = mockk<DiagnosticLogDao>(relaxed = true)
        val prefsStore = mockk<AppPreferencesStore>(relaxed = true)

        every { savedDao.observeAll() } returns flowOf(emptyList())
        every { restoreDao.observeAllPoints() } returns flowOf(emptyList())
        every { historyDao.observeRecent(any()) } returns flowOf(emptyList())
        every { diagDao.observeRecent(any()) } returns flowOf(emptyList())
        every { prefsStore.preferences } returns flowOf(com.codebyarnob.tvora.core.model.AppPreferences())
        every { discovery.discoveredDevices } returns MutableStateFlow(emptyList())
        every { discovery.isScanning } returns MutableStateFlow(false)
        every { discovery.networkStatus } returns MutableStateFlow(
            NetworkStatus(true, false, "192.168.1.10", "Local Wi-Fi", 1L)
        )
        coEvery { keyStore.getPublicKeyFingerprintSha256() } returns "AA:BB:CC"
        coEvery { savedDao.getById(any()) } returns null

        val fakeSession = object : AdbSession {
            override val host = "192.168.1.77"
            override val port = 5555
            override val connectionMethod = ConnectionMethod.LEGACY_TCP
            override val isConnected = true

            override suspend fun shell(command: String, timeoutMs: Long): AdbOutcome<ShellCommandResult> {
                val out = when {
                    command == "getprop" -> """
                        [ro.product.manufacturer]: [Xiaomi]
                        [ro.product.brand]: [Xiaomi]
                        [ro.product.model]: [MiTV-MOEU1]
                        [ro.build.version.release]: [14]
                        [ro.build.version.sdk]: [34]
                    """.trimIndent()
                    command == "df -k /data" ->
                        "Filesystem 1K-blocks Used Available Use% Mounted on\n/dev/block/dm-0 8000000 3000000 5000000 37% /data"
                    command.contains("boot_id") -> "uuid-boot-123"
                    command.startsWith("pm list packages -f") ->
                        "package:/system/priv-app/SystemUI/SystemUI.apk=com.android.systemui\n" +
                            "package:/vendor/app/MiAd/MiAd.apk=com.xiaomi.mitv.advertise\n" +
                            "package:/system/app/TVLauncher/TVLauncher.apk=com.google.android.tvlauncher"
                    command.startsWith("pm list packages -s") ->
                        "package:com.android.systemui\npackage:com.xiaomi.mitv.advertise\npackage:com.google.android.tvlauncher"
                    command.startsWith("pm list packages -d") -> ""
                    command.contains("resolve-activity") -> "com.google.android.tvlauncher/.MainActivity"
                    command.contains("query-activities") -> "com.google.android.tvlauncher/.MainActivity"
                    else -> ""
                }
                return AdbOutcome.Success(ShellCommandResult(command, 0, out, ""))
            }

            override suspend fun pushStreamAndInstall(
                streamLength: Long,
                openStream: suspend () -> InputStream,
                packageInstallArgs: List<String>
            ) = AdbOutcome.Success(ShellCommandResult("install", 0, "Success", ""))

            override suspend fun close() {}
        }

        coEvery { adbMgr.connect("192.168.1.77", 5555, false, any()) } returns AdbOutcome.Success(fakeSession)

        val coordinator = TvSessionCoordinator(
            context, adbMgr, keyStore, discovery,
            savedDao, restoreDao, historyDao, diagDao, prefsStore,
            testDispatcher
        )
        val vm = TvoraViewModel(context, coordinator, discovery, keyStore)

        vm.connect("192.168.1.77", 5555, preferTls = false)
        advanceUntilIdle()

        val conn = vm.connectionState.value
        assertThat(conn).isInstanceOf(ConnectionUiState.Connected::class.java)
        val device = (conn as ConnectionUiState.Connected).device
        assertThat(device.manufacturer).isEqualTo("Xiaomi")
        assertThat(device.model).isEqualTo("MiTV-MOEU1")
        assertThat(device.storage).isNotNull()

        vm.runAnalyzer()
        advanceUntilIdle()
        val report = vm.analysisReport.value
        assertThat(report).isNotNull()
        assertThat(report!!.findings.any { it.packageInfo.packageName == "com.xiaomi.mitv.advertise" && it.selectedForPlan }).isTrue()
        assertThat(report.findings.any { it.packageInfo.packageName == "com.android.systemui" && !it.selectedForPlan }).isTrue()

        vm.setThemeMode(ThemeMode.LIGHT)
        advanceUntilIdle()
        coVerify { prefsStore.setThemeMode(ThemeMode.LIGHT) }
    }

    @Test
    fun `draft launcher preview isolates unsaved edits until applied or reverted`() = runTest {
        val context = mockk<Context>(relaxed = true)
        val adbMgr = mockk<AdbConnectionManager>()
        val keyStore = mockk<AdbKeyStoreProvider>()
        val discovery = mockk<TvDiscoveryRepository>(relaxed = true)
        val savedDao = mockk<SavedDeviceDao>(relaxed = true)
        val restoreDao = mockk<RestorePointDao>(relaxed = true)
        val historyDao = mockk<OperationHistoryDao>(relaxed = true)
        val diagDao = mockk<DiagnosticLogDao>(relaxed = true)
        val prefsStore = mockk<AppPreferencesStore>(relaxed = true)
        val prefsFlow = MutableStateFlow(com.codebyarnob.tvora.core.model.AppPreferences())

        every { savedDao.observeAll() } returns flowOf(emptyList())
        every { restoreDao.observeAllPoints() } returns flowOf(emptyList())
        every { historyDao.observeRecent(any()) } returns flowOf(emptyList())
        every { diagDao.observeRecent(any()) } returns flowOf(emptyList())
        every { prefsStore.preferences } returns prefsFlow
        every { discovery.discoveredDevices } returns MutableStateFlow(emptyList())
        every { discovery.isScanning } returns MutableStateFlow(false)
        every { discovery.networkStatus } returns MutableStateFlow(
            NetworkStatus(true, false, "192.168.1.10", "Local Wi-Fi", 1L)
        )
        coEvery { keyStore.getPublicKeyFingerprintSha256() } returns "AA:BB:CC"

        val coordinator = TvSessionCoordinator(
            context, adbMgr, keyStore, discovery,
            savedDao, restoreDao, historyDao, diagDao, prefsStore,
            testDispatcher
        )
        val vm = TvoraViewModel(context, coordinator, discovery, keyStore)
        advanceUntilIdle()

        assertThat(vm.draftLauncherConfig.value.theme).isEqualTo(com.codebyarnob.tvora.core.model.TvNightTheme.OBSIDIAN_CINEMA)
        assertThat(vm.hasDraftLauncherChanges.value).isFalse()

        val auroraCfg = com.codebyarnob.tvora.core.model.TvNightTheme.AURORA_DRIFT.applyPresetTo(vm.draftLauncherConfig.value)
        vm.previewLauncherConfig(auroraCfg)
        advanceUntilIdle()

        assertThat(vm.hasDraftLauncherChanges.value).isTrue()
        assertThat(vm.draftLauncherConfig.value.theme).isEqualTo(com.codebyarnob.tvora.core.model.TvNightTheme.AURORA_DRIFT)
        coVerify(exactly = 0) { prefsStore.setLauncherConfig(any()) }

        vm.revertLauncherDraft()
        advanceUntilIdle()
        assertThat(vm.hasDraftLauncherChanges.value).isFalse()
        assertThat(vm.draftLauncherConfig.value.theme).isEqualTo(com.codebyarnob.tvora.core.model.TvNightTheme.OBSIDIAN_CINEMA)

        val emberCfg = com.codebyarnob.tvora.core.model.TvNightTheme.MIDNIGHT_EMBER.applyPresetTo(vm.draftLauncherConfig.value)
        vm.previewLauncherConfig(emberCfg)
        vm.applyLauncherDraft(syncToTv = false)
        advanceUntilIdle()
        coVerify(exactly = 1) { prefsStore.setLauncherConfig(match { it.theme == com.codebyarnob.tvora.core.model.TvNightTheme.MIDNIGHT_EMBER }) }
    }
}
