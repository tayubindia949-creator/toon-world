package com.example.cms

import com.example.model.AudioTrackConfig
import com.example.model.CatalogManifest
import com.example.model.ContentStatus
import com.example.model.Episode
import com.example.model.EpisodeMediaOverride
import com.example.model.MediaSourceConfig
import com.example.model.Season
import com.example.model.Series
import com.example.model.SubtitleTrackConfig
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object CatalogParser {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun parseManifest(rawJson: String): Result<CatalogManifest> = runCatching {
        json.decodeFromString<CatalogManifest>(rawJson)
    }

    fun encodeManifest(manifest: CatalogManifest): String {
        return json.encodeToString(manifest)
    }

    fun parseSeries(rawJson: String): Result<Series> = runCatching {
        json.decodeFromString<Series>(rawJson)
    }

    fun encodeSeries(series: Series): String {
        return json.encodeToString(series)
    }

    fun parseEpisode(rawJson: String): Result<Episode> = runCatching {
        json.decodeFromString<Episode>(rawJson)
    }

    fun encodeEpisode(episode: Episode): String {
        return json.encodeToString(episode)
    }

    fun parseOverride(rawJson: String): Result<EpisodeMediaOverride> = runCatching {
        json.decodeFromString<EpisodeMediaOverride>(rawJson)
    }

    fun encodeOverride(override: EpisodeMediaOverride): String {
        return json.encodeToString(override)
    }

    fun mergeCatalog(
        base: CatalogManifest,
        customSeries: List<Series>,
        customEpisodes: List<Episode>,
        mediaOverrides: Map<String, EpisodeMediaOverride>
    ): List<Series> {
        val mergedSeriesMap = linkedMapOf<String, Series>()
        base.series.forEach { mergedSeriesMap[it.id] = it }
        customSeries.forEach { mergedSeriesMap[it.id] = it }

        val episodesBySeries = customEpisodes.groupBy { it.seriesId }

        return mergedSeriesMap.values.map { series ->
            val extraEpisodesForSeries = episodesBySeries[series.id].orEmpty()
            val seasonMap = linkedMapOf<Int, MutableList<Episode>>()
            val seasonTitles = linkedMapOf<Int, Season>()

            series.seasons.forEach { season ->
                seasonTitles[season.seasonNumber] = season
                seasonMap[season.seasonNumber] = season.episodes.toMutableList()
            }

            extraEpisodesForSeries.forEach { ep ->
                val list = seasonMap.getOrPut(ep.seasonNumber) { mutableListOf() }
                val existingIndex = list.indexOfFirst { it.id == ep.id }
                if (existingIndex >= 0) {
                    list[existingIndex] = ep
                } else {
                    list.add(ep)
                }
                seasonTitles.putIfAbsent(
                    ep.seasonNumber,
                    Season(ep.seasonNumber, "Season ${ep.seasonNumber}", null, emptyList())
                )
            }

            val updatedSeasons = seasonMap.entries
                .sortedBy { it.key }
                .map { (seasonNumber, episodes) ->
                    val resolvedEpisodes = episodes
                        .sortedBy { it.episodeNumber }
                        .map { episode ->
                            val override = mediaOverrides[episode.id]
                            if (override == null) {
                                episode
                            } else {
                                applyOverride(episode, override)
                            }
                        }
                    val template = seasonTitles[seasonNumber]
                    Season(
                        seasonNumber = seasonNumber,
                        title = template?.title ?: "Season $seasonNumber",
                        titleLocalized = template?.titleLocalized,
                        episodes = resolvedEpisodes
                    )
                }

            val seriesStatus = if (updatedSeasons.any { s ->
                    s.episodes.any { it.contentStatus == ContentStatus.PUBLISHED && it.mediaSource.hasConfiguredStream }
                }
            ) {
                ContentStatus.PUBLISHED
            } else {
                series.contentStatus
            }

            series.copy(
                contentStatus = seriesStatus,
                seasons = updatedSeasons
            )
        }
    }

    private fun applyOverride(episode: Episode, override: EpisodeMediaOverride): Episode {
        val mergedAudioMap = linkedMapOf<String, AudioTrackConfig>()
        episode.mediaSource.audioTracks.forEach { mergedAudioMap[it.languageCode.lowercase()] = it }
        override.addedAudioTracks.forEach { mergedAudioMap[it.languageCode.lowercase()] = it }

        val mergedSubMap = linkedMapOf<String, SubtitleTrackConfig>()
        episode.mediaSource.subtitleTracks.forEach { mergedSubMap[it.languageCode.lowercase()] = it }
        override.addedSubtitleTracks.forEach { mergedSubMap[it.languageCode.lowercase()] = it }

        val updatedMedia = MediaSourceConfig(
            streamUrl = override.streamUrl?.takeIf { it.isNotBlank() } ?: episode.mediaSource.streamUrl,
            streamFormat = if (!override.streamUrl.isNullOrBlank()) override.streamFormat else episode.mediaSource.streamFormat,
            audioTracks = mergedAudioMap.values.toList(),
            subtitleTracks = mergedSubMap.values.toList(),
            sourceNotes = if (!override.streamUrl.isNullOrBlank()) {
                "Configured via Studio CMS"
            } else {
                episode.mediaSource.sourceNotes
            }
        )

        return episode.copy(
            contentStatus = if (updatedMedia.hasConfiguredStream) ContentStatus.PUBLISHED else override.contentStatus,
            mediaSource = updatedMedia
        )
    }

    fun inferStreamFormat(url: String): String {
        val lower = url.lowercase()
        return when {
            lower.contains(".m3u8") -> "HLS"
            lower.contains(".mpd") -> "DASH"
            lower.contains(".mp4") || lower.contains(".webm") -> "MP4"
            else -> "STREAM"
        }
    }
}
