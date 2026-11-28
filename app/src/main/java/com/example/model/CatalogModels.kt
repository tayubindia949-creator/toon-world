package com.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean = false
) {
    ENGLISH("en", "English", "English", false),
    HINDI("hi", "Hindi", "हिन्दी", false),
    ARABIC("ar", "Arabic", "العربية", true);

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
        }
    }
}

@Serializable
data class LocalizedText(
    val en: String = "",
    val hi: String? = null,
    val ar: String? = null
) {
    fun resolve(language: AppLanguage, fallback: String): String {
        val candidate = when (language) {
            AppLanguage.ENGLISH -> en
            AppLanguage.HINDI -> hi
            AppLanguage.ARABIC -> ar
        }
        return candidate?.takeIf { it.isNotBlank() } ?: en.takeIf { it.isNotBlank() } ?: fallback
    }
}

@Serializable
enum class ContentStatus {
    DEMO,
    PUBLISHED
}

@Serializable
enum class CartoonCategory(val displayName: String) {
    ADVENTURE("Adventure"),
    COMEDY("Comedy"),
    FANTASY("Fantasy"),
    MYSTERY("Mystery"),
    FAMILY("Family"),
    ACTION("Action")
}

@Serializable
enum class CatalogFilterMode(val displayName: String) {
    ALL("All Content"),
    PUBLISHED_ONLY("Published Only"),
    DEMO_ONLY("Demo Previews")
}

@Serializable
data class LanguageDescriptor(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean = false
)

object SupportedLanguages {
    // Exact 3 languages for TOON WORLD multilingual system
    val defaultLanguages: List<LanguageDescriptor> = AppLanguage.entries.map {
        LanguageDescriptor(it.code, it.displayName, it.nativeName, it.isRtl)
    }

    fun findByCode(code: String): LanguageDescriptor {
        return defaultLanguages.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: LanguageDescriptor(code.lowercase(), code.uppercase(), code.uppercase())
    }
}

@Serializable
data class AudioTrackConfig(
    val id: String,
    val languageCode: String,
    val displayName: String,
    val nativeName: String,
    val audioUrl: String? = null,
    val isEmbeddedInStream: Boolean = false,
    val isDefault: Boolean = false
) {
    val isPlayable: Boolean
        get() = !audioUrl.isNullOrBlank() || isEmbeddedInStream
}

@Serializable
data class SubtitleTrackConfig(
    val id: String,
    val languageCode: String,
    val displayName: String,
    val nativeName: String,
    val subtitleUrl: String? = null,
    val mimeType: String = "text/vtt",
    val isEmbeddedInStream: Boolean = false
) {
    val isPlayable: Boolean
        get() = !subtitleUrl.isNullOrBlank() || isEmbeddedInStream
}

@Serializable
data class MediaSourceConfig(
    val streamUrl: String? = null,
    val streamFormat: String = "UNCONFIGURED",
    val audioTracks: List<AudioTrackConfig> = emptyList(),
    val subtitleTracks: List<SubtitleTrackConfig> = emptyList(),
    val sourceNotes: String = ""
) {
    val hasConfiguredStream: Boolean
        get() = !streamUrl.isNullOrBlank()
}

@Serializable
data class Episode(
    val id: String,
    val seriesId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val titleLocalized: LocalizedText? = null,
    val synopsis: String,
    val synopsisLocalized: LocalizedText? = null,
    val durationMinutes: Int,
    val releaseDate: String,
    val isPopular: Boolean = false,
    val isRecentlyAdded: Boolean = false,
    val artworkKey: String,
    val thumbnailUrl: String? = null,
    val contentStatus: ContentStatus = ContentStatus.DEMO,
    val mediaSource: MediaSourceConfig
) {
    fun localizedTitle(language: AppLanguage): String =
        titleLocalized?.resolve(language, title) ?: title

    fun localizedSynopsis(language: AppLanguage): String =
        synopsisLocalized?.resolve(language, synopsis) ?: synopsis
}

@Serializable
data class Season(
    val seasonNumber: Int,
    val title: String,
    val titleLocalized: LocalizedText? = null,
    val episodes: List<Episode>
) {
    fun localizedTitle(language: AppLanguage): String =
        titleLocalized?.resolve(language, title) ?: title
}

@Serializable
data class Series(
    val id: String,
    val title: String,
    val titleLocalized: LocalizedText? = null,
    val tagline: String,
    val taglineLocalized: LocalizedText? = null,
    val synopsis: String,
    val synopsisLocalized: LocalizedText? = null,
    val categories: List<CartoonCategory>,
    val ageRating: String,
    val releaseYear: Int,
    val isFeatured: Boolean = false,
    val artworkKey: String,
    val thumbnailUrl: String? = null,
    val contentStatus: ContentStatus = ContentStatus.DEMO,
    val seasons: List<Season>
) {
    val allEpisodes: List<Episode>
        get() = seasons.flatMap { it.episodes }

    val availableAudioLanguageCodes: List<String>
        get() = allEpisodes
            .flatMap { ep -> ep.mediaSource.audioTracks.filter { it.isPlayable || ep.mediaSource.hasConfiguredStream }.map { it.languageCode } }
            .distinct()

    val availableSubtitleLanguageCodes: List<String>
        get() = allEpisodes
            .flatMap { ep -> ep.mediaSource.subtitleTracks.filter { it.isPlayable || ep.mediaSource.hasConfiguredStream }.map { it.languageCode } }
            .distinct()

    val availableLanguageCodes: List<String>
        get() = (availableAudioLanguageCodes + availableSubtitleLanguageCodes).distinct()

    fun localizedTitle(language: AppLanguage): String =
        titleLocalized?.resolve(language, title) ?: title

    fun localizedTagline(language: AppLanguage): String =
        taglineLocalized?.resolve(language, tagline) ?: tagline

    fun localizedSynopsis(language: AppLanguage): String =
        synopsisLocalized?.resolve(language, synopsis) ?: synopsis
}

@Serializable
data class CatalogManifest(
    val schemaVersion: Int = 1,
    val environmentLabel: String = "DEMO_BUNDLE",
    val updatedAt: String = "",
    val series: List<Series> = emptyList()
)

@Serializable
data class EpisodeMediaOverride(
    val episodeId: String,
    val streamUrl: String?,
    val streamFormat: String,
    val addedAudioTracks: List<AudioTrackConfig> = emptyList(),
    val addedSubtitleTracks: List<SubtitleTrackConfig> = emptyList(),
    val contentStatus: ContentStatus = ContentStatus.PUBLISHED
)
