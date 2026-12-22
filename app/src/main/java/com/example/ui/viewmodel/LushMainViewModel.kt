package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.graphics.BitmapFactory
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LushApplication
import com.example.data.local.AccountEntity
import com.example.data.local.CapeHistoryEntity
import com.example.data.local.ControlLayoutEntity
import com.example.data.local.DownloadHistoryEntity
import com.example.data.local.FavoriteProjectEntity
import com.example.data.local.InstalledContentEntity
import com.example.data.local.InstalledVersionEntity
import com.example.data.local.LushCryptoManager
import com.example.data.local.LushSettings
import com.example.data.local.ServerEntity
import com.example.data.local.SkinHistoryEntity
import com.example.data.remote.MicrosoftAuthResult
import com.example.data.remote.MinecraftServerPing
import com.example.data.remote.ModrinthProjectHit
import com.example.data.remote.ModrinthVersion
import com.example.data.remote.MojangVersionSummary
import com.example.domain.BuiltInSkinsAndCapes
import com.example.domain.DeviceMonitor
import com.example.domain.DeviceTelemetry
import com.example.domain.HudLayoutPayload
import com.example.domain.TouchLayoutPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed class ManifestUiState {
    data object Loading : ManifestUiState()
    data class Success(val latestRelease: String, val versions: List<MojangVersionSummary>) : ManifestUiState()
    data class Error(val message: String) : ManifestUiState()
}

data class ModExploreState(
    val source: String = "MODRINTH", // MODRINTH or CURSEFORGE
    val category: String = "mod", // mod, modpack, shader, resourcepack
    val query: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val results: List<ModrinthProjectHit> = emptyList(),
    val selectedProject: ModrinthProjectHit? = null,
    val projectVersions: List<ModrinthVersion> = emptyList(),
    val versionsLoading: Boolean = false
)

data class LushToast(val id: Long = System.nanoTime(), val message: String, val isError: Boolean = false)

class LushMainViewModel(app: Application) : AndroidViewModel(app) {
    private val lush = app as LushApplication
    val installState = lush.installManager.state
    val activeDownloads = lush.downloadManager.tasks

