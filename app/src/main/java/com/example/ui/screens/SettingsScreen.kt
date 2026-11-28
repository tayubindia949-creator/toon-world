package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalToonStrings
import com.example.model.AppLanguage
import com.example.model.CartoonCategory
import com.example.model.CatalogFilterMode
import com.example.ui.ToonWorldUiState
import com.example.ui.components.CategoryPill
import com.example.ui.components.computeAdaptiveMetrics
import com.example.ui.components.rememberIsTelevision
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EnchantedGold
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    uiState: ToonWorldUiState,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onSetPreferredAudio: (String) -> Unit,
    onSetPreferredSubtitle: (String) -> Unit,
    onSetSubtitlesEnabled: (Boolean) -> Unit,
    onSetSubtitleTextScale: (Float) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onSetWifiOnly: (Boolean) -> Unit,
    onSetOfflineFriendly: (Boolean) -> Unit,
    onSetUiTextScale: (Float) -> Unit,
    onSetHighContrastFocus: (Boolean) -> Unit,
    onSetCatalogFilter: (CatalogFilterMode) -> Unit,
    onUpdateRemoteCmsUrl: (String) -> Unit,
    onAddSeries: (title: String, tagline: String, synopsis: String, category: CartoonCategory, artworkKey: String, thumbnailUrl: String?) -> Unit,
    onAddEpisode: (seriesId: String, season: Int, epNum: Int, title: String, synopsis: String, duration: Int, streamUrl: String?, thumbUrl: String?) -> Unit,
    onAttachStreamOrTrack: (
        episodeId: String,
        streamUrl: String?,
        englishAudioUrl: String?,
        hindiAudioUrl: String?,
        arabicAudioUrl: String?,
        englishSubUrl: String?,
        hindiSubUrl: String?,
        arabicSubUrl: String?
    ) -> Unit,
    onResetCmsOverrides: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTelevision = rememberIsTelevision()
    val strings = LocalToonStrings.current
    val settings = uiState.settings

    var cmsUrlDraft by remember(settings.remoteCmsUrl) { mutableStateOf(settings.remoteCmsUrl) }
    var showAddSeriesDialog by remember { mutableStateOf(false) }
    var showAddEpisodeDialog by remember { mutableStateOf(false) }
    var showAttachTrackDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val metrics = computeAdaptiveMetrics(maxWidth, isTelevision)
        val hp = metrics.horizontalPadding

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_screen"),
            contentPadding = PaddingValues(top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = hp)) {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = strings.settingsSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // 1. App Interface Language Selector (English, Hindi, Arabic with RTL)
            item {
                SettingsSectionCard(title = strings.appLanguageSection, horizontalPadding = hp) {
                    Text(strings.appLanguageLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(strings.appLanguageDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AppLanguage.entries) { lang ->
                            CategoryPill(
                                label = strings.languageDisplayName(lang),
                                selected = settings.appLanguage == lang,
                                onClick = { onSetAppLanguage(lang) },
                                modifier = Modifier.testTag("app_lang_${lang.code}")
                            )
                        }
                    }
                }
            }

            // 2. Player Language Defaults (English, Hindi, Arabic)
            item {
                SettingsSectionCard(title = strings.defaultLanguagePrefsSection, horizontalPadding = hp) {
                    Text(strings.defaultAudioLanguage, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries) { lang ->
                            CategoryPill(
                                label = strings.languageDisplayName(lang),
                                selected = settings.preferredAudioLanguage.equals(lang.code, ignoreCase = true),
                                onClick = { onSetPreferredAudio(lang.code) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    SettingsSwitchRow(
                        title = strings.enableSubtitlesDefault,
                        subtitle = strings.enableSubtitlesDefaultDesc,
                        checked = settings.subtitlesEnabled,
                        onCheckedChange = onSetSubtitlesEnabled
                    )

                    if (settings.subtitlesEnabled) {
                        Text(strings.defaultSubtitleLanguage, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppLanguage.entries) { lang ->
                                CategoryPill(
                                    label = strings.languageDisplayName(lang),
                                    selected = settings.preferredSubtitleLanguage.equals(lang.code, ignoreCase = true),
                                    onClick = { onSetPreferredSubtitle(lang.code) }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Playback & Offline-Friendly Settings
            item {
                SettingsSectionCard(title = strings.playbackOfflineSection, horizontalPadding = hp) {
                    SettingsSwitchRow(
                        title = strings.autoPlayNext,
                        subtitle = strings.autoPlayNextDesc,
                        checked = settings.autoPlayNextEpisode,
                        onCheckedChange = onSetAutoPlayNext
                    )
                    SettingsSwitchRow(
                        title = strings.wifiOnlyStreaming,
                        subtitle = strings.wifiOnlyStreamingDesc,
                        checked = settings.wifiOnlyStreaming,
                        onCheckedChange = onSetWifiOnly
                    )
                    SettingsSwitchRow(
                        title = strings.offlineFriendlyMode,
                        subtitle = strings.offlineFriendlyModeDesc,
                        checked = settings.offlineFriendlyMode,
                        onCheckedChange = onSetOfflineFriendly
                    )
                }
            }

            // 4. Accessibility & Fire TV Remote Navigation
            item {
                SettingsSectionCard(title = strings.accessibilitySection, horizontalPadding = hp) {
                    Text(strings.uiTextSizeLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            1.0f to strings.sizeStandard,
                            1.15f to strings.sizeLarge,
                            1.3f to strings.sizeExtraLarge
                        ).forEach { (scale, label) ->
                            CategoryPill(
                                label = label,
                                selected = settings.uiTextScale == scale,
                                onClick = { onSetUiTextScale(scale) }
                            )
                        }
                    }

                    Text(strings.subtitleTextSizeLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            1.0f to strings.sizeStandard,
                            1.2f to strings.sizeLarge,
                            1.45f to strings.sizeExtraLarge
                        ).forEach { (scale, label) ->
                            CategoryPill(
                                label = label,
                                selected = settings.subtitleTextScale == scale,
                                onClick = { onSetSubtitleTextScale(scale) }
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = strings.highContrastFocusTitle,
                        subtitle = strings.highContrastFocusDesc,
                        checked = settings.highContrastFocus,
                        onCheckedChange = onSetHighContrastFocus
                    )
                }
            }

            // 5. Content Management System (CMS)
            item {
                SettingsSectionCard(title = strings.cmsSectionTitle, horizontalPadding = hp) {
                    Text(
                        text = String.format(strings.cmsEnvSummaryFormat, uiState.environmentLabel, uiState.customCmsCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = EnchantedGold
                    )

                    Text(strings.catalogVisibilityFilter, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CatalogFilterMode.entries) { mode ->
                            CategoryPill(
                                label = strings.filterModeName(mode),
                                selected = settings.catalogFilterMode == mode,
                                onClick = { onSetCatalogFilter(mode) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = cmsUrlDraft,
                        onValueChange = { cmsUrlDraft = it },
                        label = { Text(strings.remoteCmsUrlLabel) },
                        placeholder = { Text("https://cms.toonworld.example/catalog.json") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onUpdateRemoteCmsUrl(cmsUrlDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = LuminousCyan, contentColor = ObsidianCanvas),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.syncRemoteCmsBtn, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAddSeriesDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.MovieCreation, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addSeriesBtn)
                        }
                        OutlinedButton(
                            onClick = { showAddEpisodeDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.AddCircleOutline, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addEpisodeBtn)
                        }
                    }

                    OutlinedButton(
                        onClick = { showAttachTrackDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.attachMediaBtn)
                    }

                    if (uiState.customCmsCount > 0) {
                        TextButton(
                            onClick = onResetCmsOverrides,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = CoralSpark)
                            Text(" ${strings.resetCmsBtn}", color = CoralSpark)
                        }
                    }
                }
            }
        }
    }

    if (showAddSeriesDialog) {
        AddSeriesDialog(
            onDismiss = { showAddSeriesDialog = false },
            onConfirm = { title, tagline, synopsis, category, artworkKey, thumbUrl ->
                onAddSeries(title, tagline, synopsis, category, artworkKey, thumbUrl)
                showAddSeriesDialog = false
            }
        )
    }

    if (showAddEpisodeDialog) {
        AddEpisodeDialog(
            seriesList = uiState.allSeries,
            onDismiss = { showAddEpisodeDialog = false },
            onConfirm = { seriesId, season, epNum, title, synopsis, duration, streamUrl, thumbUrl ->
                onAddEpisode(seriesId, season, epNum, title, synopsis, duration, streamUrl, thumbUrl)
                showAddEpisodeDialog = false
            }
        )
    }

    if (showAttachTrackDialog) {
        AttachMediaOrLanguageDialog(
            seriesList = uiState.allSeries,
            onDismiss = { showAttachTrackDialog = false },
            onConfirm = { epId, streamUrl, enAud, hiAud, arAud, enSub, hiSub, arSub ->
                onAttachStreamOrTrack(epId, streamUrl, enAud, hiAud, arAud, enSub, hiSub, arSub)
                showAttachTrackDialog = false
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        shape = RoundedCornerShape(20.dp),
        color = MidnightSurface,
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = LuminousCyan
                )
                content()
            }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianCanvas,
                checkedTrackColor = LuminousCyan,
                uncheckedTrackColor = ElevatedSlate
            )
        )
    }
}

@Composable
private fun AddSeriesDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, tagline: String, synopsis: String, category: CartoonCategory, artworkKey: String, thumbnailUrl: String?) -> Unit
) {
    val strings = LocalToonStrings.current
    var title by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var synopsis by remember { mutableStateOf("") }
    var thumbUrl by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CartoonCategory.ADVENTURE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(strings.createSeriesTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.seriesTitleLabel) }, singleLine = true)
                OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text(strings.taglineLabel) }, singleLine = true)
                OutlinedTextField(value = synopsis, onValueChange = { synopsis = it }, label = { Text(strings.synopsisLabel) }, maxLines = 3)
                OutlinedTextField(value = thumbUrl, onValueChange = { thumbUrl = it }, label = { Text(strings.thumbnailUrlLabel) }, singleLine = true)
                Text(strings.primaryCategoryLabel, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CartoonCategory.entries) { cat ->
                        CategoryPill(label = strings.categoryName(cat), selected = category == cat, onClick = { category = cat })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onConfirm(title, tagline, synopsis, category, "secret_kingdom", thumbUrl.takeIf { it.isNotBlank() })
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuminousCyan, contentColor = ObsidianCanvas)
            ) {
                Text(strings.createSeriesConfirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}

@Composable
private fun AddEpisodeDialog(
    seriesList: List<com.example.model.Series>,
    onDismiss: () -> Unit,
    onConfirm: (seriesId: String, season: Int, epNum: Int, title: String, synopsis: String, duration: Int, streamUrl: String?, thumbUrl: String?) -> Unit
) {
    val strings = LocalToonStrings.current
    val appLang = strings.language
    var selectedSeriesId by remember { mutableStateOf(seriesList.firstOrNull()?.id ?: "secret_kingdom") }
    var seasonText by remember { mutableStateOf("1") }
    var episodeNumText by remember { mutableStateOf("4") }
    var title by remember { mutableStateOf("") }
    var synopsis by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("22") }
    var streamUrl by remember { mutableStateOf("") }
    var thumbUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(strings.addEpisodeTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(seriesList) { s ->
                        CategoryPill(
                            label = s.localizedTitle(appLang),
                            selected = s.id == selectedSeriesId,
                            onClick = { selectedSeriesId = s.id }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = seasonText, onValueChange = { seasonText = it }, label = { Text(strings.seasonLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = episodeNumText, onValueChange = { episodeNumText = it }, label = { Text(strings.episodeNumLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = durationText, onValueChange = { durationText = it }, label = { Text(strings.minsLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.episodeTitleLabel) }, singleLine = true)
                OutlinedTextField(value = synopsis, onValueChange = { synopsis = it }, label = { Text(strings.synopsisLabel) }, maxLines = 2)
                OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text(strings.videoStreamUrlLabel) }, singleLine = true)
                OutlinedTextField(value = thumbUrl, onValueChange = { thumbUrl = it }, label = { Text(strings.thumbnailUrlLabel) }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onConfirm(
                        selectedSeriesId,
                        seasonText.toIntOrNull() ?: 1,
                        episodeNumText.toIntOrNull() ?: 1,
                        title,
                        synopsis,
                        durationText.toIntOrNull() ?: 22,
                        streamUrl.takeIf { it.isNotBlank() },
                        thumbUrl.takeIf { it.isNotBlank() }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuminousCyan, contentColor = ObsidianCanvas)
            ) {
                Text(strings.addEpisodeBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}

@Composable
private fun AttachMediaOrLanguageDialog(
    seriesList: List<com.example.model.Series>,
    onDismiss: () -> Unit,
    onConfirm: (
        episodeId: String,
        streamUrl: String?,
        englishAudioUrl: String?,
        hindiAudioUrl: String?,
        arabicAudioUrl: String?,
        englishSubUrl: String?,
        hindiSubUrl: String?,
        arabicSubUrl: String?
    ) -> Unit
) {
    val strings = LocalToonStrings.current
    val appLang = strings.language
    val allEpisodes = remember(seriesList) { seriesList.flatMap { it.allEpisodes } }
    var selectedEpId by remember { mutableStateOf(allEpisodes.firstOrNull()?.id ?: "") }
    var streamUrl by remember { mutableStateOf("") }
    var enAudio by remember { mutableStateOf("") }
    var hiAudio by remember { mutableStateOf("") }
    var arAudio by remember { mutableStateOf("") }
    var enSub by remember { mutableStateOf("") }
    var hiSub by remember { mutableStateOf("") }
    var arSub by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(strings.attachDialogTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(strings.pickEpisodeHint, style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allEpisodes) { ep ->
                        CategoryPill(
                            label = "S${ep.seasonNumber}E${ep.episodeNumber}: ${ep.localizedTitle(appLang)}",
                            selected = ep.id == selectedEpId,
                            onClick = { selectedEpId = ep.id }
                        )
                    }
                }
                OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text(strings.publishedVideoUrlLabel) }, singleLine = true)
                OutlinedTextField(value = enAudio, onValueChange = { enAudio = it }, label = { Text("English ${strings.audioTrackUrlHint}") }, singleLine = true)
                OutlinedTextField(value = hiAudio, onValueChange = { hiAudio = it }, label = { Text("हिन्दी ${strings.audioTrackUrlHint}") }, singleLine = true)
                OutlinedTextField(value = arAudio, onValueChange = { arAudio = it }, label = { Text("العربية ${strings.audioTrackUrlHint}") }, singleLine = true)
                OutlinedTextField(value = enSub, onValueChange = { enSub = it }, label = { Text("English ${strings.subtitleTrackUrlHint}") }, singleLine = true)
                OutlinedTextField(value = hiSub, onValueChange = { hiSub = it }, label = { Text("हिन्दी ${strings.subtitleTrackUrlHint}") }, singleLine = true)
                OutlinedTextField(value = arSub, onValueChange = { arSub = it }, label = { Text("العربية ${strings.subtitleTrackUrlHint}") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = selectedEpId.isNotBlank(),
                onClick = {
                    onConfirm(
                        selectedEpId,
                        streamUrl.takeIf { it.isNotBlank() },
                        enAudio.takeIf { it.isNotBlank() },
                        hiAudio.takeIf { it.isNotBlank() },
                        arAudio.takeIf { it.isNotBlank() },
                        enSub.takeIf { it.isNotBlank() },
                        hiSub.takeIf { it.isNotBlank() },
                        arSub.takeIf { it.isNotBlank() }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuminousCyan, contentColor = ObsidianCanvas)
            ) {
                Text(strings.saveAndApply)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}
