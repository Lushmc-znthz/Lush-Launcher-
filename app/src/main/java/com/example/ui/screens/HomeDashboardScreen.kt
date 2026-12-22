package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AccountEntity
import com.example.data.local.CapeHistoryEntity
import com.example.data.local.InstalledContentEntity
import com.example.data.local.InstalledVersionEntity
import com.example.data.local.LushSettings
import com.example.data.local.SkinHistoryEntity
import com.example.domain.DeviceMonitor
import com.example.domain.DeviceTelemetry
import com.example.domain.InstallProgressState
import com.example.domain.InstallStage
import com.example.ui.components.LushProgressBar
import com.example.ui.components.MinecraftCharacter3D
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald

@Composable
fun HomeDashboardScreen(
    settings: LushSettings,
    accounts: List<AccountEntity>,
    installedVersions: List<InstalledVersionEntity>,
    installedContent: List<InstalledContentEntity>,
    customSkins: List<SkinHistoryEntity>,
    customCapes: List<CapeHistoryEntity>,
    telemetry: DeviceTelemetry,
    installState: InstallProgressState,
    onPlayPressed: () -> Unit,
    onPauseInstall: () -> Unit,
    onResumeInstall: () -> Unit,
    onCancelInstall: () -> Unit,
    onDismissLaunchDialog: () -> Unit,
    onSelectLoader: (String) -> Unit,
    onOpenVersions: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenSkins: () -> Unit,
    onOpenCapes: () -> Unit,
    onOpenBackgrounds: () -> Unit,
    onOpenVirtualMouse: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenHudPreview: () -> Unit,
    onOpenRecorder: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit = onOpenSettings,
    onNotify: (String) -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    val activeAccount = accounts.firstOrNull { it.isActive } ?: accounts.firstOrNull()
    val matchingInstall = installedVersions.firstOrNull { it.versionId == settings.selectedVersionId }

    val skinBmp = remember(settings.selectedSkinId, customSkins) { resolveActiveSkinBitmap(settings.selectedSkinId, customSkins) }
    val capeBmp = remember(settings.selectedCapeId, customCapes) { resolveActiveCapeBitmap(settings.selectedCapeId, customCapes) }

    val instanceStatus = when {
        installState.active && installState.stage == InstallStage.VERIFYING -> "VERIFYING"
        installState.active && installState.stage == InstallStage.DOWNLOADING_GAME -> "DOWNLOADING"
        installState.active && installState.stage == InstallStage.ERROR -> "CRASHED"
        installState.active -> "INSTALLING"
        matchingInstall?.status == "INCOMPLETE" -> "REPAIR REQUIRED"
        matchingInstall?.status == "INSTALLED" && (
            installState.preflightReport?.isReadyToPlay == true ||
                com.example.domain.RuntimePackageInstaller.hasBundledJre(context, matchingInstall.javaMajorVersion)
            ) -> "READY TO PLAY"
        matchingInstall?.status == "INSTALLED" -> "RUNTIME MISSING"
        else -> "NOT INSTALLED"
    }

    val statusColor = when (instanceStatus) {
        "READY TO PLAY" -> LushEmerald
        "DOWNLOADING", "INSTALLING", "VERIFYING" -> preset.tertiary
        "REPAIR REQUIRED", "RUNTIME MISSING" -> LushAmber
        "CRASHED" -> LushCrimson
        else -> preset.onSurfaceMuted
    }

    val playButtonLabel = when {
        installState.active && installState.isPaused -> "RESUME"
        installState.active && installState.stage == InstallStage.ERROR -> "RETRY"
        installState.active -> "${installState.stage.label.uppercase()}…"
        matchingInstall?.status == "INCOMPLETE" -> "REPAIR INSTANCE"
        matchingInstall?.status == "INSTALLED" -> "PLAY"
        else -> "INSTALL & PLAY"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 480.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // MINIMAL FLOATING TOP TELEMETRY STRIP
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        MinimalStatChip(Icons.Rounded.Memory, "RAM", "${settings.ramAllocationMb}M", preset.tertiary, onOpenPerformance)
                    }
                    item {
                        MinimalStatChip(Icons.Rounded.Layers, "JAVA", "JDK ${matchingInstall?.javaMajorVersion ?: 21}", preset.primary, onOpenVersions)
                    }
                    item {
                        MinimalStatChip(Icons.Rounded.Storage, "FREE", String.format("%.1fG", telemetry.freeStorageGb), LushEmerald, onOpenPerformance)
                    }
                    item {
                        MinimalStatChip(Icons.Rounded.Speed, "PERF", settings.performanceProfile, preset.secondary, onOpenPerformance)
                    }
                    if (!telemetry.isNetworkOnline) {
                        item {
                            MinimalStatChip(Icons.Rounded.WifiOff, "NET", "OFFLINE", LushAmber, {})
                        }
                    }
                }
            }

            if (isWide) {
                // OPEN-AIR PC-CLIENT LAYOUT:
                // Left/Center leaves sky & landscape completely unobstructed, anchored cleanly along bottom.
                // Right displays the clean floating 3D Minecraft Character with ZERO enclosing heavy card!
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.55f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        // Subtle Brand Wordmark sitting cleanly over the sky
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.lush_logo),
                                contentDescription = "LUSH LAUNCHER",
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Column {
                                Text(
                                    text = "LUSH LAUNCHER",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.2.sp
                                    ),
                                    color = Color.White
                                )
                                Text(
                                    text = "MADE BY LOOMINGLUSH",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.1.sp),
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        // Sleek Compact Launch Dock (low-opacity translucent bar, clean crisp corners)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF040918).copy(alpha = 0.56f),
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Minecraft ${settings.selectedVersionId}",
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                            StatusDotBadge(instanceStatus, statusColor)
                                        }
                                        Text(
                                            text = "${settings.selectedLoader}  •  ${installedContent.size} installed addons  •  ${installedVersions.size} instances",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Color.White.copy(alpha = 0.70f),
                                            maxLines = 1
                                        )
                                    }
                                    Surface(
                                        onClick = onOpenVersions,
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f)),
                                        modifier = Modifier.testTag("version_selector_card")
                                    ) {
                                        Text(
                                            text = "Instances",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = preset.tertiary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                // Loader switcher + Compact PLAY button side-by-side
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LazyRow(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        items(listOf("VANILLA", "FABRIC", "FORGE", "NEOFORGE", "QUILT")) { loader ->
                                            val sel = settings.selectedLoader == loader
                                            Surface(
                                                onClick = { onSelectLoader(loader) },
                                                shape = RoundedCornerShape(4.dp),
                                                color = if (sel) preset.primary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.05f),
                                                border = BorderStroke(0.6.dp, if (sel) preset.tertiary else Color.White.copy(alpha = 0.12f)),
                                                modifier = Modifier.testTag("loader_chip_${loader.lowercase()}")
                                            ) {
                                                Text(
                                                    text = loader.lowercase().replaceFirstChar { it.uppercase() },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = if (sel) Color.White else Color.White.copy(alpha = 0.68f),
                                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Compact elegant PLAY button
                                    Button(
                                        onClick = {
                                            when {
                                                installState.active && (installState.isPaused || installState.stage == InstallStage.ERROR) -> onResumeInstall()
                                                !installState.active -> onPlayPressed()
                                            }
                                        },
                                        enabled = !(installState.active && !installState.isPaused && installState.stage != InstallStage.ERROR),
                                        shape = RoundedCornerShape(4.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (matchingInstall?.status == "INSTALLED") LushEmerald else preset.primary,
                                            contentColor = Color(0xFF030B18)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("primary_play_button")
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                matchingInstall?.status == "INSTALLED" -> Icons.Rounded.PlayArrow
                                                matchingInstall?.status == "INCOMPLETE" -> Icons.Rounded.Build
                                                else -> Icons.Rounded.Download
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = playButtonLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp),
                                            maxLines = 1
                                        )
                                    }
                                }

                                if (installState.active) {
                                    InstallProgressStrip(installState, onPauseInstall, onResumeInstall, onCancelInstall)
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // Subtle translucent quick-action strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuickActionPill(Icons.Rounded.Image, "Background", Modifier.weight(1f), onOpenBackgrounds)
                            QuickActionPill(Icons.Rounded.Mouse, "Mouse", Modifier.weight(1f), onOpenVirtualMouse)
                            QuickActionPill(Icons.Rounded.Videocam, "Recording", Modifier.weight(1f), onOpenRecorder)
                            QuickActionPill(Icons.Rounded.Gamepad, "Controls", Modifier.weight(1f), onOpenHudPreview)
                        }
                    }

                    // RIGHT COLUMN: Open floating 3D Minecraft Character over the landscape (NO heavy box!)
                    Column(
                        modifier = Modifier
                            .width(190.dp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            MinecraftCharacter3D(
                                skinBitmap = skinBmp,
                                capeBitmap = capeBmp,
                                username = activeAccount?.username ?: "Steve",
                                isSlim = settings.selectedSkinModel == "SLIM",
                                showUsername = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Compact floating profile strip directly under the character's feet
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(0xFF040918).copy(alpha = 0.56f),
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenAccounts)
                                        .testTag("account_selector_chip"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.AccountCircle,
                                        contentDescription = "Account",
                                        tint = if (activeAccount?.accountType == "MICROSOFT") LushEmerald else preset.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            activeAccount?.username ?: "Steve",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (activeAccount?.accountType == "MICROSOFT") "Microsoft Account" else "Offline Profile",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (activeAccount?.accountType == "MICROSOFT") LushEmerald else Color.White.copy(alpha = 0.65f)
                                        )
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    QuickActionPill(Icons.Rounded.Face, "Skins", Modifier.weight(1f), onOpenSkins)
                                    QuickActionPill(Icons.Rounded.Checkroom, "Capes", Modifier.weight(1f), onOpenCapes)
                                }
                            }
                        }
                    }
                }
            } else {
                // PORTRAIT RESPONSIVE LAYOUT — clean floating character + compact launch dock
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                    ) {
                        MinecraftCharacter3D(
                            skinBitmap = skinBmp,
                            capeBitmap = capeBmp,
                            username = activeAccount?.username ?: "Steve",
                            isSlim = settings.selectedSkinModel == "SLIM",
                            showUsername = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QuickActionPill(Icons.Rounded.Face, "Skins", Modifier.weight(1f), onOpenSkins)
                        QuickActionPill(Icons.Rounded.Checkroom, "Capes", Modifier.weight(1f), onOpenCapes)
                        QuickActionPill(Icons.Rounded.AccountCircle, activeAccount?.username ?: "Account", Modifier.weight(1.2f), onOpenAccounts)
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF040918).copy(alpha = 0.58f),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Minecraft ${settings.selectedVersionId}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                StatusDotBadge(instanceStatus, statusColor)
                            }
                            Text(
                                "${settings.selectedLoader}  •  ${installedContent.size} addons",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Button(
                                onClick = onPlayPressed,
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (matchingInstall?.status == "INSTALLED") LushEmerald else preset.primary,
                                    contentColor = Color(0xFF030B18)
                                ),
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                            ) {
                                Text(playButtonLabel, fontWeight = FontWeight.ExtraBold)
                            }
                            if (installState.active) {
                                InstallProgressStrip(installState, onPauseInstall, onResumeInstall, onCancelInstall)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QuickActionPill(Icons.Rounded.Image, "Scene", Modifier.weight(1f), onOpenBackgrounds)
                        QuickActionPill(Icons.Rounded.Mouse, "Mouse", Modifier.weight(1f), onOpenVirtualMouse)
                        QuickActionPill(Icons.Rounded.Videocam, "Record", Modifier.weight(1f), onOpenRecorder)
                        QuickActionPill(Icons.Rounded.Gamepad, "Controls", Modifier.weight(1f), onOpenHudPreview)
                    }
                }
            }
        }
    }

    // Phase 7: Honest Launch Preflight & Runtime Diagnostics Dialog
    if (installState.showLaunchDialog) {
        val report = installState.preflightReport
        val extIntent = remember(installState.externalLauncherPackage) {
            installState.externalLauncherPackage?.let { pkg ->
                context.packageManager.getLaunchIntentForPackage(pkg)
            }
        }
        val ready = report?.isReadyToPlay == true
        AlertDialog(
            onDismissRequest = onDismissLaunchDialog,
            containerColor = Color(0xFF071024),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (ready) LushEmerald else LushAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            "${report?.readinessStatusLabel ?: "RUNTIME MISSING"} • MC ${installState.versionId}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            "${installState.loaderType} • JDK ${installState.requiredJavaMajor} • ${report?.selectedRenderer ?: "GL4ES"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = preset.tertiary
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Device Capability Snapshot
                    if (report != null) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF030714),
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("DEVICE & GRAPHICS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = preset.primary)
                                Text("${report.device.deviceModel} • API ${report.device.apiLevel} • ${report.device.primaryAbi}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White)
                                Text("GPU: ${report.device.gpuVendor} / ${report.device.gpuRenderer}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.78f))
                                Text("${report.device.glEsVersionString} • ${report.device.resolutionPx} @ ${report.device.refreshRateHz}Hz", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.68f))
                            }
                        }
                    }

                    // File & Integrity Checks
                    Text("FILE & PROFILE CHECKS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = preset.tertiary)
                    installState.readinessChecks.forEach { check ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(check.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White.copy(alpha = 0.85f))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    if (check.passed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (check.passed) LushEmerald else LushAmber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    check.detail,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = if (check.passed) LushEmerald else LushAmber
                                )
                            }
                        }
                    }

                    // Detailed Native Runtime Component Matrix
                    if (report != null) {
                        Spacer(Modifier.height(2.dp))
                        Text("NATIVE RUNTIME COMPONENTS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = LushAmber)
                        report.runtimeAudit.components.filter { it.requiredForLaunch || it.status != com.example.domain.RuntimeComponentStatus.MISSING }.forEach { comp ->
                            val statusColor = when (comp.status) {
                                com.example.domain.RuntimeComponentStatus.VERIFIED -> LushEmerald
                                com.example.domain.RuntimeComponentStatus.CORRUPT,
                                com.example.domain.RuntimeComponentStatus.INCOMPATIBLE_ABI -> LushCrimson
                                com.example.domain.RuntimeComponentStatus.MISSING -> LushAmber
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${comp.name} (${comp.expectedVersion})", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White)
                                    Text("${comp.libraryFile} • ${comp.detail}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = Color.White.copy(alpha = 0.56f))
                                }
                                Text(comp.status.name, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold), color = statusColor)
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Text(
                        installState.runtimeNotice.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    if (!installState.launchCommandPreview.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF030714),
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f))
                        ) {
                            Text(
                                installState.launchCommandPreview,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp
                                ),
                                color = preset.tertiary,
                                modifier = Modifier.padding(7.dp),
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (ready) {
                    Button(
                        onClick = {
                            onDismissLaunchDialog()
                            com.example.domain.LaunchPipelineCoordinator.openGameSurface(
                                context = context,
                                settings = settings,
                                javaMajor = installState.requiredJavaMajor,
                                username = activeAccount?.username ?: "LoomingPlayer",
                                uuid = activeAccount?.uuid ?: ""
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LushEmerald, contentColor = Color(0xFF030B18))
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PLAY MINECRAFT", fontWeight = FontWeight.ExtraBold)
                    }
                } else if (extIntent != null) {
                    Button(onClick = {
                        onDismissLaunchDialog()
                        context.startActivity(extIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open ${report?.runtimeAudit?.externalLauncherLabel?.substringBefore(" ") ?: "Runtime"}")
                    }
                } else {
                    Button(onClick = { onDismissLaunchDialog(); onOpenDiagnostics() }) {
                        Text("Diagnostics")
                    }
                }
            },
            dismissButton = {
                Row {
                    IconButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val textToCopy = report?.errorLog ?: installState.launchCommandPreview.orEmpty()
                        cm.setPrimaryClip(ClipData.newPlainText("Lush Diagnostic Log", textToCopy))
                        onNotify("Full diagnostic log copied.")
                    }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Log", tint = Color.White) }
                    TextButton(onClick = onDismissLaunchDialog) { Text("Close") }
                }
            }
        )
    }
}

