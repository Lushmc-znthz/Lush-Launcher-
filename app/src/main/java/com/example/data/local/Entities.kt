package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val username: String,
    val uuid: String,
    val accountType: String, // "OFFLINE" or "MICROSOFT"
    val encryptedAccessToken: String? = null,
    val encryptedRefreshToken: String? = null,
    val tokenExpiresAt: Long = 0L,
    val hasMinecraftOwnership: Boolean = false,
    val skinUri: String? = null,
    val capeName: String? = null,
    val isActive: Boolean = false,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "installed_versions")
data class InstalledVersionEntity(
    @PrimaryKey val versionId: String,
    val versionType: String, // release, snapshot, old_beta, old_alpha
    val loaderType: String, // VANILLA, FABRIC, FORGE, NEOFORGE, QUILT
    val loaderVersion: String? = null,
    val javaMajorVersion: Int = 21,
    val status: String, // INSTALLED, INCOMPLETE, CORRUPTED
    val diskSizeBytes: Long = 0L,
    val fileCount: Int = 0,
    val expectedFileCount: Int = 0,
    val clientSha1: String? = null,
    val gameDirPath: String,
    val lastPlayedAt: Long = 0L,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "installed_content")
data class InstalledContentEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val title: String,
    val author: String,
    val contentType: String, // MOD, MODPACK, SHADER, RESOURCEPACK
    val source: String, // MODRINTH, CURSEFORGE, LOCAL
    val versionNumber: String,
    val gameVersion: String,
    val loader: String,
    val fileName: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val sha1: String? = null,
    val iconUrl: String? = null,
    val isEnabled: Boolean = true,
    val isFavorite: Boolean = false,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "servers")
data class ServerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val port: Int = 25565,
    val isFavorite: Boolean = false,
    val lastJoinedAt: Long = 0L,
    val lastPingMs: Int? = null,
    val lastOnline: Boolean? = null,
    val lastPlayersText: String? = null,
    val lastVersionText: String? = null,
    val lastMotd: String? = null,
    val lastCheckedAt: Long = 0L
)

@Entity(tableName = "download_history")
data class DownloadHistoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String, // MINECRAFT, JAVA_INFO, MOD, SHADER, RESOURCEPACK, MODPACK
    val fileName: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: String, // COMPLETED, FAILED, CANCELLED, PAUSED
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "control_layouts")
data class ControlLayoutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val creator: String,
    val category: String, // PvP, Survival, Building, Tablet, Custom
    val layoutType: String, // TOUCH, HUD
    val jsonPayload: String,
    val isFavorite: Boolean = false,
    val isActive: Boolean = false,
    val rating: Float = 5.0f,
    val downloadsCount: Int = 1,
    val isCommunityPack: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteProjectEntity(
    @PrimaryKey val projectId: String,
    val title: String,
    val author: String,
    val contentType: String,
    val source: String,
    val iconUrl: String? = null,
    val description: String = "",
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "skin_history")
data class SkinHistoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val localPath: String,
    val category: String = "Custom",
    val isSlim: Boolean = false,
    val isFavorite: Boolean = false,
    val isSelected: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cape_history")
data class CapeHistoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val localPath: String,
    val isFavorite: Boolean = false,
    val isSelected: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
)
