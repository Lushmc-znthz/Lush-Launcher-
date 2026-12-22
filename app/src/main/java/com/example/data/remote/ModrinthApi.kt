package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class ModrinthSearchResponse(
    val hits: List<ModrinthProjectHit> = emptyList(),
    val offset: Int = 0,
    val limit: Int = 20,
    @Json(name = "total_hits") val totalHits: Int = 0
)

@JsonClass(generateAdapter = true)
data class ModrinthProjectHit(
    @Json(name = "project_id") val projectId: String,
    @Json(name = "project_type") val projectType: String = "mod",
    val slug: String = "",
    val title: String,
    val description: String = "",
    val author: String = "Unknown",
    val downloads: Long = 0L,
    val follows: Long = 0L,
    @Json(name = "icon_url") val iconUrl: String? = null,
    val categories: List<String> = emptyList(),
    val versions: List<String> = emptyList(),
    val license: String? = null,
    @Json(name = "latest_version") val latestVersion: String? = null
)

@JsonClass(generateAdapter = true)
data class ModrinthVersion(
    val id: String,
    @Json(name = "project_id") val projectId: String,
    val name: String,
    @Json(name = "version_number") val versionNumber: String,
    @Json(name = "game_versions") val gameVersions: List<String> = emptyList(),
    val loaders: List<String> = emptyList(),
    val files: List<ModrinthFile> = emptyList(),
    val dependencies: List<ModrinthDependency> = emptyList(),
    @Json(name = "version_type") val versionType: String = "release",
    @Json(name = "date_published") val datePublished: String = ""
)

@JsonClass(generateAdapter = true)
data class ModrinthFile(
    val url: String,
    val filename: String,
    val primary: Boolean = false,
    val size: Long = 0L,
    val hashes: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class ModrinthDependency(
    @Json(name = "project_id") val projectId: String? = null,
    @Json(name = "dependency_type") val dependencyType: String = "required"
)

interface ModrinthApiService {
    @GET("search")
    suspend fun searchProjects(
        @Query("query") query: String = "",
        @Query("facets") facets: String? = null,
        @Query("index") index: String = "downloads",
        @Query("limit") limit: Int = 24,
        @Query("offset") offset: Int = 0
    ): ModrinthSearchResponse

    @GET("project/{id}/version")
    suspend fun getProjectVersions(
        @Path("id") projectId: String,
        @Query("loaders") loaders: String? = null,
        @Query("game_versions") gameVersions: String? = null
    ): List<ModrinthVersion>

    companion object {
        private const val BASE_URL = "https://api.modrinth.com/v2/"

        fun create(okHttpClient: OkHttpClient, moshi: Moshi): ModrinthApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(ModrinthApiService::class.java)
        }
    }
}
