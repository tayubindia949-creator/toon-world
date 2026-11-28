package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cms.CatalogParser
import com.example.data.local.ToonWorldDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.local.WatchProgressEntity
import com.example.data.repository.CatalogLoadState
import com.example.data.repository.CatalogRepository
import com.example.model.AppLanguage
import com.example.model.AudioTrackConfig
import com.example.model.CartoonCategory
import com.example.model.CatalogFilterMode
import com.example.model.ContentStatus
import com.example.model.Episode
import com.example.model.LocalizedText
import com.example.model.MediaSourceConfig
import com.example.model.Season
import com.example.model.Series
import com.example.model.SubtitleTrackConfig
import com.example.model.SupportedLanguages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class ContinueWatchingItem(
    val series: Series,
    val episode: Episode,
    val progress: WatchProgressEntity
) {
    val progressFraction: Float
        get() = if (progress.durationMs > 0L) {
            (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0.02f, 1f)
        } else {
            0.05f
        }
}

data class EpisodeWithSeries(
    val series: Series,
    val episode: Episode
)

data class ToonWorldUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val catalogWarning: String? = null,
    val environmentLabel: String = "DEMO_BUNDLE",
    val isFromRemoteCms: Boolean = false,
    val allSeries: List<Series> = emptyList(),
    val visibleSeries: List<Series> = emptyList(),
    val featuredSeries: List<Series> = emptyList(),
    val selectedCategory: CartoonCategory? = null,
    val searchQuery: String = "",
    val selectedLanguageFilter: String? = null,
    val favoriteSeriesIds: Set<String> = emptySet(),
    val continueWatching: List<ContinueWatchingItem> = emptyList(),
    val recentlyAddedEpisodes: List<EpisodeWithSeries> = emptyList(),
    val popularEpisodes: List<EpisodeWithSeries> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val customCmsCount: Int = 0
)

class ToonWorldViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ToonWorldDatabase.getInstance(application)
    private val preferencesRepository = UserPreferencesRepository(application)
    private val initialSettings = preferencesRepository.getInitialSettingsBlocking()

    val repository = CatalogRepository(
        context = application,
        favoritesDao = database.favoritesDao(),
        watchProgressDao = database.watchProgressDao(),
        customCmsDao = database.customCmsDao()
    )

    private val selectedCategory = MutableStateFlow<CartoonCategory?>(null)
    private val searchQuery = MutableStateFlow("")
    private val selectedLanguageFilter = MutableStateFlow<String?>(null)

    private data class FilterInputs(
        val category: CartoonCategory?,
        val query: String,
        val language: String?,
        val favorites: Set<String>,
        val progress: List<WatchProgressEntity>,
        val customCount: Int
    )

    private val filterInputsFlow = combine(
        selectedCategory,
        searchQuery,
        selectedLanguageFilter,
        repository.favoriteSeriesIds,
        repository.watchProgressList
    ) { cat, query, lang, favs, progress ->
        FilterInputs(cat, query, lang, favs, progress, 0)
    }.combine(repository.customRecordCount) { inputs, count ->
        inputs.copy(customCount = count)
    }

    val uiState: StateFlow<ToonWorldUiState> = combine(
        repository.observeCatalogState(),
        preferencesRepository.settingsFlow,
        filterInputsFlow
    ) { catalogState, settings, filters ->
        when (catalogState) {
            is CatalogLoadState.Loading -> ToonWorldUiState(
                isLoading = true,
                settings = settings
            )

            is CatalogLoadState.Error -> ToonWorldUiState(
                isLoading = false,
                errorMessage = catalogState.message,
                settings = settings
            )

            is CatalogLoadState.Ready -> {
                val appLang = settings.appLanguage
                val modeFiltered = when (settings.catalogFilterMode) {
                    CatalogFilterMode.ALL -> catalogState.series
                    CatalogFilterMode.PUBLISHED_ONLY -> catalogState.series.filter {
                        it.contentStatus == ContentStatus.PUBLISHED ||
                            it.allEpisodes.any { ep -> ep.contentStatus == ContentStatus.PUBLISHED }
                    }
                    CatalogFilterMode.DEMO_ONLY -> catalogState.series.filter {
                        it.contentStatus == ContentStatus.DEMO
                    }
                }

                val searchFiltered = modeFiltered.filter { series ->
                    val matchesCategory = filters.category == null || filters.category in series.categories
                    val matchesLang = filters.language == null ||
                        series.availableLanguageCodes.any { it.equals(filters.language, ignoreCase = true) }
                    val q = filters.query.trim()
                    val matchesQuery = q.isBlank() ||
                        series.title.contains(q, ignoreCase = true) ||
                        series.localizedTitle(appLang).contains(q, ignoreCase = true) ||
                        series.tagline.contains(q, ignoreCase = true) ||
                        series.localizedTagline(appLang).contains(q, ignoreCase = true) ||
                        series.categories.any { it.displayName.contains(q, ignoreCase = true) } ||
                        series.availableLanguageCodes.any { code ->
                            val langDesc = SupportedLanguages.findByCode(code)
                            langDesc.displayName.contains(q, ignoreCase = true) ||
                                langDesc.nativeName.contains(q, ignoreCase = true) ||
                                code.equals(q, ignoreCase = true)
                        } ||
                        series.allEpisodes.any {
                            it.title.contains(q, ignoreCase = true) ||
                                it.localizedTitle(appLang).contains(q, ignoreCase = true)
                        }
                    matchesCategory && matchesLang && matchesQuery
                }

                val episodesById = modeFiltered
                    .flatMap { s -> s.allEpisodes.map { ep -> ep.id to EpisodeWithSeries(s, ep) } }
                    .toMap()

                val continueItems = filters.progress.mapNotNull { prog ->
                    val match = episodesById[prog.episodeId]
                    if (match != null && prog.positionMs > 0L) {
                        ContinueWatchingItem(match.series, match.episode, prog)
                    } else {
                        null
                    }
                }

                val allEpisodePairs = modeFiltered.flatMap { s ->
                    s.allEpisodes.map { ep -> EpisodeWithSeries(s, ep) }
                }

                val recent = allEpisodePairs
                    .filter { it.episode.isRecentlyAdded }
                    .ifEmpty { allEpisodePairs.take(6) }

                val popular = allEpisodePairs
                    .filter { it.episode.isPopular }
                    .ifEmpty { allEpisodePairs.take(6) }

                val featured = modeFiltered
                    .filter { it.isFeatured }
                    .ifEmpty { modeFiltered.take(3) }

                ToonWorldUiState(
                    isLoading = false,
                    errorMessage = null,
                    catalogWarning = catalogState.warningMessage,
                    environmentLabel = catalogState.environmentLabel,
                    isFromRemoteCms = catalogState.isFromRemoteCms,
                    allSeries = catalogState.series,
                    visibleSeries = searchFiltered,
                    featuredSeries = featured,
                    selectedCategory = filters.category,
                    searchQuery = filters.query,
                    selectedLanguageFilter = filters.language,
                    favoriteSeriesIds = filters.favorites,
                    continueWatching = continueItems,
                    recentlyAddedEpisodes = recent,
                    popularEpisodes = popular,
                    settings = settings,
                    customCmsCount = filters.customCount
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ToonWorldUiState(settings = initialSettings)
    )

    init {
        refreshCatalog()
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            val currentSettings = preferencesRepository.settingsFlow.first()
            repository.loadCatalog(
                remoteCmsUrl = currentSettings.remoteCmsUrl,
                offlineFriendlyMode = currentSettings.offlineFriendlyMode
            )
        }
    }

    fun selectCategory(category: CartoonCategory?) {
        selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectLanguageFilter(code: String?) {
        selectedLanguageFilter.value = code
    }

    fun toggleFavorite(seriesId: String) {
        viewModelScope.launch {
            val currentFavs = uiState.value.favoriteSeriesIds
            repository.toggleFavorite(seriesId, seriesId in currentFavs)
        }
    }

    fun saveWatchProgress(
        episodeId: String,
        seriesId: String,
        positionMs: Long,
        durationMs: Long,
        audioCode: String?,
        subtitleCode: String?
    ) {
        viewModelScope.launch {
            repository.saveWatchProgress(
                episodeId = episodeId,
                seriesId = seriesId,
                positionMs = positionMs,
                durationMs = durationMs,
                audioCode = audioCode ?: uiState.value.settings.preferredAudioLanguage,
                subtitleCode = subtitleCode
            )
        }
    }

    fun removeContinueWatching(episodeId: String) {
        viewModelScope.launch {
            repository.removeWatchProgress(episodeId)
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearAllWatchHistory()
        }
    }

    fun findSeries(seriesId: String): Series? {
        return uiState.value.allSeries.firstOrNull { it.id == seriesId }
    }

    fun findEpisode(seriesId: String, episodeId: String): Pair<Series, Episode>? {
        val series = findSeries(seriesId) ?: return null
        val ep = series.allEpisodes.firstOrNull { it.id == episodeId } ?: return null
        return series to ep
    }

    fun findNextEpisode(seriesId: String, currentEpisodeId: String): Episode? {
        val series = findSeries(seriesId) ?: return null
        val list = series.allEpisodes
        val idx = list.indexOfFirst { it.id == currentEpisodeId }
        return if (idx >= 0 && idx + 1 < list.size) list[idx + 1] else null
    }

    // Settings mutations
    fun setAppLanguage(language: AppLanguage) = viewModelScope.launch {
        preferencesRepository.setAppLanguage(language)
    }

    fun setPreferredAudioLanguage(code: String) = viewModelScope.launch {
        preferencesRepository.setPreferredAudioLanguage(code)
    }

    fun setPreferredSubtitleLanguage(code: String) = viewModelScope.launch {
        preferencesRepository.setPreferredSubtitleLanguage(code)
    }

    fun setSubtitlesEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setSubtitlesEnabled(enabled)
    }

    fun setSubtitleTextScale(scale: Float) = viewModelScope.launch {
        preferencesRepository.setSubtitleTextScale(scale)
    }

    fun setAutoPlayNext(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setAutoPlayNextEpisode(enabled)
    }

    fun setWifiOnlyStreaming(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setWifiOnlyStreaming(enabled)
    }

    fun setOfflineFriendlyMode(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setOfflineFriendlyMode(enabled)
    }

    fun setUiTextScale(scale: Float) = viewModelScope.launch {
        preferencesRepository.setUiTextScale(scale)
    }

    fun setHighContrastFocus(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setHighContrastFocus(enabled)
    }

    fun setCatalogFilterMode(mode: CatalogFilterMode) = viewModelScope.launch {
        preferencesRepository.setCatalogFilterMode(mode)
    }

    fun updateRemoteCmsUrl(url: String) = viewModelScope.launch {
        preferencesRepository.setRemoteCmsUrl(url)
        repository.loadCatalog(
            remoteCmsUrl = url.trim(),
            offlineFriendlyMode = uiState.value.settings.offlineFriendlyMode
        )
    }

    // Studio CMS Operations (Add Series / Episode / Real Video Source & Language Tracks)
    fun configureEpisodeStream(
        episodeId: String,
        streamUrl: String?,
        englishAudioUrl: String? = null,
        hindiAudioUrl: String? = null,
        arabicAudioUrl: String? = null,
        englishSubUrl: String? = null,
        hindiSubUrl: String? = null,
        arabicSubUrl: String? = null
    ) {
        viewModelScope.launch {
            val cleanedStream = streamUrl?.trim()?.takeIf { it.isNotBlank() }

            val audioTracks = buildList {
                englishAudioUrl?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
                    add(AudioTrackConfig("aud_en", "en", "English", "English", audioUrl = url, isEmbeddedInStream = false, isDefault = true))
                }
                hindiAudioUrl?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
                    add(AudioTrackConfig("aud_hi", "hi", "Hindi", "हिन्दी", audioUrl = url, isEmbeddedInStream = false))
                }
                arabicAudioUrl?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
                    add(AudioTrackConfig("aud_ar", "ar", "Arabic", "العربية", audioUrl = url, isEmbeddedInStream = false))
                }
            }

            val subtitleTracks = buildList {
                englishSubUrl?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
                    add(SubtitleTrackConfig("sub_en", "en", "English", "English", subtitleUrl = url, isEmbeddedInStream = false))
                }
                hindiSubUrl?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
                    add(SubtitleTrackConfig("sub_hi", "hi", "Hindi", "हिन्दी", subtitleUrl = url, isEmbeddedInStream = false))
                }
                arabicSubUrl?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
                    add(SubtitleTrackConfig("sub_ar", "ar", "Arabic", "العربية", subtitleUrl = url, isEmbeddedInStream = false))
                }
            }

            repository.configureEpisodeMediaAndTracks(
                episodeId = episodeId,
                streamUrl = cleanedStream,
                addedAudioTracks = audioTracks,
                addedSubtitleTracks = subtitleTracks,
                markPublished = cleanedStream != null
            )
        }
    }

    fun addCustomSeries(
        title: String,
        tagline: String,
        synopsis: String,
        category: CartoonCategory,
        artworkKey: String,
        thumbnailUrl: String?
    ) {
        viewModelScope.launch {
            val slug = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                .ifBlank { "custom_${UUID.randomUUID().toString().take(6)}" }
            val newSeries = Series(
                id = "${slug}_${System.currentTimeMillis() % 10000}",
                title = title.trim(),
                titleLocalized = LocalizedText(en = title.trim()),
                tagline = tagline.trim().ifBlank { "An original TOON WORLD adventure." },
                taglineLocalized = LocalizedText(en = tagline.trim().ifBlank { "An original TOON WORLD adventure." }),
                synopsis = synopsis.trim().ifBlank { "Added via Studio CMS." },
                synopsisLocalized = LocalizedText(en = synopsis.trim().ifBlank { "Added via Studio CMS." }),
                categories = listOf(category),
                ageRating = "TV-Y7",
                releaseYear = 2026,
                isFeatured = true,
                artworkKey = artworkKey,
                thumbnailUrl = thumbnailUrl?.trim()?.takeIf { it.isNotBlank() },
                contentStatus = ContentStatus.PUBLISHED,
                seasons = listOf(
                    Season(
                        seasonNumber = 1,
                        title = "Season 1",
                        titleLocalized = LocalizedText(en = "Season 1", hi = "सीज़न 1", ar = "الموسم ١"),
                        episodes = emptyList()
                    )
                )
            )
            repository.addOrUpdateSeries(newSeries)
        }
    }

    fun addCustomEpisode(
        seriesId: String,
        seasonNumber: Int,
        episodeNumber: Int,
        title: String,
        synopsis: String,
        durationMinutes: Int,
        streamUrl: String?,
        thumbnailUrl: String?
    ) {
        viewModelScope.launch {
            val series = findSeries(seriesId) ?: return@launch
            val cleanedStream = streamUrl?.trim()?.takeIf { it.isNotBlank() }
            val episode = Episode(
                id = "${seriesId}_s${seasonNumber}_e${episodeNumber}_${System.currentTimeMillis() % 10000}",
                seriesId = seriesId,
                seasonNumber = seasonNumber.coerceAtLeast(1),
                episodeNumber = episodeNumber.coerceAtLeast(1),
                title = title.trim(),
                titleLocalized = LocalizedText(en = title.trim()),
                synopsis = synopsis.trim().ifBlank { "New episode added via Studio CMS." },
                synopsisLocalized = LocalizedText(en = synopsis.trim().ifBlank { "New episode added via Studio CMS." }),
                durationMinutes = durationMinutes.coerceIn(1, 180),
                releaseDate = "2026-11-27",
                isPopular = true,
                isRecentlyAdded = true,
                artworkKey = series.artworkKey,
                thumbnailUrl = thumbnailUrl?.trim()?.takeIf { it.isNotBlank() },
                contentStatus = if (cleanedStream != null) ContentStatus.PUBLISHED else ContentStatus.DEMO,
                mediaSource = MediaSourceConfig(
                    streamUrl = cleanedStream,
                    streamFormat = if (cleanedStream != null) CatalogParser.inferStreamFormat(cleanedStream) else "UNCONFIGURED",
                    audioTracks = emptyList(),
                    subtitleTracks = emptyList(),
                    sourceNotes = if (cleanedStream != null) "Configured in Studio CMS" else "Demo episode awaiting stream URL"
                )
            )
            repository.addOrUpdateEpisode(episode)
        }
    }

    fun resetCustomCmsChanges() {
        viewModelScope.launch {
            repository.resetCustomCmsEdits()
        }
    }

    fun isWifiBlockedForStreaming(): Boolean {
        return uiState.value.settings.wifiOnlyStreaming && !repository.isOnWifi()
    }
}
