package com.example.data.repository

import com.example.data.local.AccountDao
import com.example.data.local.AccountEntity
import com.example.data.local.ControlLayoutDao
import com.example.data.local.ControlLayoutEntity
import com.example.data.local.LushCryptoManager
import com.example.data.local.ServerDao
import com.example.data.local.ServerEntity
import com.example.domain.HudLayoutPayload
import com.example.domain.LayoutSerializer
import com.example.domain.TouchLayoutPayload
import com.example.domain.defaultHudModules
import com.example.domain.defaultTouchButtons
import com.example.domain.pvpTouchButtons
import java.util.UUID

class LushRepository(
    private val accountDao: AccountDao,
    private val serverDao: ServerDao,
    private val layoutDao: ControlLayoutDao,
    private val layoutSerializer: LayoutSerializer
) {
    val accounts = accountDao.observeAll()
    val servers = serverDao.observeAll()
    val layouts = layoutDao.observeAll()

    suspend fun createOfflineAccount(username: String): AccountEntity {
        val clean = username.trim().take(16).ifBlank { "LushPlayer" }
        val offlineUuid = UUID.nameUUIDFromBytes("OfflinePlayer:$clean".toByteArray(Charsets.UTF_8))
            .toString()
        val entity = AccountEntity(
            id = "offline_${UUID.randomUUID()}",
            username = clean,
            uuid = offlineUuid,
            accountType = "OFFLINE",
            hasMinecraftOwnership = false,
            isActive = true,
            lastUsedAt = System.currentTimeMillis()
        )
        accountDao.upsert(entity)
        accountDao.setActive(entity.id)
        return entity
    }

    suspend fun saveMicrosoftAccount(
        username: String,
        uuid: String,
        accessToken: String,
        refreshToken: String,
        expiresInSec: Long,
        hasOwnership: Boolean,
        capeName: String?
    ): AccountEntity {
        val encAccess = LushCryptoManager.encrypt(accessToken)
        val encRefresh = if (refreshToken.isNotBlank()) LushCryptoManager.encrypt(refreshToken) else null
        val entity = AccountEntity(
            id = "ms_$uuid",
            username = username,
            uuid = uuid,
            accountType = "MICROSOFT",
            encryptedAccessToken = encAccess,
            encryptedRefreshToken = encRefresh,
            tokenExpiresAt = System.currentTimeMillis() + expiresInSec * 1000L,
            hasMinecraftOwnership = hasOwnership,
            capeName = capeName,
            isActive = true,
            lastUsedAt = System.currentTimeMillis()
        )
        accountDao.upsert(entity)
        accountDao.setActive(entity.id)
        return entity
    }

    suspend fun switchAccount(id: String) {
        accountDao.setActive(id)
        accountDao.touchLastUsed(id)
    }

    suspend fun updateAccountUsername(account: AccountEntity, newName: String) {
        if (account.accountType != "OFFLINE") return
        val clean = newName.trim().take(16).ifBlank { account.username }
        val newUuid = UUID.nameUUIDFromBytes("OfflinePlayer:$clean".toByteArray(Charsets.UTF_8)).toString()
        accountDao.upsert(account.copy(username = clean, uuid = newUuid))
    }

    suspend fun deleteAccount(id: String) {
        accountDao.deleteById(id)
    }

    suspend fun seedInitialDataIfEmpty(
        hasAccounts: Boolean,
        hasServers: Boolean,
        hasLayouts: Boolean
    ) {
        if (!hasAccounts) {
            createOfflineAccount("LoomingPlayer")
        }
        if (!hasServers) {
            // Well-known public Java server addresses (status left null until user pings over real TCP)
            val defaults = listOf(
                ServerEntity(id = "srv_hypixel", name = "Hypixel Network", address = "mc.hypixel.net", port = 25565, isFavorite = true),
                ServerEntity(id = "srv_cubecraft", name = "CubeCraft Java", address = "play.cubecraft.net", port = 25565, isFavorite = false),
                ServerEntity(id = "srv_2b2t", name = "2b2t Archive", address = "2b2t.org", port = 25565, isFavorite = false)
            )
            defaults.forEach { serverDao.upsert(it) }
        }
        if (!hasLayouts) {
            val defaultTouch = ControlLayoutEntity(
                id = "touch_sakura_default",
                name = "Sakura Standard",
                creator = "LoomingLush",
                category = "Survival",
                layoutType = "TOUCH",
                jsonPayload = layoutSerializer.encodeTouch(TouchLayoutPayload(layoutName = "Sakura Standard", buttons = defaultTouchButtons())),
                isFavorite = true,
                isActive = true,
                rating = 4.9f,
                downloadsCount = 1,
                isCommunityPack = true
            )
            val pvpTouch = ControlLayoutEntity(
                id = "touch_pvp_claw",
                name = "Crystal PvP 4-Finger",
                creator = "LoomingLush",
                category = "PvP",
                layoutType = "TOUCH",
                jsonPayload = layoutSerializer.encodeTouch(TouchLayoutPayload(layoutName = "Crystal PvP 4-Finger", buttons = pvpTouchButtons())),
                isFavorite = false,
                isActive = false,
                rating = 4.8f,
                downloadsCount = 1,
                isCommunityPack = true
            )
            val defaultHud = ControlLayoutEntity(
                id = "hud_lush_pro",
                name = "Lush Client Pro HUD",
                creator = "LoomingLush",
                category = "PvP",
                layoutType = "HUD",
                jsonPayload = layoutSerializer.encodeHud(HudLayoutPayload(layoutName = "Lush Client Pro HUD", modules = defaultHudModules())),
                isFavorite = true,
                isActive = true,
                rating = 5.0f,
                downloadsCount = 1,
                isCommunityPack = true
            )
            layoutDao.upsert(defaultTouch)
            layoutDao.upsert(pvpTouch)
            layoutDao.upsert(defaultHud)
        }
    }
}
