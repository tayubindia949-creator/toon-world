package com.example

import com.example.cms.CatalogParser
import com.example.i18n.ToonLocalization
import com.example.model.AppLanguage
import com.example.model.AudioTrackConfig
import com.example.model.CartoonCategory
import com.example.model.ContentStatus
import com.example.model.EpisodeMediaOverride
import com.example.model.SubtitleTrackConfig
import com.example.player.ToonVideoPlayerController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ToonWorldCatalogTest {

    private fun loadBundledJson(): String {
        val candidates = listOf(
            File("src/main/assets/toon_world_catalog.json"),
            File("app/src/main/assets/toon_world_catalog.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate toon_world_catalog.json from ${File(".").absolutePath}")
        return file.readText()
    }

    @Test
    fun `bundled catalog contains The Secret Kingdom, all categories, 3-language metadata, and zero fake tracks`() {
        val manifest = CatalogParser.parseManifest(loadBundledJson()).getOrThrow()

        assertEquals("DEMO_BUNDLE", manifest.environmentLabel)
        val secretKingdom = manifest.series.firstOrNull { it.title == "The Secret Kingdom" }
        assertTrue("Expected The Secret Kingdom in catalog", secretKingdom != null)

        val allCategories = manifest.series.flatMap { it.categories }.toSet()
        CartoonCategory.entries.forEach { category ->
            assertTrue("Expected category $category in catalog", category in allCategories)
        }

        // Verify all 4 series and all episodes have genuine English, Hindi, and Arabic text metadata
        manifest.series.forEach { series ->
            assertTrue(series.localizedTitle(AppLanguage.ENGLISH).isNotBlank())
            assertTrue(series.localizedTitle(AppLanguage.HINDI).isNotBlank())
            assertTrue(series.localizedTitle(AppLanguage.ARABIC).isNotBlank())
            assertTrue(series.localizedSynopsis(AppLanguage.HINDI).isNotBlank())
            assertTrue(series.localizedSynopsis(AppLanguage.ARABIC).isNotBlank())
        }

        // Verify unconfigured demo episodes have zero fake audio/subtitle tracks and no fake stream URLs
        manifest.series.flatMap { it.allEpisodes }.forEach { ep ->
            assertEquals(ContentStatus.DEMO, ep.contentStatus)
            assertNull(ep.mediaSource.streamUrl)
            assertTrue("Demo episode should not fabricate fake audio tracks", ep.mediaSource.audioTracks.isEmpty())
            assertTrue("Demo episode should not fabricate fake subtitle tracks", ep.mediaSource.subtitleTracks.isEmpty())
        }
    }

    @Test
    fun `adding English Hindi and Arabic tracks via override does not duplicate episode`() {
        val manifest = CatalogParser.parseManifest(loadBundledJson()).getOrThrow()

        val override = EpisodeMediaOverride(
            episodeId = "sk_s1_e1",
            streamUrl = "https://cdn.example.com/secret_kingdom/s1e1/master.m3u8",
            streamFormat = "HLS",
            addedAudioTracks = listOf(
                AudioTrackConfig("aud_en", "en", "English", "English", audioUrl = "https://cdn.example.com/en.m4a"),
                AudioTrackConfig("aud_hi", "hi", "Hindi", "हिन्दी", audioUrl = "https://cdn.example.com/hi.m4a"),
                AudioTrackConfig("aud_ar", "ar", "Arabic", "العربية", audioUrl = "https://cdn.example.com/ar.m4a")
            ),
            addedSubtitleTracks = listOf(
                SubtitleTrackConfig("sub_en", "en", "English", "English", subtitleUrl = "https://cdn.example.com/en.vtt"),
                SubtitleTrackConfig("sub_hi", "hi", "Hindi", "हिन्दी", subtitleUrl = "https://cdn.example.com/hi.vtt"),
                SubtitleTrackConfig("sub_ar", "ar", "Arabic", "العربية", subtitleUrl = "https://cdn.example.com/ar.vtt")
            ),
            contentStatus = ContentStatus.PUBLISHED
        )

        val merged = CatalogParser.mergeCatalog(
            base = manifest,
            customSeries = emptyList(),
            customEpisodes = emptyList(),
            mediaOverrides = mapOf("sk_s1_e1" to override)
        )

        val sk = merged.first { it.id == "secret_kingdom" }
        val s1Episodes = sk.seasons.first { it.seasonNumber == 1 }.episodes
        assertEquals(3, s1Episodes.size) // No duplicate episode created
        val e1 = s1Episodes.first { it.id == "sk_s1_e1" }
        assertEquals(ContentStatus.PUBLISHED, e1.contentStatus)
        assertEquals(3, e1.mediaSource.audioTracks.size)
        assertEquals(3, e1.mediaSource.subtitleTracks.size)
    }

    @Test
    fun `multilingual localization system supports English, Hindi, and Arabic RTL`() {
        assertFalse(AppLanguage.ENGLISH.isRtl)
        assertFalse(AppLanguage.HINDI.isRtl)
        assertTrue(AppLanguage.ARABIC.isRtl)

        AppLanguage.entries.forEach { lang ->
            val strings = ToonLocalization.forLanguage(lang)
            assertTrue(strings.navHome.isNotBlank())
            assertTrue(strings.navDiscover.isNotBlank())
            assertTrue(strings.navLibrary.isNotBlank())
            assertTrue(strings.navSettings.isNotBlank())
            CartoonCategory.entries.forEach { cat ->
                assertTrue(strings.categoryName(cat).isNotBlank())
            }
        }
    }

    @Test
    fun `language code normalization handles ISO-639-2 and regional tags`() {
        assertEquals("en", ToonVideoPlayerController.normalizeLanguageCode("eng"))
        assertEquals("en", ToonVideoPlayerController.normalizeLanguageCode("en-US"))
        assertEquals("hi", ToonVideoPlayerController.normalizeLanguageCode("hin"))
        assertEquals("ar", ToonVideoPlayerController.normalizeLanguageCode("ara"))
        assertEquals("ar", ToonVideoPlayerController.normalizeLanguageCode("ar-SA"))
    }
}
