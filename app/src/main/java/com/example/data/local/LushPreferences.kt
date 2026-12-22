package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lushDataStore: DataStore<Preferences> by preferencesDataStore(name = "lush_settings")

data class LushSettings(
    val selectedVersionId: String = "1.21.4",
    val selectedLoader: String = "FABRIC",
    val ramAllocationMb: Int = 2048,
    val renderDistance: Int = 10,
    val simulationDistance: Int = 8,
    val fpsLimit: Int = 90,
    val vsyncEnabled: Boolean = false,
    val resolutionScale: Float = 0.85f,
    val particleMode: String = "Decreased",
    val entityDistancePct: Int = 100,
    val mipmapLevel: Int = 2,
    val performanceProfile: String = "BALANCED",
    val selectedRenderer: String = "AUTO", // AUTO, GL4ES, ANGLE, ZINK
    val customJvmArgs: String = "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:MaxGCPauseMillis=50",
    // Theme & Transparent Glass Studio (clean PC-client minimal defaults)
    val themeId: String = "sakura_blue",
    val cardOpacity: Float = 0.46f,
    val cornerRadiusDp: Float = 6f,
    val uiScale: Float = 0.94f,
    // Minecraft Background System
    val backgroundSceneId: String = "cherry_blossom_world",
    val backgroundBrightness: Float = 1.0f,
    val backgroundBlur: Float = 0f,
    val backgroundOpacity: Float = 1.0f,
    val backgroundPosition: String = "CENTER", // CENTER, TOP, BOTTOM
    val backgroundAnimEnabled: Boolean = true,
    val customWallpaperUri: String = "",
    // Skin & Cape Selection (default authentic Steve)
    val selectedSkinId: String = "builtin_steve",
    val selectedSkinModel: String = "CLASSIC", // CLASSIC or SLIM
    val selectedCapeId: String = "none",
    val customCapePath: String = "",
    // Virtual Mouse System
    val virtualMouseEnabled: Boolean = true,
    val cursorStyle: String = "CYAN_GAMING",
    val cursorSize: Float = 24f,
    val cursorOpacity: Float = 0.95f,
    val cursorSpeed: Float = 1.0f,
    val customCursorPath: String = "",
    // Animation Studio
    val startupIntroStyle: String = "SAKURA_BURST",
    val particlesEnabled: Boolean = true,
    val sakuraPetalsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val animationQuality: Int = 1,
    val pageTransitionsEnabled: Boolean = true,
    // Sound Studio
    val masterMute: Boolean = false,
    val masterVolume: Float = 0.72f,
    val startupSoundEnabled: Boolean = true,
    val uiClickSoundEnabled: Boolean = true,
    val navSoundEnabled: Boolean = true,
    val downloadCompleteSoundEnabled: Boolean = true,
    val launchSoundEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    // Optional keys (Android Keystore encrypted)
    val encryptedMicrosoftClientId: String = "",
    val encryptedCurseForgeApiKey: String = "",
    // Recorder defaults
    val recordResolution: String = "1080p",
    val recordFps: Int = 60,
    val recordAudioMode: String = "NO_AUDIO",
    val recordBitrateMbps: Int = 8,
    val recordQualityMode: String = "BALANCED", // LOW_IMPACT, BALANCED, HIGH
    val recordWatermark: Boolean = true,
    val floatingRecordButton: Boolean = false,
    // Client Settings
    val language: String = "English",
    val showSnapshots: Boolean = false,
    val lowEndMode: Boolean = false,
    val keepAppLogVerbose: Boolean = false,
    val gameDirectoryLabel: String = "App Managed (Internal)"
)

class LushPreferences(private val context: Context) {
    private object Keys {
        val SELECTED_VERSION = stringPreferencesKey("selected_version")
        val SELECTED_LOADER = stringPreferencesKey("selected_loader")
        val RAM_MB = intPreferencesKey("ram_mb")
        val RENDER_DIST = intPreferencesKey("render_dist")
        val SIM_DIST = intPreferencesKey("sim_dist")
        val FPS_LIMIT = intPreferencesKey("fps_limit")
        val VSYNC = booleanPreferencesKey("vsync")
        val RES_SCALE = floatPreferencesKey("res_scale")
        val PARTICLE_MODE = stringPreferencesKey("particle_mode")
        val ENTITY_DIST = intPreferencesKey("entity_dist")
        val MIPMAP = intPreferencesKey("mipmap")
        val PERF_PROFILE = stringPreferencesKey("perf_profile")
        val SELECTED_RENDERER = stringPreferencesKey("selected_renderer")
        val JVM_ARGS = stringPreferencesKey("jvm_args")