    val settings: StateFlow<LushSettings> = lush.preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LushSettings())

    val accounts: StateFlow<List<AccountEntity>> = lush.database.accountDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val installedVersions: StateFlow<List<InstalledVersionEntity>> = lush.database.installedVersionDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val installedContent: StateFlow<List<InstalledContentEntity>> = lush.database.installedContentDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val servers: StateFlow<List<ServerEntity>> = lush.database.serverDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadHistory: StateFlow<List<DownloadHistoryEntity>> = lush.database.downloadHistoryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val controlLayouts: StateFlow<List<ControlLayoutEntity>> = lush.database.controlLayoutDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteProjectEntity>> = lush.database.favoriteProjectDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val skinHistory: StateFlow<List<SkinHistoryEntity>> = lush.database.skinHistoryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val capeHistory: StateFlow<List<CapeHistoryEntity>> = lush.database.capeHistoryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _manifestState = MutableStateFlow<ManifestUiState>(ManifestUiState.Loading)
    val manifestState: StateFlow<ManifestUiState> = _manifestState.asStateFlow()

    private val _telemetry = MutableStateFlow(DeviceMonitor.snapshot(app))
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _modExplore = MutableStateFlow(ModExploreState())
    val modExplore: StateFlow<ModExploreState> = _modExplore.asStateFlow()

    private val _msAuthState = MutableStateFlow<MicrosoftAuthResult?>(null)
    val msAuthState: StateFlow<MicrosoftAuthResult?> = _msAuthState.asStateFlow()
    private var msPollJob: Job? = null

    private val _pingingServerIds = MutableStateFlow<Set<String>>(emptySet())
    val pingingServerIds: StateFlow<Set<String>> = _pingingServerIds.asStateFlow()

    private val _toast = MutableStateFlow<LushToast?>(null)
    val toast: StateFlow<LushToast?> = _toast.asStateFlow()

    private val _appLogs = MutableStateFlow<List<String>>(listOf("[INIT] Lush Launcher core services ready."))
    val appLogs: StateFlow<List<String>> = _appLogs.asStateFlow()

    init {
        fetchMojangManifest()
        searchModrinth()
        refreshTelemetry()
    }

    fun log(msg: String) {
        _appLogs.update { (listOf("[${java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())}] $msg") + it).take(80) }
    }

    fun showToast(msg: String, isError: Boolean = false) {
        _toast.value = LushToast(message = msg, isError = isError)
        log(if (isError) "ERR: $msg" else msg)
    }

    fun clearToast() {
        _toast.value = null
    }

    fun playClick() = lush.soundEngine.playClick()
    fun playNav() = lush.soundEngine.playNavigate()
    fun playStartupChime() = lush.soundEngine.playStartupChime()

    fun refreshTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            _telemetry.value = DeviceMonitor.snapshot(getApplication())
        }
    }

    fun updateSettings(transform: (LushSettings) -> LushSettings) {
        viewModelScope.launch {
            lush.preferences.update(transform)
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            lush.preferences.resetAll()
            showToast("All settings reset to Sakura Blue defaults.")
        }
    }

    fun fetchMojangManifest() {
        viewModelScope.launch {
            _manifestState.value = ManifestUiState.Loading
            runCatching {
                lush.mojangApi.getVersionManifest()
            }.onSuccess { resp ->
                _manifestState.value = ManifestUiState.Success(resp.latest.release, resp.versions)
                log("Loaded ${resp.versions.size} official Mojang versions (latest ${resp.latest.release}).")
            }.onFailure { ex ->
                _manifestState.value = ManifestUiState.Error(
                    ex.localizedMessage ?: "Offline or unable to reach launchermeta.mojang.com."
                )
                log("Manifest fetch failed: ${ex.localizedMessage}")
            }
        }
    }

    fun onPlayPressed() {
        val current = settings.value
        val activeAccount = accounts.value.firstOrNull { it.isActive } ?: accounts.value.firstOrNull()
        val username = activeAccount?.username ?: "LoomingPlayer"
        val uuid = activeAccount?.uuid ?: UUID.randomUUID().toString()
        val installed = installedVersions.value.firstOrNull { it.versionId == current.selectedVersionId }

        if (installed != null && installed.status == "INSTALLED") {
            lush.installManager.prepareLaunchOnly(installed, current, username, uuid)
            log("Preparing launch for ${installed.versionId} (${installed.loaderType}) as $username")
            return
        }

        val manifest = _manifestState.value
        if (manifest is ManifestUiState.Success) {
            val summary = manifest.versions.firstOrNull { it.id == current.selectedVersionId }
                ?: manifest.versions.firstOrNull { it.id == manifest.latestRelease }
                ?: return
            lush.installManager.startOrRepair(summary, current.selectedLoader, current, username, uuid)
            log("Starting installation for Minecraft ${summary.id} (${current.selectedLoader})")
        } else {
            fetchMojangManifest()
            showToast("Fetching official Mojang version list first. Check your connection.", isError = true)
        }
    }

    fun repairVersion(versionId: String) {
        val current = settings.value
        val activeAccount = accounts.value.firstOrNull { it.isActive } ?: accounts.value.firstOrNull()
        val manifest = _manifestState.value as? ManifestUiState.Success
        val summary = manifest?.versions?.firstOrNull { it.id == versionId }
        if (summary == null) {
            showToast("Connect to internet to repair $versionId from Mojang.", isError = true)
            return
        }
        lush.installManager.startOrRepair(
            summary,
            current.selectedLoader,
            current,
            activeAccount?.username ?: "LoomingPlayer",
            activeAccount?.uuid ?: UUID.randomUUID().toString()
        )
    }

    fun pauseInstall() = lush.installManager.pauseInstall()
    fun cancelInstall() = lush.installManager.cancelInstall()
    fun dismissInstallDialog() = lush.installManager.dismissOverlay()
    fun resumeInstall() {
        val activeAccount = accounts.value.firstOrNull { it.isActive }
        lush.installManager.resumeOrRetry(activeAccount?.uuid ?: UUID.randomUUID().toString())
    }

    fun deleteInstalledVersion(v: InstalledVersionEntity) {
        lush.installManager.deleteVersionFiles(v)
        showToast("Removed Minecraft ${v.versionId} files.")
    }

    // Accounts
    fun createOfflineAccount(username: String) {
        viewModelScope.launch {
            lush.repository.createOfflineAccount(username)
            showToast("Offline profile '$username' activated.")
        }
    }

    fun renameOfflineAccount(account: AccountEntity, newName: String) {
        viewModelScope.launch {
            lush.repository.updateAccountUsername(account, newName)
            showToast("Renamed profile to '$newName'.")
        }
    }

    fun switchAccount(id: String) {
        viewModelScope.launch {
            lush.repository.switchAccount(id)
            lush.soundEngine.playClick()
            showToast("Active account switched.")
        }
    }

    fun deleteAccount(id: String) {
        viewModelScope.launch {
            lush.repository.deleteAccount(id)
            showToast("Account removed.")
        }
    }

    fun saveMicrosoftClientId(clientId: String) {
        viewModelScope.launch {
            val enc = if (clientId.isNotBlank()) LushCryptoManager.encrypt(clientId.trim()) else ""
            lush.preferences.update { it.copy(encryptedMicrosoftClientId = enc) }
            showToast("Microsoft Client ID stored in Android Keystore.")
        }
    }

    fun getDecryptedMicrosoftClientId(): String {
        val enc = settings.value.encryptedMicrosoftClientId
        return if (enc.isNotBlank()) LushCryptoManager.decrypt(enc).orEmpty() else ""
    }

    fun startMicrosoftDeviceLogin(clientIdInput: String) {
        msPollJob?.cancel()
        viewModelScope.launch {
            val cid = clientIdInput.ifBlank { getDecryptedMicrosoftClientId() }
            if (clientIdInput.isNotBlank()) saveMicrosoftClientId(clientIdInput)
            val result = lush.microsoftAuth.requestDeviceCode(cid)
            _msAuthState.value = result
            if (result is MicrosoftAuthResult.DeviceCodeIssued) {
                msPollJob = viewModelScope.launch {
                    val intervalMs = (result.intervalSeconds.coerceAtLeast(5)) * 1000L
                    repeat(60) {
                        delay(intervalMs)
                        val poll = lush.microsoftAuth.pollAndAuthenticate(cid, result.deviceCode)
                        if (poll is MicrosoftAuthResult.Authenticated) {
                            lush.repository.saveMicrosoftAccount(
                                username = poll.username,
                                uuid = poll.uuid,
                                accessToken = poll.accessToken,
                                refreshToken = poll.refreshToken,
                                expiresInSec = poll.expiresInSeconds,
                                hasOwnership = poll.hasOwnership,
                                capeName = poll.capeName
                            )
                            _msAuthState.value = poll
                            showToast("Signed in as ${poll.username} (Verified Java Edition).")
                            return@launch
                        } else if (poll is MicrosoftAuthResult.Error) {
                            _msAuthState.value = poll
                            return@launch
                        }
                    }
                }
            }
        }
    }

    fun clearMsAuthState() {
        msPollJob?.cancel()
        _msAuthState.value = null
    }

    // Skins & Capes
    fun importSkinFromUri(uri: Uri, name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val app = getApplication<Application>()
                val rawBytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read selected image.")
                val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    ?: error("Selected file is not a valid PNG/image.")
                if (!BuiltInSkinsAndCapes.isValidSkinDimensions(bmp)) {
                    error("Invalid skin size (${bmp.width}x${bmp.height}). Use 64x64 or 64x32 PNG.")
                }
                val skinsDir = File(app.filesDir, "skins").apply { mkdirs() }
                val file = File(skinsDir, "skin_${System.currentTimeMillis()}.png")
                file.writeBytes(rawBytes)
                val id = UUID.randomUUID().toString()
                lush.database.skinHistoryDao().upsert(
                    SkinHistoryEntity(
                        id = id,
                        name = name.ifBlank { "Custom Skin" },
                        localPath = file.absolutePath,
                        category = "Custom",
                        isSelected = true
                    )
                )
                lush.database.skinHistoryDao().select(id)
                lush.preferences.update { it.copy(selectedSkinId = id) }
                withContext(Dispatchers.Main) { showToast("Skin imported & applied (${bmp.width}x${bmp.height}).") }
            }.onFailure {
                withContext(Dispatchers.Main) { showToast("Skin error: ${it.localizedMessage}", true) }
            }
        }
    }

    fun selectSkin(id: String) {
        viewModelScope.launch {
            lush.database.skinHistoryDao().select(id)
            lush.preferences.update { it.copy(selectedSkinId = id) }
        }
    }

    fun toggleSkinFavorite(skin: SkinHistoryEntity) {
        viewModelScope.launch {
            lush.database.skinHistoryDao().setFavorite(skin.id, !skin.isFavorite)
        }
    }

    fun deleteSkin(skin: SkinHistoryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(skin.localPath).delete() }
            lush.database.skinHistoryDao().deleteById(skin.id)
            if (settings.value.selectedSkinId == skin.id) {
                lush.preferences.update { it.copy(selectedSkinId = "builtin_steve") }
            }
        }
    }

    fun importCapeFromUri(uri: Uri, name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val app = getApplication<Application>()
                val rawBytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read selected cape image.")
                val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    ?: error("Selected file is not a valid image.")
                val capesDir = File(app.filesDir, "capes").apply { mkdirs() }
                val file = File(capesDir, "cape_${System.currentTimeMillis()}.png")
                file.writeBytes(rawBytes)
                val id = UUID.randomUUID().toString()
                lush.database.capeHistoryDao().upsert(
                    CapeHistoryEntity(
                        id = id,
                        name = name.ifBlank { "Custom Cape" },
                        localPath = file.absolutePath,
                        isSelected = true
                    )
                )
                lush.database.capeHistoryDao().select(id)
                lush.preferences.update { it.copy(selectedCapeId = id, customCapePath = file.absolutePath) }
                withContext(Dispatchers.Main) { showToast("Cape imported (${bmp.width}x${bmp.height}) — local 3D preview only.") }
            }.onFailure {
                withContext(Dispatchers.Main) { showToast("Cape error: ${it.localizedMessage}", true) }
            }
        }
    }

    fun toggleCapeFavorite(cape: CapeHistoryEntity) {
        viewModelScope.launch {
            lush.database.capeHistoryDao().setFavorite(cape.id, !cape.isFavorite)
        }
    }

    fun deleteCape(cape: CapeHistoryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(cape.localPath).delete() }
            lush.database.capeHistoryDao().deleteById(cape.id)
            if (settings.value.selectedCapeId == cape.id) {
                lush.preferences.update { it.copy(selectedCapeId = "builtin_sakura", customCapePath = "") }
            }
        }
    }

    fun importCustomCursorFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val app = getApplication<Application>()
                val rawBytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read cursor PNG.")
                val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    ?: error("Selected file is not a valid image.")
                val dir = File(app.filesDir, "cursors").apply { mkdirs() }
                val file = File(dir, "cursor_${System.currentTimeMillis()}.png")
                file.writeBytes(rawBytes)
                lush.preferences.update { it.copy(customCursorPath = file.absolutePath, cursorStyle = "CUSTOM") }
                withContext(Dispatchers.Main) { showToast("Custom cursor loaded (${bmp.width}x${bmp.height}).") }
            }.onFailure {
                withContext(Dispatchers.Main) { showToast("Cursor error: ${it.localizedMessage}", true) }
            }
        }
    }

    // Modrinth Explore
    fun setExploreSource(source: String) {
        _modExplore.update { it.copy(source = source) }
    }

    fun setExploreCategory(category: String) {
        _modExplore.update { it.copy(category = category, selectedProject = null, projectVersions = emptyList()) }
        searchModrinth()
    }

    fun setExploreQuery(query: String) {
        _modExplore.update { it.copy(query = query) }
    }

    fun saveCurseForgeKey(key: String) {
        viewModelScope.launch {
            val enc = if (key.isNotBlank()) LushCryptoManager.encrypt(key.trim()) else ""
            lush.preferences.update { it.copy(encryptedCurseForgeApiKey = enc) }
            showToast("CurseForge API key encrypted & saved.")
        }
    }

    fun searchModrinth(overrideQuery: String? = null) {
        val state = _modExplore.value
        val q = overrideQuery ?: state.query
        viewModelScope.launch {
            _modExplore.update { it.copy(isLoading = true, error = null) }
            val facet = "[[\"project_type:${state.category}\"]]"
            runCatching {
                lush.modrinthApi.searchProjects(query = q.trim(), facets = facet, index = "downloads", limit = 24)
            }.onSuccess { resp ->
                _modExplore.update { it.copy(isLoading = false, results = resp.hits) }
            }.onFailure { ex ->
                _modExplore.update {
                    it.copy(isLoading = false, error = ex.localizedMessage ?: "Unable to reach Modrinth API.")
                }
            }
        }
    }

    fun openModProject(hit: ModrinthProjectHit) {
        _modExplore.update { it.copy(selectedProject = hit, versionsLoading = true, projectVersions = emptyList()) }
        viewModelScope.launch {
            runCatching {
                lush.modrinthApi.getProjectVersions(hit.projectId)
            }.onSuccess { versions ->
                _modExplore.update { it.copy(versionsLoading = false, projectVersions = versions.take(20)) }
            }.onFailure {
                _modExplore.update { it.copy(versionsLoading = false) }
            }
        }
    }

    fun closeModProject() {
        _modExplore.update { it.copy(selectedProject = null, projectVersions = emptyList()) }
    }

    fun installModrinthVersion(
        project: ModrinthProjectHit,
        version: ModrinthVersion,
        targetGameVersion: String? = null,
        targetLoader: String? = null
    ) {
        val primaryFile = version.files.firstOrNull { it.primary } ?: version.files.firstOrNull()
        if (primaryFile == null) {
            showToast("No downloadable file found for this version.", isError = true)
            return
        }
        val gv = targetGameVersion?.ifBlank { null } ?: version.gameVersions.firstOrNull() ?: settings.value.selectedVersionId
        val ld = targetLoader?.ifBlank { null }?.uppercase() ?: version.loaders.firstOrNull()?.uppercase() ?: settings.value.selectedLoader
        lush.downloadManager.enqueueContentDownload(
            projectId = project.projectId,
            title = project.title,
            author = project.author,
            contentType = project.projectType.uppercase(),
            versionNumber = version.versionNumber,
            gameVersion = gv,
            loader = ld,
            fileName = primaryFile.filename,
            downloadUrl = primaryFile.url,
            expectedSize = primaryFile.size,
            expectedSha1 = primaryFile.hashes["sha1"],
            iconUrl = project.iconUrl
        )
        showToast("Installing ${project.title} → Minecraft $gv ($ld)…")
    }

    fun toggleInstalledContent(item: InstalledContentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(item.filePath)
            val nextEnabled = !item.isEnabled
            val newName = if (nextEnabled) item.fileName.removeSuffix(".disabled") else "${item.fileName}.disabled"
            val newFile = File(file.parentFile, newName)
            if (file.exists()) file.renameTo(newFile)
            lush.database.installedContentDao().updateToggle(item.id, nextEnabled, newFile.absolutePath, newName)
        }
    }

    fun deleteInstalledContent(item: InstalledContentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(item.filePath).delete() }
            lush.database.installedContentDao().deleteById(item.id)
            withContext(Dispatchers.Main) { showToast("Deleted ${item.title}.") }
        }
    }

    fun toggleFavoriteProject(hit: ModrinthProjectHit, currentlyFav: Boolean) {
        viewModelScope.launch {
            if (currentlyFav) {
                lush.database.favoriteProjectDao().deleteById(hit.projectId)
            } else {
                lush.database.favoriteProjectDao().upsert(
                    FavoriteProjectEntity(
                        projectId = hit.projectId,
                        title = hit.title,
                        author = hit.author,
                        contentType = hit.projectType.uppercase(),
                        source = "MODRINTH",
                        iconUrl = hit.iconUrl,
                        description = hit.description
                    )
                )
            }
        }
    }

    // Servers
    fun addOrUpdateServer(id: String?, name: String, address: String, port: Int, favorite: Boolean) {
        viewModelScope.launch {
            val srv = ServerEntity(
                id = id ?: UUID.randomUUID().toString(),
                name = name.trim().ifBlank { address.trim() },
                address = address.trim(),
                port = port.coerceIn(1, 65535),
                isFavorite = favorite
            )
            lush.database.serverDao().upsert(srv)
            pingServer(srv)
        }
    }

    fun deleteServer(id: String) {
        viewModelScope.launch { lush.database.serverDao().deleteById(id) }
    }

    fun pingServer(server: ServerEntity) {
        viewModelScope.launch {
            _pingingServerIds.update { it + server.id }
            val result = MinecraftServerPing.ping(server.address, server.port)
            lush.database.serverDao().updatePing(
                id = server.id,
                pingMs = result.latencyMs,
                online = result.online,
                players = result.playersText,
                version = result.versionName,
                motd = result.motd ?: result.error
            )
            _pingingServerIds.update { it - server.id }
        }
    }

    fun pingAllServers() {
        servers.value.forEach { pingServer(it) }
    }

    // Layouts (Touch Controls & HUD)
    fun saveTouchLayout(name: String, category: String, payload: TouchLayoutPayload, id: String? = null) {
        viewModelScope.launch {
            val layoutId = id ?: "touch_${UUID.randomUUID()}"
            val json = lush.layoutSerializer.encodeTouch(payload.copy(layoutName = name))
            lush.database.controlLayoutDao().upsert(
                ControlLayoutEntity(
                    id = layoutId,
                    name = name.ifBlank { "Custom Touch" },
                    creator = accounts.value.firstOrNull { it.isActive }?.username ?: "LoomingLush",
                    category = category,
                    layoutType = "TOUCH",
                    jsonPayload = json,
                    isActive = true
                )
            )
            lush.database.controlLayoutDao().setActive(layoutId, "TOUCH")
            showToast("Saved touch layout '$name'.")
        }
    }

    fun saveHudLayout(name: String, payload: HudLayoutPayload, id: String? = null) {
        viewModelScope.launch {
            val layoutId = id ?: "hud_${UUID.randomUUID()}"
            val json = lush.layoutSerializer.encodeHud(payload.copy(layoutName = name))
            lush.database.controlLayoutDao().upsert(
                ControlLayoutEntity(
                    id = layoutId,
                    name = name.ifBlank { "Custom HUD" },
                    creator = accounts.value.firstOrNull { it.isActive }?.username ?: "LoomingLush",
                    category = "HUD",
                    layoutType = "HUD",
                    jsonPayload = json,
                    isActive = true
                )
            )
            lush.database.controlLayoutDao().setActive(layoutId, "HUD")
            showToast("Saved HUD layout '$name'.")
        }
    }

    fun activateLayout(layout: ControlLayoutEntity) {
        viewModelScope.launch {
            lush.database.controlLayoutDao().setActive(layout.id, layout.layoutType)
            showToast("Activated '${layout.name}'.")
        }
    }

    fun toggleFavoriteLayout(layout: ControlLayoutEntity) {
        viewModelScope.launch {
            lush.database.controlLayoutDao().upsert(layout.copy(isFavorite = !layout.isFavorite))
        }
    }

    fun deleteLayout(id: String) {
        viewModelScope.launch { lush.database.controlLayoutDao().deleteById(id) }
    }

    fun importTouchLayoutJson(json: String): Boolean {
        val result = lush.layoutSerializer.decodeTouch(json)
        return result.fold(
            onSuccess = { payload ->
                saveTouchLayout(payload.layoutName, "Imported", payload)
                true
            },
            onFailure = { ex ->
                showToast("Rejected unsafe/invalid layout: ${ex.localizedMessage}", true)
                false
            }
        )
    }

    fun decodeTouch(json: String): TouchLayoutPayload? = lush.layoutSerializer.decodeTouch(json).getOrNull()
    fun decodeHud(json: String): HudLayoutPayload? = lush.layoutSerializer.decodeHud(json).getOrNull()
    fun encodeTouch(payload: TouchLayoutPayload): String = lush.layoutSerializer.encodeTouch(payload)
    fun encodeHud(payload: HudLayoutPayload): String = lush.layoutSerializer.encodeHud(payload)

    // Downloads & Cache
    fun cancelDownloadTask(id: String) = lush.downloadManager.cancelTask(id)
    fun clearFinishedDownloads() = lush.downloadManager.clearFinished()
    fun clearDownloadHistory() {
        viewModelScope.launch { lush.database.downloadHistoryDao().clearAll() }
    }

    fun clearAppCache() {
        viewModelScope.launch(Dispatchers.IO) {
            getApplication<Application>().cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            refreshTelemetry()
            withContext(Dispatchers.Main) { showToast("Temporary cache cleared.") }
        }
    }
}