@Composable
private fun StatusDotBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(color, RoundedCornerShape(2.dp))
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MinimalStatChip(icon: ImageVector, label: String, value: String, accent: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(4.dp),
        color = Color(0xFF040918).copy(alpha = 0.50f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(12.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.58f))
            Text(value, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold), color = Color.White)
        }
    }
}

@Composable
private fun QuickActionPill(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = Color(0xFF040918).copy(alpha = 0.50f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InstallProgressStrip(
    state: InstallProgressState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color(0xFF020611).copy(alpha = 0.72f),
        border = BorderStroke(0.6.dp, if (state.stage == InstallStage.ERROR) LushCrimson else preset.tertiary.copy(alpha = 0.42f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${state.stage.label}", style = MaterialTheme.typography.labelSmall, color = preset.tertiary, fontWeight = FontWeight.SemiBold)
                Text("${(state.overallProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
            LushProgressBar(state.overallProgress, color = if (state.stage == InstallStage.ERROR) LushCrimson else preset.tertiary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(state.errorMessage ?: state.currentFileLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.68f), maxLines = 1, modifier = Modifier.weight(1f))
                Text(
                    if (state.speedBytesPerSec > 0) "${DeviceMonitor.formatBytes(state.speedBytesPerSec)}/s" else "${state.completedFiles}/${state.totalFiles}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = preset.primary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state.isPaused || state.stage == InstallStage.ERROR) {
                    Button(onClick = onResume, modifier = Modifier.weight(1f).height(32.dp), contentPadding = PaddingValues(0.dp)) {
                        Text(if (state.stage == InstallStage.ERROR) "Retry" else "Resume", fontSize = 11.sp)
                    }
                } else {
                    OutlinedButton(onClick = onPause, modifier = Modifier.weight(1f).height(32.dp), contentPadding = PaddingValues(0.dp)) {
                        Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pause", fontSize = 11.sp)
                    }
                }
                OutlinedButton(onClick = onCancel, modifier = Modifier.height(32.dp), contentPadding = PaddingValues(horizontal = 10.dp)) {
                    Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}