        val THEME_ID = stringPreferencesKey("theme_id")
        val CARD_OPACITY = floatPreferencesKey("card_opacity")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius")
        val UI_SCALE = floatPreferencesKey("ui_scale")

        val BG_SCENE_ID = stringPreferencesKey("bg_scene_id")
        val BG_BRIGHTNESS = floatPreferencesKey("bg_brightness")
        val BG_BLUR = floatPreferencesKey("bg_blur")
        val BG_OPACITY = floatPreferencesKey("bg_opacity")
        val BG_POS = stringPreferencesKey("bg_pos")
        val BG_ANIM = booleanPreferencesKey("bg_anim")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")

        val SKIN_ID = stringPreferencesKey("selected_skin_id")
        val SKIN_MODEL = stringPreferencesKey("selected_skin_model")
        val CAPE_ID = stringPreferencesKey("selected_cape_id")
        val CUSTOM_CAPE_PATH = stringPreferencesKey("custom_cape_path")

        val MOUSE_ON = booleanPreferencesKey("virtual_mouse_on")
        val CURSOR_STYLE = stringPreferencesKey("cursor_style")
        val CURSOR_SIZE = floatPreferencesKey("cursor_size")
        val CURSOR_OPACITY = floatPreferencesKey("cursor_opacity")
        val CURSOR_SPEED = floatPreferencesKey("cursor_speed")
        val CUSTOM_CURSOR_PATH = stringPreferencesKey("custom_cursor_path")

        val INTRO_STYLE = stringPreferencesKey("intro_style")
        val PARTICLES_ON = booleanPreferencesKey("particles_on")
        val SAKURA_ON = booleanPreferencesKey("sakura_on")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val ANIM_QUALITY = intPreferencesKey("anim_quality")
        val PAGE_TRANS = booleanPreferencesKey("page_trans")

        val MASTER_MUTE = booleanPreferencesKey("master_mute")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val SOUND_STARTUP = booleanPreferencesKey("sound_startup")
        val SOUND_CLICK = booleanPreferencesKey("sound_click")
        val SOUND_NAV = booleanPreferencesKey("sound_nav")
        val SOUND_DONE = booleanPreferencesKey("sound_done")
        val SOUND_LAUNCH = booleanPreferencesKey("sound_launch")
        val NOTIF_ON = booleanPreferencesKey("notif_on")

        val MS_CLIENT_ID = stringPreferencesKey("ms_client_id_enc")
        val CF_API_KEY = stringPreferencesKey("cf_api_key_enc")

        val REC_RES = stringPreferencesKey("rec_res")
        val REC_FPS = intPreferencesKey("rec_fps")
        val REC_AUDIO = stringPreferencesKey("rec_audio")
        val REC_BITRATE = intPreferencesKey("rec_bitrate")
        val REC_QUALITY = stringPreferencesKey("rec_quality")
        val REC_WATERMARK = booleanPreferencesKey("rec_watermark")
        val REC_FLOAT = booleanPreferencesKey("rec_float")

        val LANGUAGE = stringPreferencesKey("language")
        val SHOW_SNAPSHOTS = booleanPreferencesKey("show_snapshots")
        val LOW_END_MODE = booleanPreferencesKey("low_end_mode")
        val VERBOSE_LOGS = booleanPreferencesKey("verbose_logs")
    }

