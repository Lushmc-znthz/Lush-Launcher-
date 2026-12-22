package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.LushSettings
import com.example.domain.DeviceMonitor
import com.example.domain.LushMediaStore
import com.example.domain.SavedMediaInfo
import com.example.recorder.ScreenRecordBus
import com.example.recorder.ScreenRecordService
import com.example.ui.components.LushEmptyState
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecorderScreen(
    settings: LushSettings,
    onUpdateSettings: ((LushSettings) -> LushSettings) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    val recorderState by ScreenRecordBus.state.collectAsStateWithLifecycle()

    var recordings by remember { mutableStateOf(listRecordingsInfo(context)) }
    var pendingDelete by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(recorderState.isRecording, recorderState.lastSavedMessage) {
        recordings = listRecordingsInfo(context)
        recorderState.lastSavedMessage?.let { onNotify(it) }
        recorderState.errorMessage?.let { onNotify(it) }
    }

    val projectionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val svcIntent = Intent(context, ScreenRecordService::class.java).apply {
                action = ScreenRecordService.ACTION_START
                putExtra(ScreenRecordService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenRecordService.EXTRA_DATA, result.data)
                putExtra(ScreenRecordService.EXTRA_RESOLUTION, settings.recordResolution)
                putExtra(ScreenRecordService.EXTRA_FPS, settings.recordFps)
                putExtra(ScreenRecordService.EXTRA_AUDIO_MODE, settings.recordAudioMode)
                putExtra(ScreenRecordService.EXTRA_BITRATE_MBPS, settings.recordBitrateMbps)
            }
            ContextCompat.startForegroundService(context, svcIntent)
        } else onNotify("Screen recording permission cancelled.")
    }

    fun launchProjection() {
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(mpm.createScreenCaptureIntent())
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchProjection() else onNotify("Microphone denied. Use No Audio mode.")
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        val needsMic = settings.recordAudioMode == "MIC_ONLY" || settings.recordAudioMode == "MIC_AND_INTERNAL"
        if (needsMic && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else launchProjection()
    }

    fun onStartClicked() {
        ScreenRecordBus.clearMessages()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        val needsMic = settings.recordAudioMode == "MIC_ONLY" || settings.recordAudioMode == "MIC_AND_INTERNAL"
        if (needsMic && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        launchProjection()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Lush Screen Recorder",
            subtitle = "Auto-saves MP4 to Movies/LUSH LAUNCHER (Gallery)",
            onBack = onBack
        )

        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                LushGlassCard(borderColor = if (recorderState.isRecording) LushCrimson else preset.secondary.copy(alpha = 0.35f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        LushStatusPill(
                            text = when {
                                recorderState.isRecording && recorderState.isPaused -> "PAUSED"
                                recorderState.isRecording -> "RECORDING • ${settings.recordResolution}"
                                else -> "AUTO-SAVE: MOVIES/LUSH LAUNCHER"
                            },
                            color = if (recorderState.isRecording) LushCrimson else LushEmerald
                        )
                        Text(formatTimer(recorderState.elapsedSeconds), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (recorderState.isRecording) LushCrimson else preset.onBackground)
                    }
                    Spacer(Modifier.height(8.dp))
                    if (!recorderState.isRecording) {
                        Button(
                            onClick = { onStartClicked() },
                            colors = ButtonDefaults.buttonColors(containerColor = LushCrimson),
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        ) {
                            Icon(Icons.Rounded.FiberManualRecord, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Gameplay Recording", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    context.startService(Intent(context, ScreenRecordService::class.java).apply {
                                        action = if (recorderState.isPaused) ScreenRecordService.ACTION_RESUME else ScreenRecordService.ACTION_PAUSE
                                    })
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(if (recorderState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (recorderState.isPaused) "Resume" else "Pause")
                            }
                            Button(
                                onClick = {
                                    context.startService(Intent(context, ScreenRecordService::class.java).apply { action = ScreenRecordService.ACTION_STOP })
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LushCrimson),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stop & Save")
                            }
                        }
                    }
                }
            }

            item {
                LushGlassCard(padding = 10.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("720p", "1080p", "1440p").forEach { res ->
                            FilterChip(selected = settings.recordResolution == res, onClick = { onUpdateSettings { it.copy(recordResolution = res) } }, label = { Text(res) })
                        }
                        listOf(30, 60).forEach { fps ->
                            FilterChip(selected = settings.recordFps == fps, onClick = { onUpdateSettings { it.copy(recordFps = fps) } }, label = { Text("${fps}fps") })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NO_AUDIO" to "No Audio", "MIC_ONLY" to "Mic Only").forEach { (k, l) ->
                            FilterChip(selected = settings.recordAudioMode == k, onClick = { onUpdateSettings { it.copy(recordAudioMode = k) } }, label = { Text(l) })
                        }
                    }
                    Text("Bitrate: ${settings.recordBitrateMbps} Mbps", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                    Slider(value = settings.recordBitrateMbps.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(recordBitrateMbps = v.toInt()) } }, valueRange = 2f..20f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("LUSH LAUNCHER Watermark Option", style = MaterialTheme.typography.labelMedium, color = preset.onBackground)
                        Switch(checked = settings.recordWatermark, onCheckedChange = { v -> onUpdateSettings { it.copy(recordWatermark = v) } })
                    }
                }
            }

            item {
                Text("Recording Gallery (${recordings.size})", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
            }

            if (recordings.isEmpty()) {
                item {
                    LushEmptyState(
                        icon = Icons.Rounded.Videocam,
                        title = "No Recordings Yet",
                        message = "Every stopped recording auto-saves to Movies/LUSH LAUNCHER and appears in your phone's Gallery."
                    )
                }
            } else {
                items(recordings, key = { it.file.absolutePath }) { info ->
                    val thumb = remember(info.file.absolutePath) { LushMediaStore.loadVideoThumbnail(info.file) }
                    val dateStr = remember(info.lastModifiedMs) {
                        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(info.lastModifiedMs))
                    }
                    LushGlassCard(padding = 8.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF030714),
                                border = BorderStroke(0.7.dp, preset.border),
                                modifier = Modifier
                                    .size(width = 86.dp, height = 50.dp)
                                    .clickable { playVideo(context, info.file) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (thumb != null) {
                                        Image(thumb.asImageBitmap(), contentDescription = info.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(info.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = preset.onBackground, maxLines = 1)
                                Text(
                                    "${info.resolutionText.ifBlank { "MP4" }} • ${formatTimer(info.durationMs / 1000L)} • ${DeviceMonitor.formatBytes(info.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = preset.primary
                                )
                                Text("$dateStr • Movies/LUSH LAUNCHER", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                            }
                            IconButton(onClick = { shareVideo(context, info.file) }) { Icon(Icons.Rounded.Share, contentDescription = "Share", tint = preset.tertiary, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { pendingDelete = info.file }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LushCrimson, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { f ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Recording?") },
            text = { Text("Remove ${f.name} from Lush Launcher?") },
            confirmButton = {
                Button(onClick = {
                    f.delete()
                    recordings = listRecordingsInfo(context)
                    pendingDelete = null
                    onNotify("Deleted ${f.name}")
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

private fun listRecordingsInfo(context: Context): List<SavedMediaInfo> =
    ScreenRecordService.recordingsDir(context).listFiles()
        ?.filter { it.isFile && it.extension.equals("mp4", ignoreCase = true) }
        ?.sortedByDescending { it.lastModified() }
        ?.map { LushMediaStore.inspectVideo(it) }
        .orEmpty()

private fun formatTimer(sec: Long): String = String.format("%02d:%02d", sec / 60, sec % 60)

private fun playVideo(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
}

private fun shareVideo(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
}
