package com.example

import android.app.Application
import com.example.data.local.LushDatabase
import com.example.data.local.LushPreferences
import com.example.data.remote.MicrosoftAuthService
import com.example.data.remote.ModrinthApiService
import com.example.data.remote.MojangApiService
import com.example.data.repository.LushRepository
import com.example.domain.DownloadQueueManager
import com.example.domain.LayoutSerializer
import com.example.domain.LushSoundEngine
import com.example.domain.MinecraftInstallManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class LushApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: LushDatabase
        private set
    lateinit var preferences: LushPreferences
        private set
    lateinit var moshi: Moshi
        private set
    lateinit var okHttpClient: OkHttpClient
        private set
    lateinit var mojangApi: MojangApiService
        private set
    lateinit var modrinthApi: ModrinthApiService
        private set
    lateinit var microsoftAuth: MicrosoftAuthService
        private set
    lateinit var layoutSerializer: LayoutSerializer
        private set
    lateinit var soundEngine: LushSoundEngine
        private set
    lateinit var repository: LushRepository
        private set
    lateinit var installManager: MinecraftInstallManager
        private set
    lateinit var downloadManager: DownloadQueueManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = LushDatabase.getInstance(this)
        preferences = LushPreferences(this)
        moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        okHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "LushLauncher/1.0 (Android; LoomingLush)")
                    .build()
                chain.proceed(req)
            }
            .build()

        mojangApi = MojangApiService.create(okHttpClient, moshi)
        modrinthApi = ModrinthApiService.create(okHttpClient, moshi)
        microsoftAuth = MicrosoftAuthService(okHttpClient)
        layoutSerializer = LayoutSerializer(moshi)
        soundEngine = LushSoundEngine()
        repository = LushRepository(
            accountDao = database.accountDao(),
            serverDao = database.serverDao(),
            layoutDao = database.controlLayoutDao(),
            layoutSerializer = layoutSerializer
        )
        installManager = MinecraftInstallManager(
            context = this,
            okHttpClient = okHttpClient,
            mojangApi = mojangApi,
            versionDao = database.installedVersionDao(),
            historyDao = database.downloadHistoryDao(),
            soundEngine = soundEngine
        )
        downloadManager = DownloadQueueManager(
            context = this,
            okHttpClient = okHttpClient,
            contentDao = database.installedContentDao(),
            historyDao = database.downloadHistoryDao(),
            soundEngine = soundEngine
        )

        appScope.launch {
            val acc = database.accountDao().observeAll().first()
            val srv = database.serverDao().observeAll().first()
            val lay = database.controlLayoutDao().observeAll().first()
            repository.seedInitialDataIfEmpty(
                hasAccounts = acc.isNotEmpty(),
                hasServers = srv.isNotEmpty(),
                hasLayouts = lay.isNotEmpty()
            )
            preferences.settingsFlow.collect { s ->
                soundEngine.updateSettings(s)
            }
        }
    }
}