    private fun decode(p: Preferences): LushSettings = LushSettings(
        selectedVersionId = p[Keys.SELECTED_VERSION] ?: "1.21.4",
        selectedLoader = p[Keys.SELECTED_LOADER] ?: "FABRIC",
        ramAllocationMb = p[Keys.RAM_MB] ?: 2048,
        renderDistance = p[Keys.RENDER_DIST] ?: 10,
        simulationDistance = p[Keys.SIM_DIST] ?: 8,
        fpsLimit = p[Keys.FPS_LIMIT] ?: 90,
        vsyncEnabled = p[Keys.VSYNC] ?: false,
        resolutionScale = p[Keys.RES_SCALE] ?: 0.85f,
        particleMode = p[Keys.PARTICLE_MODE] ?: "Decreased",
        entityDistancePct = p[Keys.ENTITY_DIST] ?: 100,
        mipmapLevel = p[Keys.MIPMAP] ?: 2,
        performanceProfile = p[Keys.PERF_PROFILE] ?: "BALANCED",
        selectedRenderer = p[Keys.SELECTED_RENDERER] ?: "AUTO",
        customJvmArgs = p[Keys.JVM_ARGS] ?: "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:MaxGCPauseMillis=50",
        themeId = p[Keys.THEME_ID] ?: "sakura_blue",
        cardOpacity = p[Keys.CARD_OPACITY] ?: 0.56f,
        cornerRadiusDp = p[Keys.CORNER_RADIUS] ?: 10f,
        uiScale = p[Keys.UI_SCALE] ?: 0.96f,
        backgroundSceneId = p[Keys.BG_SCENE_ID] ?: "cherry_blossom_world",
        backgroundBrightness = p[Keys.BG_BRIGHTNESS] ?: 0.92f,
        backgroundBlur = p[Keys.BG_BLUR] ?: 0f,
        backgroundOpacity = p[Keys.BG_OPACITY] ?: 1.0f,
        backgroundPosition = p[Keys.BG_POS] ?: "CENTER",
        backgroundAnimEnabled = p[Keys.BG_ANIM] ?: true,
        customWallpaperUri = p[Keys.WALLPAPER_URI] ?: "",
        selectedSkinId = p[Keys.SKIN_ID] ?: "builtin_sakura_knight",
        selectedSkinModel = p[Keys.SKIN_MODEL] ?: "CLASSIC",
        selectedCapeId = p[Keys.CAPE_ID] ?: "builtin_sakura",
        customCapePath = p[Keys.CUSTOM_CAPE_PATH] ?: "",
        virtualMouseEnabled = p[Keys.MOUSE_ON] ?: true,
        cursorStyle = p[Keys.CURSOR_STYLE] ?: "CYAN_GAMING",
        cursorSize = p[Keys.CURSOR_SIZE] ?: 24f,
        cursorOpacity = p[Keys.CURSOR_OPACITY] ?: 0.95f,
        cursorSpeed = p[Keys.CURSOR_SPEED] ?: 1.0f,
        customCursorPath = p[Keys.CUSTOM_CURSOR_PATH] ?: "",
        startupIntroStyle = p[Keys.INTRO_STYLE] ?: "SAKURA_BURST",
        particlesEnabled = p[Keys.PARTICLES_ON] ?: true,
        sakuraPetalsEnabled = p[Keys.SAKURA_ON] ?: true,
        reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
        animationQuality = p[Keys.ANIM_QUALITY] ?: 1,
        pageTransitionsEnabled = p[Keys.PAGE_TRANS] ?: true,
        masterMute = p[Keys.MASTER_MUTE] ?: false,
        masterVolume = p[Keys.MASTER_VOLUME] ?: 0.72f,
        startupSoundEnabled = p[Keys.SOUND_STARTUP] ?: true,
        uiClickSoundEnabled = p[Keys.SOUND_CLICK] ?: true,
        navSoundEnabled = p[Keys.SOUND_NAV] ?: true,
        downloadCompleteSoundEnabled = p[Keys.SOUND_DONE] ?: true,
        launchSoundEnabled = p[Keys.SOUND_LAUNCH] ?: true,
        notificationsEnabled = p[Keys.NOTIF_ON] ?: true,
        encryptedMicrosoftClientId = p[Keys.MS_CLIENT_ID] ?: "",
        encryptedCurseForgeApiKey = p[Keys.CF_API_KEY] ?: "",
        recordResolution = p[Keys.REC_RES] ?: "1080p",
        recordFps = p[Keys.REC_FPS] ?: 60,
        recordAudioMode = p[Keys.REC_AUDIO] ?: "NO_AUDIO",
        recordBitrateMbps = p[Keys.REC_BITRATE] ?: 8,
        recordQualityMode = p[Keys.REC_QUALITY] ?: "BALANCED",
        recordWatermark = p[Keys.REC_WATERMARK] ?: true,
        floatingRecordButton = p[Keys.REC_FLOAT] ?: false,
        language = p[Keys.LANGUAGE] ?: "English",
        showSnapshots = p[Keys.SHOW_SNAPSHOTS] ?: false,
        lowEndMode = p[Keys.LOW_END_MODE] ?: false,
        keepAppLogVerbose = p[Keys.VERBOSE_LOGS] ?: false
    )

    val settingsFlow: Flow<LushSettings> = context.lushDataStore.data.map { decode(it) }

