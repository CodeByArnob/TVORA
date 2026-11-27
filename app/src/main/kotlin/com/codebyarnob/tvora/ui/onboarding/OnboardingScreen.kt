package com.codebyarnob.tvora.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codebyarnob.tvora.ui.components.TvoraBrandMark
import com.codebyarnob.tvora.ui.components.TvoraGroupedSurface
import com.codebyarnob.tvora.ui.components.TvoraHeroTvPreview
import com.codebyarnob.tvora.ui.components.confirmIfEnabled
import com.codebyarnob.tvora.ui.theme.TvoraColors

private data class OnboardingPoint(
    val icon: ImageVector,
    val title: String,
    val body: String,
    val tintAccent: Boolean = false
)

private data class OnboardingPage(
    val stepLabel: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val points: List<OnboardingPoint>,
    val boundaryNote: String
)

@Composable
fun OnboardingScreen(
    hapticsEnabled: Boolean,
    onComplete: () -> Unit
) {
    val colors = TvoraColors.current
    val haptics = LocalHapticFeedback.current
    var pageIndex by remember { mutableIntStateOf(0) }
    var permissionGrantedOrChecked by remember { mutableStateOf(Build.VERSION.SDK_INT < 33) }

    val nearbyWifiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGrantedOrChecked = true
        if (granted) haptics.confirmIfEnabled(hapticsEnabled)
    }

    val pages = remember {
        listOf(
            OnboardingPage(
                stepLabel = "OVERVIEW",
                title = "Take Control of Your TV.",
                subtitle = "Switch off ad clutter, inspect installed apps, and keep every change reversible right from your phone.",
                icon = Icons.Rounded.VerifiedUser,
                points = listOf(
                    OnboardingPoint(
                        icon = Icons.Rounded.CheckCircle,
                        title = "Reversible TV cleanup",
                        body = "Find TVs over Wi-Fi, review promotional bloatware, disable safely for user 0, and restore stock state anytime."
                    ),
                    OnboardingPoint(
                        icon = Icons.Rounded.Block,
                        title = "Honest system limits",
                        body = "Cannot remove read-only ROM partitions without root, block in-video YouTube/Netflix ads, or bypass Fire OS locks."
                    ),
                    OnboardingPoint(
                        icon = Icons.Rounded.Lock,
                        title = "100% local & private",
                        body = "Zero accounts, analytics, or cloud servers. Everything stays protected privately on your phone.",
                        tintAccent = true
                    )
                ),
                boundaryNote = "All device commands are validated locally before execution."
            ),
            OnboardingPage(
                stepLabel = "LOCAL NETWORK",
                title = "Same Wi-Fi, Zero Cables",
                subtitle = "Your phone talks directly to your television over your home router without needing a laptop.",
                icon = Icons.Rounded.Router,
                points = listOf(
                    OnboardingPoint(
                        icon = Icons.Rounded.Wifi,
                        title = "Shared home router",
                        body = "Connect phone and TV to the same Wi-Fi network (or router Ethernet) with AP isolation turned off."
                    ),
                    OnboardingPoint(
                        icon = Icons.Rounded.Shield,
                        title = "Check phone VPNs",
                        body = "Active VPN tunnels can hide local 192.168.x.x devices. Pause VPN temporarily if automatic scanning stalls."
                    ),
                    OnboardingPoint(
                        icon = Icons.Rounded.Router,
                        title = "Nearby Wi-Fi permission",
                        body = "Used strictly for local TV discovery with neverForLocation. TVORA never requests GPS location.",
                        tintAccent = true
                    )
                ),
                boundaryNote = "You can skip permission and enter any TV IP address manually anytime."
            ),
            OnboardingPage(
                stepLabel = "TV AUTHORIZATION",
                title = "How TV Debugging & Pairing Work",
                subtitle = "Nothing touches your TV until you confirm the prompt on-screen using your remote.",
                icon = Icons.Rounded.SettingsRemote,
                points = listOf(
                    OnboardingPoint(
                        icon = Icons.Rounded.DeveloperMode,
                        title = "Unlock Developer Options",
                        body = "On your TV go to Settings > System > About and press OK 7 times on the OS build row."
                    ),
                    OnboardingPoint(
                        icon = Icons.Rounded.SettingsRemote,
                        title = "Allow this phone on TV",
                        body = "Enable USB/Network Debugging and tick 'Always allow from this computer' when asked on the TV."
                    ),
                    OnboardingPoint(
                        icon = Icons.Rounded.Key,
                        title = "Android 11+ Wireless Pairing",
                        body = "TVs showing a 6-digit code and pairing port can pair directly inside TVORA without cables.",
                        tintAccent = true
                    )
                ),
                boundaryNote = "Guided brand instructions for Sony, Xiaomi, TCL, Hisense, Philips, and Google TV are built in."
            ),
            OnboardingPage(
                stepLabel = "SAFETY & RECOVERY",
                title = "Reversible By Design",
                subtitle = "Every change saves a snapshot first and verifies live TV state afterward.",
                icon = Icons.Rounded.Restore,
                points = listOf(
                    OnboardingPoint(
                        icon = Icons.Rounded.Shield,
                        title = "Protected core apps",
                        body = "Settings, System UI, Bluetooth remotes, Wi-Fi stack, and HDMI inputs are guarded against accidental disabling."
                    ),
                    OnboardingPoint(
                        icon = Icons.Rounded.VerifiedUser,
                        title = "Cautious unknown TVs",
                        body = "Unlisted TV models stay in safe cleanup mode and keep stock launchers untouched to prevent SetupWizard issues."
                    ),
                    OnboardingPoint(
                        icon = Icons.Rounded.Restore,
                        title = "One-tap undo & scripts",
                        body = "Restore one app, an entire session, or export plain rollback commands anytime from Recovery Center.",
                        tintAccent = true
                    )
                ),
                boundaryNote = "Restore points reverse TVORA changes, but cannot undo factory resets or future TV firmware updates."
            )
        )
    }

    val currentPage = pages[pageIndex]

    Scaffold(
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Surface(
                color = colors.surface,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pageIndex > 0) {
                            TextButton(onClick = { pageIndex-- }) {
                                Text("Back", color = colors.textSecondary)
                            }
                        } else {
                            TextButton(onClick = onComplete) {
                                Text("Skip", color = colors.textMuted)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pages.indices.forEach { i ->
                                Box(
                                    modifier = Modifier
                                        .size(width = if (i == pageIndex) 22.dp else 7.dp, height = 7.dp)
                                        .clip(CircleShape)
                                        .background(if (i == pageIndex) colors.emerald else colors.border)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                haptics.confirmIfEnabled(hapticsEnabled)
                                if (pageIndex < pages.lastIndex) {
                                    pageIndex++
                                } else {
                                    onComplete()
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.emerald,
                                contentColor = Color(0xFF032117)
                            )
                        ) {
                            Text(if (pageIndex == pages.lastIndex) "Get Started" else "Continue")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvoraBrandMark(size = 34.dp)
                    Column {
                        Text(
                            text = "TVORA",
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentPage.stepLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.emerald
                        )
                    }
                }
                Text(
                    text = "${pageIndex + 1} / ${pages.size}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = colors.textMuted
                )
            }

            AnimatedContent(targetState = currentPage, label = "onboarding_page") { page ->
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (pageIndex == 0) {
                        TvoraHeroTvPreview()
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (pageIndex != 0) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.emeraldContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = page.icon,
                                        contentDescription = null,
                                        tint = colors.emerald
                                    )
                                }
                            }
                            Text(
                                text = page.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = page.subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary
                        )
                    }

                    TvoraGroupedSurface {
                        page.points.forEachIndexed { idx, point ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (point.tintAccent) colors.emeraldContainer else colors.surfaceElevated
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = point.icon,
                                        contentDescription = null,
                                        tint = if (point.tintAccent) colors.emerald else colors.cyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = point.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = point.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            if (idx < page.points.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = colors.border.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }

                    if (pageIndex == 1 && Build.VERSION.SDK_INT >= 33 && !permissionGrantedOrChecked) {
                        OutlinedButton(
                            onClick = {
                                nearbyWifiLauncher.launch(Manifest.permission.NEARBY_WIFI_DEVICES)
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Allow Wi-Fi TV Discovery (Android 13+)")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = page.boundaryNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                }
            }
        }
    }
}
