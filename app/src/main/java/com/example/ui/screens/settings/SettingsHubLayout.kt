package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import kotlinx.coroutines.delay

@Composable
internal fun SettingsHubLayout(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: SettingsHubCategory,
    onSelectCategory: (SettingsHubCategory) -> Unit,
    props: SettingsCategoryProps,
    modifier: Modifier = Modifier
) {
    val filters = props.filters
    val tabletListState = rememberLazyListState()
    val compactListState = rememberLazyListState()
    var highlightedCategory by remember { mutableStateOf<SettingsHubCategory?>(null) }

    val customState = com.example.security.LocalVaultCustomization.current
    val isSimpleMode = customState.isSimpleMode
    val hubCfg = customState.wave2.settingsHub
    val isDecoy = props.isDecoyActive
    val matchingCategories = remember(filters, isSimpleMode) {
        buildList {
            if (filters.showSecurityHub) add(SettingsHubCategory.SECURITY)
            if (filters.showGalleryHub) add(SettingsHubCategory.GALLERY)
            if (filters.showFileManagerHub) add(SettingsHubCategory.FILE_MANAGER)
            if (filters.showFarGalleryHub) add(SettingsHubCategory.FAR_GALLERY)
            if (filters.showStorageHub) add(SettingsHubCategory.STORAGE)
            if (filters.showBackupHub) add(SettingsHubCategory.BACKUP)
            if (filters.showAppearanceHub) add(SettingsHubCategory.APPEARANCE)
            if (filters.showPlaybackHub) add(SettingsHubCategory.PLAYBACK)
            if (filters.showBrowserHub) add(SettingsHubCategory.BROWSER)
            if (filters.showPrivacyHub) add(SettingsHubCategory.PRIVACY)
            if (filters.showLanguageHub) add(SettingsHubCategory.LANGUAGE)
            if (filters.showAboutHub) add(SettingsHubCategory.ABOUT)
        }.let { list ->
            if (isSimpleMode && filters.queryNormalized.isEmpty()) {
                list.filter { it in SIMPLE_MODE_SETTINGS_CATEGORIES }
            } else {
                list
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 600.dp

        LaunchedEffect(filters.queryNormalized, matchingCategories, isTablet) {
            val firstMatch = matchingCategories.firstOrNull()
            if (filters.queryNormalized.isNotEmpty() && firstMatch != null) {
                highlightedCategory = firstMatch
                val state = if (isTablet) tabletListState else compactListState
                val targetIndex = if (isTablet) 0 else 2
                state.animateScrollToItem(targetIndex)
                delay(1300L)
                highlightedCategory = null
            } else {
                highlightedCategory = null
            }
        }

        if (isTablet) {
            val visibleCategories = remember(props.isDecoyActive, isSimpleMode) {
                SettingsHubCategory.entries.filter { cat ->
                    val decoyOk = !props.isDecoyActive ||
                        (cat != SettingsHubCategory.FAR_GALLERY && cat != SettingsHubCategory.BACKUP)
                    val modeOk = !isSimpleMode || cat in SIMPLE_MODE_SETTINGS_CATEGORIES
                    decoyOk && modeOk
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsCategoryRail(
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    visibleCategories = visibleCategories,
                    selectedCategory = selectedCategory,
                    isQueryEmpty = filters.queryNormalized.isEmpty(),
                    onSelectCategory = { cat -> onSearchQueryChange(""); onSelectCategory(cat) }
                )
                LazyColumn(
                    state = tabletListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "tablet_ux_mode_card") { SettingsExperienceModeCard() }
                    if (filters.queryNormalized.isEmpty() && hubCfg.pinnedCardIds.isNotEmpty()) {
                        item(key = "tablet_pinned_cards") {
                            PinnedSettingsCardsSection(
                                pinnedCardIds = hubCfg.pinnedCardIds,
                                isDecoy = isDecoy,
                                onMessage = { props.viewModel.messenger.show(it) }
                            )
                        }
                    }
                    if (filters.queryNormalized.isNotEmpty()) {
                        if (matchingCategories.isEmpty()) {
                            item { EmptySearchCard(onClear = { onSearchQueryChange("") }) }
                        } else {
                            matchingCategories.forEach { cat ->
                                item(key = "tablet_${cat.name}") {
                                    SettingsCategoryContent(
                                        cat = cat,
                                        forceExpanded = true,
                                        isHighlighted = highlightedCategory == cat,
                                        props = props
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "tablet_selected_${selectedCategory.name}") {
                            SettingsCategoryContent(
                                cat = selectedCategory,
                                forceExpanded = true,
                                isHighlighted = false,
                                props = props
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }
        } else {
            LazyColumn(
                state = compactListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Dimens.EdgeMargin),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "compact_top_spacer") { Spacer(modifier = Modifier.height(4.dp)) }
                if (hubCfg.showSettingsSearch || searchQuery.isNotEmpty()) {
                item(key = "compact_search_field") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input"),
                        placeholder = {
                            Text(
                                stringResource(R.string.settings_search_placeholder),
                                color = VColor.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextSecondary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close), tint = VColor.TextSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1)
                    )
                }
                }
                if (filters.queryNormalized.isEmpty()) {
                    item(key = "compact_ux_mode_card") { SettingsExperienceModeCard() }
                    if (hubCfg.pinnedCardIds.isNotEmpty()) {
                        item(key = "compact_pinned_cards") {
                            PinnedSettingsCardsSection(
                                pinnedCardIds = hubCfg.pinnedCardIds,
                                isDecoy = isDecoy,
                                onMessage = { props.viewModel.messenger.show(it) }
                            )
                        }
                    }
                }
                if (matchingCategories.isEmpty()) {
                    item(key = "compact_empty") { EmptySearchCard(onClear = { onSearchQueryChange("") }) }
                } else {
                    matchingCategories.forEach { cat ->
                        item(key = "compact_${cat.name}") {
                            SettingsCategoryContent(
                                cat = cat,
                                forceExpanded = hubCfg.flatListLayout,
                                isHighlighted = highlightedCategory == cat,
                                props = props
                            )
                        }
                    }
                }
                item(key = "compact_bottom_spacer") { Spacer(modifier = Modifier.height(84.dp)) }
            }
        }
    }
}

@Composable
internal fun SettingsGroupCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassPanel(radius = 20.dp, modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = VColor.AccentSolid,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            content()
        }
    }
}

@Composable
private fun PinnedSettingsCardsSection(
    pinnedCardIds: Set<String>,
    isDecoy: Boolean,
    onMessage: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (com.example.security.SettingsHubConfig.PIN_PRESETS in pinnedCardIds) {
            ThemePresetsAndAtmosphereCard(onMessage = onMessage)
        }
        if (com.example.security.SettingsHubConfig.PIN_COLOR_STUDIO in pinnedCardIds) {
            ColorHexStudioCard(onMessage = onMessage)
        }
        if (com.example.security.SettingsHubConfig.PIN_TABS_ICONS in pinnedCardIds) {
            TabsAndIconsCustomizationCard()
        }
        if (com.example.security.SettingsHubConfig.PIN_SCREEN_LAYOUTS in pinnedCardIds) {
            ScreenLayoutsCustomizationCard()
        }
        if (com.example.security.SettingsHubConfig.PIN_DISGUISE_SKINS in pinnedCardIds) {
            DisguiseSkinsAndGesturesCard(isDecoyActive = isDecoy)
        }
    }
}