    suspend fun update(transform: (LushSettings) -> LushSettings) {
        context.lushDataStore.edit { p ->
            val next = transform(decode(p))
            p[Keys.SELECTED_VERSION] = next.selectedVersionId
            p[Keys.SELECTED_LOADER] = next.selectedLoader
            p[Keys.RAM_MB] = next.ramAllocationMb
            p[Keys.RENDER_DIST] = next.renderDistance
            p[Keys.SIM_DIST] = next.simulationDistance
            p[Keys.FPS_LIMIT] = next.fpsLimit
            p[Keys.VSYNC] = next.vsyncEnabled
            p[Keys.RES_SCALE] = next.resolutionScale
            p[Keys.PARTICLE_MODE] = next.particleMode
            p[Keys.ENTITY_DIST] = next.entityDistancePct
            p[Keys.MIPMAP] = next.mipmapLevel
            p[Keys.PERF_PROFILE] = next.performanceProfile
            p[Keys.SELECTED_RENDERER] = next.selectedRenderer
            p[Keys.JVM_ARGS] = next.customJvmArgs
            p[Keys.THEME_ID] = next.themeId
            p[Keys.CARD_OPACITY] = next.cardOpacity
            p[Keys.CORNER_RADIUS] = next.cornerRadiusDp
            p[Keys.UI_SCALE] = next.uiScale
            p[Keys.BG_SCENE_ID] = next.backgroundSceneId
            p[Keys.BG_BRIGHTNESS] = next.backgroundBrightness
            p[Keys.BG_BLUR] = next.backgroundBlur
            p[Keys.BG_OPACITY] = next.backgroundOpacity
            p[Keys.BG_POS] = next.backgroundPosition
            p[Keys.BG_ANIM] = next.backgroundAnimEnabled
            p[Keys.WALLPAPER_URI] = next.customWallpaperUri
            p[Keys.SKIN_ID] = next.selectedSkinId
            p[Keys.SKIN_MODEL] = next.selectedSkinModel
            p[Keys.CAPE_ID] = next.selectedCapeId
            p[Keys.CUSTOM_CAPE_PATH] = next.customCapePath
            p[Keys.MOUSE_ON] = next.virtualMouseEnabled
            p[Keys.CURSOR_STYLE] = next.cursorStyle
            p[Keys.CURSOR_SIZE] = next.cursorSize
            p[Keys.CURSOR_OPACITY] = next.cursorOpacity
            p[Keys.CURSOR_SPEED] = next.cursorSpeed
            p[Keys.CUSTOM_CURSOR_PATH] = next.customCursorPath
            p[Keys.INTRO_STYLE] = next.startupIntroStyle
            p[Keys.PARTICLES_ON] = next.particlesEnabled
            p[Keys.SAKURA_ON] = next.sakuraPetalsEnabled
            p[Keys.REDUCED_MOTION] = next.reducedMotion
            p[Keys.ANIM_QUALITY] = next.animationQuality
            p[Keys.PAGE_TRANS] = next.pageTransitionsEnabled
            p[Keys.MASTER_MUTE] = next.masterMute
            p[Keys.MASTER_VOLUME] = next.masterVolume
            p[Keys.SOUND_STARTUP] = next.startupSoundEnabled
            p[Keys.SOUND_CLICK] = next.uiClickSoundEnabled
            p[Keys.SOUND_NAV] = next.navSoundEnabled
            p[Keys.SOUND_DONE] = next.downloadCompleteSoundEnabled
            p[Keys.SOUND_LAUNCH] = next.launchSoundEnabled
            p[Keys.NOTIF_ON] = next.notificationsEnabled
            p[Keys.MS_CLIENT_ID] = next.encryptedMicrosoftClientId
            p[Keys.CF_API_KEY] = next.encryptedCurseForgeApiKey
            p[Keys.REC_RES] = next.recordResolution
            p[Keys.REC_FPS] = next.recordFps
            p[Keys.REC_AUDIO] = next.recordAudioMode
            p[Keys.REC_BITRATE] = next.recordBitrateMbps
            p[Keys.REC_QUALITY] = next.recordQualityMode
            p[Keys.REC_WATERMARK] = next.recordWatermark
            p[Keys.REC_FLOAT] = next.floatingRecordButton
            p[Keys.LANGUAGE] = next.language
            p[Keys.SHOW_SNAPSHOTS] = next.showSnapshots
            p[Keys.LOW_END_MODE] = next.lowEndMode
            p[Keys.VERBOSE_LOGS] = next.keepAppLogVerbose
        }
    }

    suspend fun resetAll() {
        context.lushDataStore.edit { it.clear() }
    }
}
