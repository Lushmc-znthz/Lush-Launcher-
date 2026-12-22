package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.domain.DeviceMonitor
import com.example.domain.LushMediaStore
import com.example.ui.components.LushEmptyState
import com.example.ui.components.LushScreenHeader
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushCrimson
import java.io.File

@Composable
fun ScreenshotGalleryScreen(
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    val view = LocalView.current
    var files by remember { mutableStateOf(loadScreenshots(context)) }
    var previewFile by remember { mutableStateOf<File?>(null) }
    var pendingDelete by remember { mutableStateOf<File?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Screenshot Gallery",
            subtitle = "Auto-saved to Pictures/LUSH LAUNCHER",
            onBack = onBack,
            trailing = {
                Button(onClick = {
                    val bmp = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                    val c = Canvas(bmp)
                    view.draw(c)
                    val (file, uri) = LushMediaStore.saveScreenshot(context, bmp, "LUSH")
                    files = loadScreenshots(context)
                    onNotify(if (uri != null) "Saved to Pictures/LUSH LAUNCHER (${file.name})" else "Saved ${file.name}")
                }) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Capture")
                }
            }
        )

        if (files.isEmpty()) {
            LushEmptyState(
                icon = Icons.Rounded.CameraAlt,
                title = "No Screenshots Yet",
                message = "Tap Capture to save screenshots directly into Pictures/LUSH LAUNCHER in your Gallery."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(files, key = { it.absolutePath }) { file ->
                    val bmp = remember(file.absolutePath) { runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() }
                    Surface(
                        modifier = Modifier
                            .aspectRatio(16f / 10f)
                            .clickable { previewFile = file },
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF060E24).copy(alpha = 0.7f),
                        border = BorderStroke(0.8.dp, preset.border)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (bmp != null) {
                                Image(bmp.asImageBitmap(), contentDescription = file.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            Surface(
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                                color = Color(0xFF030714).copy(alpha = 0.72f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(file.name, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(DeviceMonitor.formatBytes(file.length()), style = MaterialTheme.typography.labelSmall, color = preset.tertiary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewFile?.let { file ->
        val bmp = remember(file.absolutePath) { runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() }
        AlertDialog(
            onDismissRequest = { previewFile = null },
            title = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (bmp != null) {
                        Image(bmp.asImageBitmap(), contentDescription = file.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(170.dp))
                    }
                    Text("Size: ${DeviceMonitor.formatBytes(file.length())} • Pictures/LUSH LAUNCHER", style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                Row {
                    IconButton(onClick = { shareImage(context, file) }) { Icon(Icons.Rounded.Share, contentDescription = "Share") }
                    IconButton(onClick = {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "image/png").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    }) { Icon(Icons.Rounded.OpenInNew, contentDescription = "Open in Gallery") }
                    IconButton(onClick = {
                        previewFile = null
                        pendingDelete = file
                    }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LushCrimson) }
                    TextButton(onClick = { previewFile = null }) { Text("Close") }
                }
            }
        )
    }

    pendingDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Screenshot?") },
            text = { Text("Remove ${file.name} from Lush Launcher?") },
            confirmButton = {
                Button(onClick = {
                    file.delete()
                    files = loadScreenshots(context)
                    pendingDelete = null
                    onNotify("Deleted ${file.name}")
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

private fun loadScreenshots(context: android.content.Context): List<File> =
    LushMediaStore.screenshotsDir(context).listFiles()
        ?.filter { it.isFile && it.extension.equals("png", ignoreCase = true) }
        ?.sortedByDescending { it.lastModified() }
        .orEmpty()

private fun shareImage(context: android.content.Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
}
