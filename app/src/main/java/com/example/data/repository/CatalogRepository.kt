package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.cms.CatalogParser
import com.example.data.local.CustomCmsDao
import com.example.data.local.CustomCmsRecordEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.FavoritesDao
import com.example.data.local.WatchProgressDao
import com.example.data.local.WatchProgressEntity
import com.example.model.AudioTrackConfig
import com.example.model.CatalogManifest
import com.example.model.ContentStatus
import com.example.model.Episode
import com.example.model.EpisodeMediaOverride
import com.example.model.Series
import com.example.model.SubtitleTrackConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

sealed interface CatalogLoadState {
    data object Loading : CatalogLoadState
    data class Ready(
        val series: List<Series>,
        val environmentLabel: String,
        val isFromRemoteCms: Boolean,
        val warningMessage: String? = null
    ) : CatalogLoadState

    data class Error(val message: String) : CatalogLoadState
}

class CatalogRepository(
    private val context: Context,
    private val favoritesDao: FavoritesDao,
    private val watchProgressDao: WatchProgressDao,
    private val customCmsDao: CustomCmsDao
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val baseManifestState = MutableStateFlow<CatalogManifest?>(null)
    private val loadErrorState = MutableStateFlow<String?>(null)
    private val isRemoteLoadedState = MutableStateFlow(false)
    private val warningMessageState = MutableStateFlow<String?>(null)
    private val isLoadingState = MutableStateFlow(true)

    val favoriteSeriesIds: Flow<Set<String>> = favoritesDao.observeFavorites()
        .map { list -> list.map { it.seriesId }.toSet() }

    val watchProgressList: Flow<List<WatchProgressEntity>> = watchProgressDao.observeAllProgress()

    val customRecordCount: Flow<Int> = customCmsDao.observeRecords().map { it.size }

    fun observeCatalogState(): Flow<CatalogLoadState> = combine(
        baseManifestState,
        customCmsDao.observeRecords(),
        loadErrorState,
        isLoadingState,
        isRemoteLoadedState
    ) { manifest, customRecords, errorMsg, loading, isRemote ->
        when {
            loading && manifest == null -> CatalogLoadState.Loading
            manifest == null -> CatalogLoadState.Error(errorMsg ?: "Unable to load TOON WORLD catalog.")
            else -> {
                val customSeries = mutableListOf<Series>()
                val customEpisodes = mutableListOf<Episode>()
                val overrides = mutableMapOf<String, EpisodeMediaOverride>()

                customRecords.forEach { record ->
                    when (record.recordType) {
                        "SERIES" -> CatalogParser.parseSeries(record.jsonPayload).getOrNull()?.let { customSeries.add(it) }
                        "EPISODE" -> CatalogParser.parseEpisode(record.jsonPayload).getOrNull()?.let { customEpisodes.add(it) }
                        "OVERRIDE" -> CatalogParser.parseOverride(record.jsonPayload).getOrNull()?.let { overrides[it.episodeId] = it }
                    }
                }

                val merged = CatalogParser.mergeCatalog(
                    base = manifest,
                    customSeries = customSeries,
                    customEpisodes = customEpisodes,
                    mediaOverrides = overrides
                )
                CatalogLoadState.Ready(
                    series = merged,
                    environmentLabel = manifest.environmentLabel,
                    isFromRemoteCms = isRemote,
                    warningMessage = warningMessageState.value
                )
            }
        }
    }

    suspend fun loadCatalog(remoteCmsUrl: String, offlineFriendlyMode: Boolean) {
        isLoadingState.value = true
        loadErrorState.value = null
        warningMessageState.value = null

        withContext(Dispatchers.IO) {
            // Try remote CMS endpoint if configured and not in strict offline mode
            if (remoteCmsUrl.isNotBlank() && isNetworkAvailable()) {
                val remoteResult = fetchRemoteManifest(remoteCmsUrl)
                if (remoteResult.isSuccess) {
                    baseManifestState.value = remoteResult.getOrThrow()
                    isRemoteLoadedState.value = true
                    isLoadingState.value = false
                    return@withContext
                } else {
                    warningMessageState.value =
                        "Remote CMS unreachable (${remoteResult.exceptionOrNull()?.message ?: "network error"}). Showing bundled offline catalog."
                }
            } else if (remoteCmsUrl.isNotBlank() && !isNetworkAvailable() && offlineFriendlyMode) {
                warningMessageState.value = "Offline mode active. Showing bundled catalog."
            }

            // Fallback / default: bundled JSON CMS manifest
            val localResult = loadBundledManifest()
            if (localResult.isSuccess) {
                baseManifestState.value = localResult.getOrThrow()
                isRemoteLoadedState.value = false
            } else {
                loadErrorState.value = localResult.exceptionOrNull()?.message ?: "Failed to read bundled catalog."
            }
            isLoadingState.value = false
        }
    }

    private fun loadBundledManifest(): Result<CatalogManifest> = runCatching {
        val raw = context.assets.open("toon_world_catalog.json").bufferedReader().use { it.readText() }
        CatalogParser.parseManifest(raw).getOrThrow()
    }

    private fun fetchRemoteManifest(url: String): Result<CatalogManifest> = runCatching {
        require(url.startsWith("https://", ignoreCase = true)) {
            "CMS URL must use HTTPS for Amazon Appstore and Android security compliance."
        }
        val request = Request.Builder().url(url).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
            val body = response.body?.string() ?: error("Empty CMS response")
            CatalogParser.parseManifest(body).getOrThrow()
        }
    }

    suspend fun toggleFavorite(seriesId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            favoritesDao.deleteFavorite(seriesId)
        } else {
            favoritesDao.insertFavorite(FavoriteEntity(seriesId = seriesId))
        }
    }

    suspend fun saveWatchProgress(
        episodeId: String,
        seriesId: String,
        positionMs: Long,
        durationMs: Long,
        audioCode: String,
        subtitleCode: String?
    ) {
        watchProgressDao.upsertProgress(
            WatchProgressEntity(
                episodeId = episodeId,
                seriesId = seriesId,
                positionMs = positionMs,
                durationMs = durationMs,
                selectedAudioCode = audioCode,
                selectedSubtitleCode = subtitleCode,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeWatchProgress(episodeId: String) {
        watchProgressDao.deleteProgress(episodeId)
    }

    suspend fun clearAllWatchHistory() {
        watchProgressDao.clearAllProgress()
    }

    suspend fun addOrUpdateSeries(series: Series) {
        customCmsDao.upsertRecord(
            CustomCmsRecordEntity(
                id = "series_${series.id}",
                recordType = "SERIES",
                jsonPayload = CatalogParser.encodeSeries(series)
            )
        )
    }

    suspend fun addOrUpdateEpisode(episode: Episode) {
        customCmsDao.upsertRecord(
            CustomCmsRecordEntity(
                id = "episode_${episode.id}",
                recordType = "EPISODE",
                jsonPayload = CatalogParser.encodeEpisode(episode)
            )
        )
    }

    suspend fun configureEpisodeMediaAndTracks(
        episodeId: String,
        streamUrl: String?,
        addedAudioTracks: List<AudioTrackConfig> = emptyList(),
        addedSubtitleTracks: List<SubtitleTrackConfig> = emptyList(),
        markPublished: Boolean = !streamUrl.isNullOrBlank()
    ) {
        val cleanedUrl = streamUrl?.trim()?.takeIf { it.isNotBlank() }
        val override = EpisodeMediaOverride(
            episodeId = episodeId,
            streamUrl = cleanedUrl,
            streamFormat = if (cleanedUrl != null) CatalogParser.inferStreamFormat(cleanedUrl) else "UNCONFIGURED",
            addedAudioTracks = addedAudioTracks,
            addedSubtitleTracks = addedSubtitleTracks,
            contentStatus = if (markPublished) ContentStatus.PUBLISHED else ContentStatus.DEMO
        )
        customCmsDao.upsertRecord(
            CustomCmsRecordEntity(
                id = "override_$episodeId",
                recordType = "OVERRIDE",
                jsonPayload = CatalogParser.encodeOverride(override)
            )
        )
    }

    suspend fun resetCustomCmsEdits() {
        customCmsDao.clearAllRecords()
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun isOnWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}
