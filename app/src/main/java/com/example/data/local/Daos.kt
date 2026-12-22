package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY isActive DESC, lastUsedAt DESC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: AccountEntity)

    @Query("UPDATE accounts SET isActive = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setActive(id: String)

    @Query("UPDATE accounts SET lastUsedAt = :ts WHERE id = :id")
    suspend fun touchLastUsed(id: String, ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface InstalledVersionDao {
    @Query("SELECT * FROM installed_versions ORDER BY lastPlayedAt DESC, installedAt DESC")
    fun observeAll(): Flow<List<InstalledVersionEntity>>

    @Query("SELECT * FROM installed_versions WHERE versionId = :versionId LIMIT 1")
    suspend fun getById(versionId: String): InstalledVersionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(version: InstalledVersionEntity)

    @Query("UPDATE installed_versions SET lastPlayedAt = :ts WHERE versionId = :versionId")
    suspend fun markPlayed(versionId: String, ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM installed_versions WHERE versionId = :versionId")
    suspend fun deleteById(versionId: String)
}

@Dao
interface InstalledContentDao {
    @Query("SELECT * FROM installed_content ORDER BY installedAt DESC")
    fun observeAll(): Flow<List<InstalledContentEntity>>

    @Query("SELECT * FROM installed_content WHERE contentType = :type ORDER BY installedAt DESC")
    fun observeByType(type: String): Flow<List<InstalledContentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: InstalledContentEntity)

    @Query("UPDATE installed_content SET isEnabled = :enabled, filePath = :newPath, fileName = :newName WHERE id = :id")
    suspend fun updateToggle(id: String, enabled: Boolean, newPath: String, newName: String)

    @Query("DELETE FROM installed_content WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ServerDao {
    @Query("SELECT * FROM servers ORDER BY isFavorite DESC, lastJoinedAt DESC, name ASC")
    fun observeAll(): Flow<List<ServerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(server: ServerEntity)

    @Query("UPDATE servers SET lastPingMs = :pingMs, lastOnline = :online, lastPlayersText = :players, lastVersionText = :version, lastMotd = :motd, lastCheckedAt = :ts WHERE id = :id")
    suspend fun updatePing(id: String, pingMs: Int?, online: Boolean, players: String?, version: String?, motd: String?, ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM servers WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface DownloadHistoryDao {
    @Query("SELECT * FROM download_history ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<DownloadHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DownloadHistoryEntity)

    @Query("DELETE FROM download_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM download_history")
    suspend fun clearAll()
}

@Dao
interface ControlLayoutDao {
    @Query("SELECT * FROM control_layouts ORDER BY isActive DESC, updatedAt DESC")
    fun observeAll(): Flow<List<ControlLayoutEntity>>

    @Query("SELECT * FROM control_layouts WHERE layoutType = :type ORDER BY isActive DESC, updatedAt DESC")
    fun observeByType(type: String): Flow<List<ControlLayoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(layout: ControlLayoutEntity)

    @Query("UPDATE control_layouts SET isActive = CASE WHEN id = :id THEN 1 ELSE 0 END WHERE layoutType = :type")
    suspend fun setActive(id: String, type: String)

    @Query("DELETE FROM control_layouts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface FavoriteProjectDao {
    @Query("SELECT * FROM favorites ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<FavoriteProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(fav: FavoriteProjectEntity)

    @Query("DELETE FROM favorites WHERE projectId = :projectId")
    suspend fun deleteById(projectId: String)
}

@Dao
interface SkinHistoryDao {
    @Query("SELECT * FROM skin_history ORDER BY isSelected DESC, isFavorite DESC, addedAt DESC")
    fun observeAll(): Flow<List<SkinHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(skin: SkinHistoryEntity)

    @Query("UPDATE skin_history SET isSelected = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun select(id: String)

    @Query("UPDATE skin_history SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: String, fav: Boolean)

    @Query("DELETE FROM skin_history WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CapeHistoryDao {
    @Query("SELECT * FROM cape_history ORDER BY isSelected DESC, isFavorite DESC, addedAt DESC")
    fun observeAll(): Flow<List<CapeHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cape: CapeHistoryEntity)

    @Query("UPDATE cape_history SET isSelected = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun select(id: String)

    @Query("UPDATE cape_history SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: String, fav: Boolean)

    @Query("DELETE FROM cape_history WHERE id = :id")
    suspend fun deleteById(id: String)
}
