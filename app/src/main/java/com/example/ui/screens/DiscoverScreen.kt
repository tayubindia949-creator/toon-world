package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalToonStrings
import com.example.model.AppLanguage
import com.example.model.CartoonCategory
import com.example.ui.ToonWorldUiState
import com.example.ui.components.CategoryPill
import com.example.ui.components.SeriesPosterCard
import com.example.ui.components.computeAdaptiveMetrics
import com.example.ui.components.rememberIsTelevision
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DiscoverScreen(
    uiState: ToonWorldUiState,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (CartoonCategory?) -> Unit,
    onSelectLanguage: (String?) -> Unit,
    onOpenSeries: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isTelevision = rememberIsTelevision()
    val strings = LocalToonStrings.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val metrics = computeAdaptiveMetrics(maxWidth, isTelevision)
        val hp = metrics.horizontalPadding

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = hp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.discoverTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = strings.searchPlaceholder,
                            color = TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = strings.discoverTitle, tint = LuminousCyan)
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = strings.clearLabel, tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LuminousCyan,
                        unfocusedBorderColor = OutlineSubtle,
                        focusedContainerColor = MidnightSurface,
                        unfocusedContainerColor = MidnightSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_search_input")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category Filter Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = hp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    CategoryPill(
                        label = strings.allGenresLabel,
                        selected = uiState.selectedCategory == null,
                        onClick = { onSelectCategory(null) }
                    )
                }
                items(CartoonCategory.entries) { cat ->
                    CategoryPill(
                        label = strings.categoryName(cat),
                        selected = uiState.selectedCategory == cat,
                        onClick = { onSelectCategory(if (uiState.selectedCategory == cat) null else cat) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Language Filter Row (English, Hindi, Arabic track availability)
            LazyRow(
                contentPadding = PaddingValues(horizontal = hp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    CategoryPill(
                        label = strings.allLanguagesLabel,
                        selected = uiState.selectedLanguageFilter == null,
                        onClick = { onSelectLanguage(null) }
                    )
                }
                items(AppLanguage.entries) { lang ->
                    CategoryPill(
                        label = strings.languageDisplayName(lang),
                        selected = uiState.selectedLanguageFilter == lang.code,
                        onClick = {
                            onSelectLanguage(if (uiState.selectedLanguageFilter == lang.code) null else lang.code)
                        },
                        modifier = Modifier.testTag("lang_filter_${lang.code}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (uiState.visibleSeries.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(hp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.SearchOff,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.noCartoonsMatched,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.tryAnotherSearch,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                Row(
                    modifier = Modifier.padding(horizontal = hp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(strings.seriesAvailableCount, uiState.visibleSeries.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(metrics.gridColumns),
                    contentPadding = PaddingValues(horizontal = hp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.visibleSeries, key = { it.id }) { series ->
                        SeriesPosterCard(
                            series = series,
                            isFavorite = series.id in uiState.favoriteSeriesIds,
                            onClick = { onOpenSeries(series.id) },
                            onToggleFavorite = { onToggleFavorite(series.id) }
                        )
                    }
                }
            }
        }
    }
}
