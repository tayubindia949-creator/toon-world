package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalToonStrings
import com.example.model.CartoonCategory
import com.example.model.Series
import com.example.ui.ToonWorldUiState
import com.example.ui.components.CategoryPill
import com.example.ui.components.ContentStatusBadge
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.EpisodeRailCard
import com.example.ui.components.SeriesPosterCard
import com.example.ui.components.ToonArtworkImage
import com.example.ui.components.ToonLayoutClass
import com.example.ui.components.computeAdaptiveMetrics
import com.example.ui.components.rememberIsTelevision
import com.example.ui.theme.AmberDemo
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EnchantedGold
import com.example.ui.theme.GlassOverlay
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    uiState: ToonWorldUiState,
    onSelectCategory: (CartoonCategory?) -> Unit,
    onOpenSeries: (String) -> Unit,
    onPlayEpisode: (seriesId: String, episodeId: String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRemoveContinueWatching: (String) -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTelevision = rememberIsTelevision()
    val strings = LocalToonStrings.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val metrics = computeAdaptiveMetrics(maxWidth, isTelevision)
        val hp = metrics.horizontalPadding

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = LuminousCyan)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = strings.loadingCatalog,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            uiState.errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(hp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = CoralSpark,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Button(
                            onClick = onRetryLoad,
                            colors = ButtonDefaults.buttonColors(containerColor = LuminousCyan, contentColor = ObsidianCanvas)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.retryLabel)
                        }
                    }
                }
            }

            else -> {
                val featuredList = uiState.featuredSeries.ifEmpty { uiState.visibleSeries }
                var featuredIndex by rememberSaveable { mutableIntStateOf(0) }
                val safeIndex = if (featuredList.isEmpty()) 0 else featuredIndex.coerceIn(0, featuredList.lastIndex)
                val heroSeries = featuredList.getOrNull(safeIndex)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_feed"),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(metrics.verticalSectionSpacing)
                ) {
                    // Header Brand Bar
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = hp, end = hp, top = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${strings.originalCartoonSeries} • ${if (uiState.isFromRemoteCms) strings.liveCmsFeed else strings.demoShowcaseCatalog}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EnchantedGold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ElevatedSlate
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Language,
                                        contentDescription = null,
                                        tint = LuminousCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.languagesBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Optional Warning Banner
                    if (uiState.catalogWarning != null) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hp),
                                shape = RoundedCornerShape(14.dp),
                                color = AmberDemo.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WarningAmber,
                                        contentDescription = null,
                                        tint = AmberDemo
                                    )
                                    Text(
                                        text = uiState.catalogWarning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Featured Hero Banner
                    if (heroSeries != null) {
                        item {
                            FeaturedHeroBanner(
                                series = heroSeries,
                                totalFeatured = featuredList.size,
                                currentIndex = safeIndex,
                                isFavorite = heroSeries.id in uiState.favoriteSeriesIds,
                                horizontalPadding = hp,
                                isLargeScreen = metrics.layoutClass != ToonLayoutClass.COMPACT,
                                onPrev = {
                                    if (featuredList.isNotEmpty()) {
                                        featuredIndex = if (safeIndex - 1 < 0) featuredList.lastIndex else safeIndex - 1
                                    }
                                },
                                onNext = {
                                    if (featuredList.isNotEmpty()) {
                                        featuredIndex = (safeIndex + 1) % featuredList.size
                                    }
                                },
                                onWatchFirstEpisode = {
                                    val firstEp = heroSeries.allEpisodes.firstOrNull()
                                    if (firstEp != null) {
                                        onPlayEpisode(heroSeries.id, firstEp.id)
                                    } else {
                                        onOpenSeries(heroSeries.id)
                                    }
                                },
                                onOpenDetails = { onOpenSeries(heroSeries.id) },
                                onToggleFavorite = { onToggleFavorite(heroSeries.id) }
                            )
                        }
                    }

                    // Categories Row
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(
                                title = strings.exploreCategories,
                                horizontalPadding = hp
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = hp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    CategoryPill(
                                        label = strings.allLabel,
                                        selected = uiState.selectedCategory == null,
                                        onClick = { onSelectCategory(null) },
                                        modifier = Modifier.testTag("cat_all")
                                    )
                                }
                                items(CartoonCategory.entries) { category ->
                                    CategoryPill(
                                        label = strings.categoryName(category),
                                        selected = uiState.selectedCategory == category,
                                        onClick = {
                                            onSelectCategory(
                                                if (uiState.selectedCategory == category) null else category
                                            )
                                        },
                                        modifier = Modifier.testTag("cat_${category.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    // Continue Watching Section
                    item {
                        AnimatedVisibility(
                            visible = uiState.continueWatching.isNotEmpty(),
                            enter = fadeIn()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = strings.continueWatching,
                                    subtitle = strings.continueWatchingSubtitle,
                                    horizontalPadding = hp
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = hp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(uiState.continueWatching, key = { it.episode.id }) { item ->
                                        ContinueWatchingCard(
                                            item = item,
                                            onResume = { onPlayEpisode(item.series.id, item.episode.id) },
                                            onRemove = { onRemoveContinueWatching(item.episode.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Filtered Series Showcase
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val title = uiState.selectedCategory?.let {
                                "${strings.categoryName(it)} • ${strings.seriesCategorySuffix}"
                            } ?: strings.originalCartoonSeries
                            SectionHeader(
                                title = title,
                                subtitle = String.format(strings.multiLanguageSubtitleFormat, uiState.visibleSeries.size),
                                horizontalPadding = hp
                            )
                            if (uiState.visibleSeries.isEmpty()) {
                                Text(
                                    text = strings.noSeriesMatchFilter,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = hp)
                                )
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = hp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(uiState.visibleSeries, key = { it.id }) { series ->
                                        SeriesPosterCard(
                                            series = series,
                                            isFavorite = series.id in uiState.favoriteSeriesIds,
                                            onClick = { onOpenSeries(series.id) },
                                            onToggleFavorite = { onToggleFavorite(series.id) },
                                            modifier = Modifier.width(if (metrics.isTelevision) 310.dp else 258.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Recently Added Episodes
                    if (uiState.recentlyAddedEpisodes.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = strings.recentlyAddedEpisodes,
                                    subtitle = strings.recentlyAddedSubtitle,
                                    horizontalPadding = hp
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = hp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(uiState.recentlyAddedEpisodes, key = { "rec_${it.episode.id}" }) { pair ->
                                        EpisodeRailCard(
                                            series = pair.series,
                                            episode = pair.episode,
                                            badgeLabel = strings.newBadge,
                                            onClick = { onPlayEpisode(pair.series.id, pair.episode.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Popular Episodes
                    if (uiState.popularEpisodes.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = strings.popularEpisodes,
                                    subtitle = strings.popularEpisodesSubtitle,
                                    horizontalPadding = hp
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = hp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(uiState.popularEpisodes, key = { "pop_${it.episode.id}" }) { pair ->
                                        EpisodeRailCard(
                                            series = pair.series,
                                            episode = pair.episode,
                                            badgeLabel = strings.popularBadge,
                                            onClick = { onPlayEpisode(pair.series.id, pair.episode.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    subtitle: String? = null
) {
    Column(modifier = Modifier.padding(horizontal = horizontalPadding)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun FeaturedHeroBanner(
    series: Series,
    totalFeatured: Int,
    currentIndex: Int,
    isFavorite: Boolean,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    isLargeScreen: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onWatchFirstEpisode: () -> Unit,
    onOpenDetails: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val strings = LocalToonStrings.current
    val lang = strings.language
    val heroTitle = series.localizedTitle(lang)
    val heroTagline = series.localizedTagline(lang)
    val heroHeight = if (isLargeScreen) 390.dp else 330.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .height(heroHeight)
            .clip(RoundedCornerShape(24.dp))
            .background(MidnightSurface)
            .testTag("featured_hero_${series.id}")
    ) {
        ToonArtworkImage(
            artworkKey = series.artworkKey,
            thumbnailUrl = series.thumbnailUrl,
            contentDescription = heroTitle,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianCanvas.copy(alpha = 0.25f),
                            ObsidianCanvas.copy(alpha = 0.45f),
                            ObsidianCanvas.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = EnchantedGold
                ) {
                    Text(
                        text = strings.featuredOriginalBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianCanvas,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                ContentStatusBadge(status = series.contentStatus)
            }

            if (totalFeatured > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPrev,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(GlassOverlay)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = strings.backLabel,
                            tint = TextPrimary
                        )
                    }
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(GlassOverlay)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = strings.nextEpButton,
                            tint = TextPrimary
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = series.categories.joinToString(" • ") { strings.categoryName(it) } + " • ${series.ageRating}",
                style = MaterialTheme.typography.labelMedium,
                color = LuminousCyan
            )
            Text(
                text = heroTitle,
                style = MaterialTheme.typography.displayLarge,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = heroTagline,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onWatchFirstEpisode,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LuminousCyan,
                        contentColor = ObsidianCanvas
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("hero_watch_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.watchNow, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenDetails,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, OutlineSubtle),
                    modifier = Modifier.testTag("hero_details_button")
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.seasonsButton)
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GlassOverlay)
                        .testTag("hero_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) strings.removeFromFavoritesDesc else strings.addToFavoritesDesc,
                        tint = if (isFavorite) CoralSpark else TextPrimary
                    )
                }
            }

            if (totalFeatured > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    repeat(totalFeatured) { idx ->
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(if (idx == currentIndex) 22.dp else 8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (idx == currentIndex) LuminousCyan else OutlineSubtle)
                        )
                    }
                }
            }
        }
    }
}
