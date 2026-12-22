package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.SkinHistoryEntity
import com.example.data.remote.MicrosoftAuthResult
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald
import java.io.File

@Composable
fun AccountsAndSkinsScreen(
    accounts: List<AccountEntity>,
    skins: List<SkinHistoryEntity>,
    msAuthState: MicrosoftAuthResult?,
    savedClientId: String,
    onCreateOffline: (String) -> Unit,
    onRenameOffline: (AccountEntity, String) -> Unit,
    onSwitchAccount: (String) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onStartMicrosoftLogin: (String) -> Unit,
    onClearMsState: () -> Unit,
    onImportSkin: (Uri, String) -> Unit,
    onSelectSkin: (String) -> Unit,
    onDeleteSkin: (SkinHistoryEntity) -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf("ACCOUNTS") } // ACCOUNTS or SKINS
    var showAddOffline by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var offlineNameInput by remember { mutableStateOf("") }
    var msClientIdInput by remember { mutableStateOf(savedClientId) }

    val skinPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportSkin(uri, "Skin #${skins.size + 1}")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Lush Accounts & Skins",
            subtitle = "Offline profiles, Microsoft OAuth • LoomingLush",
            onBack = onBack
        )

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeTab == "ACCOUNTS",
                onClick = { activeTab = "ACCOUNTS" },
                label = { Text("Accounts (${accounts.size})") }
            )
            FilterChip(
                selected = activeTab == "SKINS",
                onClick = { activeTab = "SKINS" },
                label = { Text("Skins & Capes (${skins.size})") }
            )
        }

        if (activeTab == "ACCOUNTS") {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Microsoft Official OAuth Card
                item {
                    LushGlassCard(borderColor = preset.primary.copy(alpha = 0.5f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = preset.primary)
                            Text("Microsoft Account (OAuth Device Flow)", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Uses official Microsoft OAuth 2.0 + Xbox Live + XSTS + Minecraft ownership check. Passwords are never stored; tokens are encrypted in Android Keystore.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = preset.onSurfaceMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = msClientIdInput,
                            onValueChange = { msClientIdInput = it },
                            label = { Text("Azure App Client ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onStartMicrosoftLogin(msClientIdInput) },
                            modifier = Modifier.fillMaxWidth().testTag("microsoft_login_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign in with Microsoft")
                        }

                        when (msAuthState) {
                            is MicrosoftAuthResult.DeviceCodeIssued -> {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = preset.backgroundStart,
                                    border = BorderStroke(1.dp, preset.tertiary)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Enter code at microsoft.com/link:", style = MaterialTheme.typography.bodyMedium, color = preset.onSurfaceMuted)
                                        Text(msAuthState.userCode, style = MaterialTheme.typography.displayMedium, color = preset.tertiary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(msAuthState.verificationUri))
                                                context.startActivity(intent)
                                            }) {
                                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Open Browser")
                                            }
                                            TextButton(onClick = onClearMsState) { Text("Cancel") }
                                        }
                                    }
                                }
                            }
                            is MicrosoftAuthResult.Error -> {
                                Spacer(Modifier.height(8.dp))
                                Text(msAuthState.message, color = LushCrimson, style = MaterialTheme.typography.bodyMedium)
                            }
                            is MicrosoftAuthResult.Authenticated -> {
                                Spacer(Modifier.height(8.dp))
                                Text("Authenticated as ${msAuthState.username} (Ownership verified!)", color = LushEmerald, style = MaterialTheme.typography.bodyMedium)
                            }
                            else -> Unit
                        }
                    }
                }

                // Offline Profile Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Saved Profiles", style = MaterialTheme.typography.titleLarge, color = preset.onBackground)
                        Button(
                            onClick = {
                                offlineNameInput = ""
                                showAddOffline = true
                            },
                            modifier = Modifier.testTag("add_offline_account_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Offline Profile")
                        }
                    }
                }

                items(accounts, key = { it.id }) { acc ->
                    LushGlassCard(
                        borderColor = if (acc.isActive) preset.tertiary else null,
                        onClick = { onSwitchAccount(acc.id) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        if (acc.accountType == "MICROSOFT") LushEmerald.copy(alpha = 0.2f)
                                        else preset.primary.copy(alpha = 0.18f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AccountCircle,
                                    contentDescription = acc.username,
                                    tint = if (acc.accountType == "MICROSOFT") LushEmerald else preset.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(acc.username, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = preset.onBackground)
                                    if (acc.isActive) LushStatusPill("ACTIVE", preset.tertiary)
                                }
                                Text(
                                    text = if (acc.accountType == "MICROSOFT") "Microsoft • Java Verified" else "Offline • Local Only (not premium)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (acc.accountType == "MICROSOFT") LushEmerald else LushAmber
                                )
                                Text(
                                    text = "UUID: ${acc.uuid.take(18)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = preset.onSurfaceMuted
                                )
                            }
                            if (acc.accountType == "OFFLINE") {
                                IconButton(onClick = {
                                    offlineNameInput = acc.username
                                    editingAccount = acc
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = preset.primary)
                                }
                            }
                            if (accounts.size > 1) {
                                IconButton(onClick = { onDeleteAccount(acc.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LushCrimson)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LushGlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Skin & Cape Manager", style = MaterialTheme.typography.titleLarge, color = preset.onBackground)
                                Text(
                                    "Import 64×64 PNG skins via the zero-permission Android Photo Picker.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = preset.onSurfaceMuted
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = {
                                skinPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import")
                            }
                        }
                    }
                }

                item {
                    LushGlassCard(borderColor = preset.secondary.copy(alpha = 0.4f)) {
                        Text("Official Cape Compatibility", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                        Spacer(Modifier.height(4.dp))
                        val activeMs = accounts.firstOrNull { it.accountType == "MICROSOFT" && it.isActive }
                        Text(
                            if (activeMs?.capeName != null) "Active Microsoft Cape: ${activeMs.capeName}"
                            else "Official Mojang capes are applied automatically when signed in with an entitled Microsoft account.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = preset.onSurfaceMuted
                        )
                    }
                }

                if (skins.isEmpty()) {
                    item {
                        LushGlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Face, contentDescription = null, tint = preset.primary, modifier = Modifier.size(32.dp))
                                Text("No skins imported yet. Tap Import to preview your Minecraft skin head & history.", color = preset.onSurfaceMuted)
                            }
                        }
                    }
                } else {
                    items(skins, key = { it.id }) { skin ->
                        val bitmap = remember(skin.localPath) {
                            runCatching {
                                if (File(skin.localPath).exists()) BitmapFactory.decodeFile(skin.localPath) else null
                            }.getOrNull()
                        }
                        LushGlassCard(
                            borderColor = if (skin.isSelected) preset.tertiary else null,
                            onClick = { onSelectSkin(skin.id) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Surface(
                                    modifier = Modifier.size(56.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = preset.backgroundStart,
                                    border = BorderStroke(1.dp, preset.border)
                                ) {
                                    if (bitmap != null) {
                                        val img = bitmap.asImageBitmap()
                                        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                            val faceSize = (bitmap.width / 8).coerceAtLeast(1)
                                            drawImage(
                                                image = img,
                                                srcOffset = IntOffset(faceSize, faceSize),
                                                srcSize = IntSize(faceSize, faceSize),
                                                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                                filterQuality = FilterQuality.None
                                            )
                                        }
                                    } else {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Face, contentDescription = null, tint = preset.primary)
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(skin.name, style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                                    Text(if (skin.isSelected) "Selected for profile" else "Tap to equip", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                                }
                                if (skin.isSelected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = preset.tertiary)
                                }
                                IconButton(onClick = { onDeleteSkin(skin) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete skin", tint = LushCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddOffline) {
        AlertDialog(
            onDismissRequest = { showAddOffline = false },
            title = { Text("Create Offline Profile") },
            text = {
                OutlinedTextField(
                    value = offlineNameInput,
                    onValueChange = { if (it.length <= 16) offlineNameInput = it },
                    label = { Text("Username (max 16 chars)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (offlineNameInput.isNotBlank()) onCreateOffline(offlineNameInput)
                    showAddOffline = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddOffline = false }) { Text("Cancel") } }
        )
    }

    editingAccount?.let { acc ->
        AlertDialog(
            onDismissRequest = { editingAccount = null },
            title = { Text("Edit Offline Username") },
            text = {
                OutlinedTextField(
                    value = offlineNameInput,
                    onValueChange = { if (it.length <= 16) offlineNameInput = it },
                    label = { Text("New Username") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameOffline(acc, offlineNameInput)
                    editingAccount = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingAccount = null }) { Text("Cancel") } }
        )
    }
}
