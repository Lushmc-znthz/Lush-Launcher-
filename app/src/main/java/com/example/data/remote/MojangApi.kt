package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Url

@JsonClass(generateAdapter = true)
data class MojangManifestResponse(
    val latest: MojangLatestVersions,
    val versions: List<MojangVersionSummary>
)

@JsonClass(generateAdapter = true)
data class MojangLatestVersions(
    val release: String,
    val snapshot: String
)

@JsonClass(generateAdapter = true)
data class MojangVersionSummary(
    val id: String,
    val type: String,
    val url: String,
    val time: String,
    val releaseTime: String,
    val sha1: String = ""
)

@JsonClass(generateAdapter = true)
data class MojangVersionDetail(
    val id: String,
    val type: String,
    val mainClass: String? = null,
    val javaVersion: MojangJavaVersion? = null,
    val downloads: MojangDownloads? = null,
    val assetIndex: MojangAssetIndex? = null,
    val libraries: List<MojangLibrary> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MojangJavaVersion(
    val component: String = "java-runtime-delta",
    val majorVersion: Int = 21
)

@JsonClass(generateAdapter = true)
data class MojangDownloads(
    val client: MojangDownloadArtifact? = null
)

@JsonClass(generateAdapter = true)
data class MojangDownloadArtifact(
    val sha1: String = "",
    val size: Long = 0L,
    val url: String = "",
    val path: String? = null
)

@JsonClass(generateAdapter = true)
data class MojangAssetIndex(
    val id: String = "",
    val sha1: String = "",
    val size: Long = 0L,
    val totalSize: Long = 0L,
    val url: String = ""
)

@JsonClass(generateAdapter = true)
data class MojangLibrary(
    val name: String = "",
    val downloads: MojangLibraryDownloads? = null
)

@JsonClass(generateAdapter = true)
data class MojangLibraryDownloads(
    val artifact: MojangDownloadArtifact? = null
)

@JsonClass(generateAdapter = true)
data class FabricLoaderVersion(
    val loader: FabricLoaderMeta
)

@JsonClass(generateAdapter = true)
data class FabricLoaderMeta(
    val version: String,
    val stable: Boolean = false
)

interface MojangApiService {
    @GET("mc/game/version_manifest_v2.json")
    suspend fun getVersionManifest(): MojangManifestResponse

    @GET
    suspend fun getVersionDetail(@Url url: String): MojangVersionDetail

    @GET
    suspend fun getFabricLoadersForGame(@Url url: String): List<FabricLoaderVersion>

    companion object {
        private const val BASE_URL = "https://launchermeta.mojang.com/"

        fun create(okHttpClient: OkHttpClient, moshi: com.squareup.moshi.Moshi): MojangApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(MojangApiService::class.java)
        }
    }
}
