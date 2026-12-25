package com.example.ui.discovery

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.clipboard.ClipboardSuggestion
import com.example.core.FormatUtils
import com.example.core.InputClassification
import com.example.core.MediaPlatform
import com.example.core.SearchResultItem
import com.example.data.backend.BackendDiagnostics
import com.example.data.local.SearchHistoryEntity
import com.example.ui.DiscoveryTab
import com.example.ui.InspectUiState
import com.example.ui.SearchResultsUiState
import com.example.ui.components.PlatformPill
import com.example.ui.components.VybeBrandMark
import com.example.ui.components.VybeEmptyState
import com.example.ui.components.VybeErrorBanner
import com.example.ui.components.VybeMediaThumbnail
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBorder
import com.example.ui.theme.VybeError
import com.example.ui.theme.VybeInfo
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeSuccess
import com.example.ui.theme.VybeSurface
import com.example.ui.theme.VybeSurfaceElevated
import com.example.ui.theme.VybeTextMuted
import com.example.ui.theme.VybeTextSecondary

@Composable
fun DiscoveryScreen(
    selectedTab: DiscoveryTab,
    searchInput: String,
    classification: InputClassification,
    inspectState: InspectUiState,
    searchResultsState: SearchResultsUiState,
    history: List<SearchHistoryEntity>,
    diagnostics: BackendDiagnostics,
    clipboardSuggestion: ClipboardSuggestion?,
    onSelectTab: (DiscoveryTab) -> Unit,
    onInputChange: (String) -> Unit,
    onSubmit: (String?, String) -> Unit,
    onPaste: () -> Unit,
    onOpenClipboardSheet: () -> Unit,
    onDismissInspectError: () -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenConverter: () -> Unit,
    onImportSubtitle: (android.net.Uri) -> Unit,
    onResultClick: (SearchResultItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VybeBackground),
    ) {
        // Atmospheric upper background artwork matching VYBE brand mood
        val previewPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_hero_atmosphere)
        } else {
            null
        }
        AsyncImage(
            model = R.drawable.img_hero_atmosphere,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to VybeBackground.copy(alpha = 0.25f),
                            0.45f to VybeBackground.copy(alpha = 0.55f),
                            0.85f to VybeBackground.copy(alpha = 0.94f),
                            1.0f to VybeBackground,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            // Top Discovery Tabs: Search | YouTube | Music | More | Sub
            DiscoveryTopTabs(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "discovery_tab_content",
                modifier = Modifier.weight(1f),
            ) { tab ->
                when (tab) {
                    DiscoveryTab.SEARCH -> SearchLandingContent(
                        searchInput = searchInput,
                        classification = classification,
                        inspectState = inspectState,
                        searchResultsState = searchResultsState,
                        history = history,
                        diagnostics = diagnostics,
                        clipboardSuggestion = clipboardSuggestion,
                        onInputChange = onInputChange,
                        onSubmit = { override -> onSubmit(override, "youtube") },
                        onPaste = onPaste,
                        onOpenClipboardSheet = onOpenClipboardSheet,
                        onDismissInspectError = onDismissInspectError,
                        onDeleteHistory = onDeleteHistory,
                        onClearHistory = onClearHistory,
                        onSelectTab = onSelectTab,
                        onOpenSettings = onOpenSettings,
                        onOpenConverter = onOpenConverter,
                        onResultClick = onResultClick,
                    )

                    DiscoveryTab.YOUTUBE -> SourceSearchContent(
                        sourceKey = "youtube",
                        title = "YouTube",
                        subtitle = "Search videos, inspect playlists, and choose real available qualities via yt-dlp.",
                        searchInput = searchInput,
                        searchResultsState = searchResultsState,
                        diagnostics = diagnostics,
                        onInputChange = onInputChange,
                        onSearch = { onSubmit(searchInput, "youtube") },
                        onPaste = onPaste,
                        onOpenSettings = onOpenSettings,
                        onResultClick = onResultClick,
                    )

                    DiscoveryTab.MUSIC -> SourceSearchContent(
                        sourceKey = "music",
                        title = "Music",
                        subtitle = "Discover audio tracks and extract M4A, AAC, MP3, FLAC, WAV, or OPUS.",
                        searchInput = searchInput,
                        searchResultsState = searchResultsState,
                        diagnostics = diagnostics,
                        onInputChange = onInputChange,
                        onSearch = { onSubmit(searchInput, "music") },
                        onPaste = onPaste,
                        onOpenSettings = onOpenSettings,
                        onResultClick = onResultClick,
                    )

                    DiscoveryTab.MORE -> MoreSourcesContent(
                        diagnostics = diagnostics,
                        onSelectPlatformExample = { hint ->
                            onInputChange(hint)
                            onSelectTab(DiscoveryTab.SEARCH)
                        },
                        onOpenConverter = onOpenConverter,
                        onOpenSettings = onOpenSettings,
                    )

                    DiscoveryTab.SUB -> SubtitlesDiscoveryContent(
                        searchInput = searchInput,
                        diagnostics = diagnostics,
                        onInputChange = onInputChange,
                        onInspectSubtitleUrl = { onSubmit(searchInput, "subtitles") },
                        onPaste = onPaste,
                        onImportSubtitle = onImportSubtitle,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoveryTopTabs(
    selectedTab: DiscoveryTab,
    onSelectTab: (DiscoveryTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiscoveryTab.entries.forEach { tab ->
            val active = tab == selectedTab
            val indicatorWidth by animateDpAsState(
                targetValue = if (active) 22.dp else 0.dp,
                animationSpec = spring(),
                label = "tab_indicator",
            )
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("top_tab_${tab.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (active) MaterialTheme.colorScheme.onBackground else VybeTextSecondary,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(indicatorWidth)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(VybeAccent),
                )
            }
        }
    }
}

@Composable
private fun SearchLandingContent(
    searchInput: String,
    classification: InputClassification,
    inspectState: InspectUiState,
    searchResultsState: SearchResultsUiState,
    history: List<SearchHistoryEntity>,
    diagnostics: BackendDiagnostics,
    clipboardSuggestion: ClipboardSuggestion?,
    onInputChange: (String) -> Unit,
    onSubmit: (String?) -> Unit,
    onPaste: () -> Unit,
    onOpenClipboardSheet: () -> Unit,
    onDismissInspectError: () -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onSelectTab: (DiscoveryTab) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenConverter: () -> Unit,
    onResultClick: (SearchResultItem) -> Unit,
) {
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Centered VYBE Brand Identity
        item {
            Spacer(Modifier.height(26.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VybeBrandMark()
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Paste a link or search supported media",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VybeTextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(26.dp))
        }

        // Large centered Snaptube-inspired search/download field with yellow circular action
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            ) {
                VybeUniversalSearchBar(
                    value = searchInput,
                    onValueChange = onInputChange,
                    classification = classification,
                    isLoading = inspectState is InspectUiState.Loading || searchResultsState is SearchResultsUiState.Loading,
                    onPaste = onPaste,
                    onSubmit = {
                        focusManager.clearFocus()
                        onSubmit(null)
                    },
                )

                Spacer(Modifier.height(10.dp))

                // Real-time input recognition + engine status row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    InputRecognitionPill(classification = classification)
                    EngineQuickStatusPill(
                        diagnostics = diagnostics,
                        onClick = onOpenSettings,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        // Clipboard detection indicator pill (non-intrusive)
        if (clipboardSuggestion != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .clickable(onClick = onOpenClipboardSheet)
                        .testTag("clipboard_indicator_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, VybeAccent.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            tint = VybeAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Link ready in clipboard • ${clipboardSuggestion.platform.displayName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = clipboardSuggestion.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = VybeTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open clipboard suggestion",
                            tint = VybeAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        // Inline Inspect Error Banner
        if (inspectState is InspectUiState.Error) {
            item {
                VybeErrorBanner(
                    error = inspectState.error,
                    onConfigureBackend = onOpenSettings,
                    onDismiss = onDismissInspectError,
                    modifier = Modifier.widthIn(max = 600.dp),
                )
                Spacer(Modifier.height(14.dp))
            }
        }

        // Live search results if user ran a query from Search
        if (searchResultsState is SearchResultsUiState.Error) {
            item {
                VybeErrorBanner(
                    error = searchResultsState.error,
                    onConfigureBackend = onOpenSettings,
                    modifier = Modifier.widthIn(max = 600.dp),
                )
                Spacer(Modifier.height(14.dp))
            }
        }

        if (searchResultsState is SearchResultsUiState.Success && searchResultsState.items.isNotEmpty()) {
            item {
                SectionHeaderRow(title = "Results for \"${searchResultsState.query}\"")
                Spacer(Modifier.height(8.dp))
            }
            items(searchResultsState.items, key = { it.id }) { item ->
                SearchResultCard(
                    item = item,
                    onClick = { onResultClick(item) },
                    modifier = Modifier.widthIn(max = 600.dp),
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        // Supported Sources horizontal strip
        item {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            ) {
                SectionHeaderRow(title = "Supported Sources")
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlatformPill("DIR", "Direct HTTP", isActive = true, onClick = {
                        onInputChange("https://")
                    })
                    PlatformPill("YT", "YouTube", onClick = { onSelectTab(DiscoveryTab.YOUTUBE) })
                    PlatformPill("YTM", "Music", onClick = { onSelectTab(DiscoveryTab.MUSIC) })
                    PlatformPill("TT", "TikTok", onClick = { onSelectTab(DiscoveryTab.MORE) })
                    PlatformPill("IG", "Instagram", onClick = { onSelectTab(DiscoveryTab.MORE) })
                    PlatformPill("X", "X", onClick = { onSelectTab(DiscoveryTab.MORE) })
                    PlatformPill("VM", "Vimeo", onClick = { onSelectTab(DiscoveryTab.MORE) })
                    PlatformPill("SC", "SoundCloud", onClick = { onSelectTab(DiscoveryTab.MORE) })
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        // Quick Studio Shortcut row (Converter & Subtitles)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickToolCard(
                    icon = Icons.Rounded.Transform,
                    title = "Convert Local",
                    subtitle = "MediaCodec / FFmpeg",
                    onClick = onOpenConverter,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_convert_card"),
                )
                QuickToolCard(
                    icon = Icons.Rounded.Subtitles,
                    title = "Subtitles",
                    subtitle = "SRT • VTT • ASS",
                    onClick = { onSelectTab(DiscoveryTab.SUB) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_sub_card"),
                )
            }
            Spacer(Modifier.height(22.dp))
        }

        // Recent Searches
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            ) {
                SectionHeaderRow(
                    title = "Recent Searches",
                    actionLabel = if (history.isNotEmpty()) "Clear" else null,
                    onAction = if (history.isNotEmpty()) onClearHistory else null,
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        if (history.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = VybeSurface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, VybeBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = VybeTextMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Your inspected links and queries will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VybeTextSecondary,
                        )
                    }
                }
            }
        } else {
            items(history, key = { it.id }) { entry ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(bottom = 8.dp)
                        .clickable { onSubmit(entry.query) },
                    shape = RoundedCornerShape(14.dp),
                    color = VybeSurface,
                    border = BorderStroke(1.dp, VybeBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (entry.isUrl) Icons.Rounded.Link else Icons.Rounded.Search,
                            contentDescription = null,
                            tint = if (entry.isUrl) VybeAccent else VybeTextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.query,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${entry.platformCode} • ${FormatUtils.formatRelativeTime(entry.timestamp)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VybeTextMuted,
                            )
                        }
                        IconButton(onClick = { onDeleteHistory(entry.query) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove history item",
                                tint = VybeTextMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun VybeUniversalSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    classification: InputClassification,
    isLoading: Boolean,
    onPaste: () -> Unit,
    onSubmit: () -> Unit,
) {
    val isUrl = classification is InputClassification.ValidUrl
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(),
        label = "search_btn_scale",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
        shape = CircleShape,
        color = VybeSurface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                classification is InputClassification.InvalidOrBlockedUrl -> VybeError.copy(alpha = 0.7f)
                isUrl -> VybeAccent.copy(alpha = 0.65f)
                else -> VybeBorder
            },
        ),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isUrl) Icons.Rounded.Link else Icons.Rounded.Search,
                contentDescription = null,
                tint = if (isUrl) VybeAccent else VybeTextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = "Paste URL or search media…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = VybeTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    cursorBrush = SolidColor(VybeAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("universal_search_input"),
                )
            }

            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.testTag("clear_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear input",
                        tint = VybeTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = VybeSurfaceElevated,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onPaste)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                        .testTag("paste_url_button"),
                ) {
                    Text(
                        text = "Paste",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.width(6.dp))
            }

            // Iconic yellow circular action button
            Box(
                modifier = Modifier
                    .scale(buttonScale)
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(VybeAccent)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = !isLoading,
                        onClick = onSubmit,
                    )
                    .testTag("search_action_button"),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = VybeOnAccent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (isUrl) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Search,
                        contentDescription = if (isUrl) "Inspect media URL" else "Search media",
                        tint = VybeOnAccent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun InputRecognitionPill(classification: InputClassification) {
    val (icon, label, color) = when (classification) {
        is InputClassification.ValidUrl -> {
            val tag = if (classification.isDirectMedia) {
                "${classification.platform.displayName} • Local HTTP"
            } else {
                "${classification.platform.displayName}${if (classification.isPlaylist) " Playlist" else ""} • Cloud yt-dlp"
            }
            Triple(Icons.Rounded.Link, tag, if (classification.isDirectMedia) VybeSuccess else VybeInfo)
        }
        is InputClassification.InvalidOrBlockedUrl -> {
            Triple(Icons.Rounded.WarningAmber, "Blocked / invalid URL", VybeError)
        }
        is InputClassification.SearchQuery -> {
            Triple(Icons.Rounded.Search, "Auto-detect URL or search", VybeTextSecondary)
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EngineQuickStatusPill(
    diagnostics: BackendDiagnostics,
    onClick: () -> Unit,
) {
    val isOnline = diagnostics.isOnline
    Surface(
        shape = CircleShape,
        color = VybeSurface,
        border = BorderStroke(1.dp, VybeBorder),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("engine_status_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.Bolt,
                contentDescription = null,
                tint = if (isOnline) VybeSuccess else VybeAccent,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = if (isOnline) "Cloud Ready" else "Local Mode",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun QuickToolCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = VybeSurface,
        border = BorderStroke(1.dp, VybeBorder),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = VybeAccent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = VybeTextSecondary,
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (actionLabel != null && onAction != null) {
            Surface(
                color = Color.Transparent,
                modifier = Modifier
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = VybeAccent,
                )
            }
        }
    }
}

@Composable
private fun SourceSearchContent(
    sourceKey: String,
    title: String,
    subtitle: String,
    searchInput: String,
    searchResultsState: SearchResultsUiState,
    diagnostics: BackendDiagnostics,
    onInputChange: (String) -> Unit,
    onSearch: () -> Unit,
    onPaste: () -> Unit,
    onOpenSettings: () -> Unit,
    onResultClick: (SearchResultItem) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
    ) {
        item {
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (sourceKey == "music") Icons.Rounded.GraphicEq else Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        tint = VybeAccent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = VybeTextSecondary,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            VybeUniversalSearchBar(
                value = searchInput,
                onValueChange = onInputChange,
                classification = com.example.core.UrlAnalyzer.classify(searchInput),
                isLoading = searchResultsState is SearchResultsUiState.Loading,
                onPaste = onPaste,
                onSubmit = onSearch,
            )
            Spacer(Modifier.height(18.dp))
        }

        if (searchResultsState is SearchResultsUiState.Error) {
            item {
                VybeErrorBanner(
                    error = searchResultsState.error,
                    onConfigureBackend = onOpenSettings,
                )
            }
        } else if (searchResultsState is SearchResultsUiState.Success && searchResultsState.source == sourceKey) {
            items(searchResultsState.items, key = { it.id }) { item ->
                SearchResultCard(item = item, onClick = { onResultClick(item) })
                Spacer(Modifier.height(10.dp))
            }
        } else if (!diagnostics.isOnline) {
            item {
                VybeEmptyState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Connect VYBE Cloud Engine",
                    message = "Live $title discovery and yt-dlp extraction run on your configured FastAPI backend. No simulated or fake results are shown.",
                    actionLabel = "Configure Server",
                    onAction = onOpenSettings,
                )
            }
        } else {
            item {
                VybeEmptyState(
                    icon = if (sourceKey == "music") Icons.Rounded.MusicNote else Icons.Rounded.Search,
                    title = "Search $title",
                    message = "Enter a song, creator, or paste a direct URL above to inspect live formats.",
                )
            }
        }
    }
}

@Composable
private fun MoreSourcesContent(
    diagnostics: BackendDiagnostics,
    onSelectPlatformExample: (String) -> Unit,
    onOpenConverter: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val sources = remember {
        listOf(
            Triple(MediaPlatform.DIRECT_VIDEO, "Direct HTTP / HTTPS", "MP4, MKV, WEBM, MOV, MP3, M4A, WAV — local resumable downloads"),
            Triple(MediaPlatform.YOUTUBE, "YouTube & Shorts", "Requires Cloud yt-dlp • video, audio, playlists & subtitles"),
            Triple(MediaPlatform.TIKTOK, "TikTok", "Requires Cloud yt-dlp • public short-form video extraction"),
            Triple(MediaPlatform.INSTAGRAM, "Instagram", "Requires Cloud yt-dlp • public reels & posts"),
            Triple(MediaPlatform.FACEBOOK, "Facebook", "Requires Cloud yt-dlp • public videos & subtitles"),
            Triple(MediaPlatform.X_TWITTER, "X (Twitter)", "Requires Cloud yt-dlp • public video posts"),
            Triple(MediaPlatform.VIMEO, "Vimeo", "Requires Cloud yt-dlp • HD streams & captions"),
            Triple(MediaPlatform.SOUNDCLOUD, "SoundCloud", "Requires Cloud yt-dlp • audio tracks & playlists"),
            Triple(MediaPlatform.TWITCH, "Twitch", "Requires Cloud yt-dlp • clips & public VODs"),
            Triple(MediaPlatform.REDDIT, "Reddit", "Requires Cloud yt-dlp • public video posts"),
            Triple(MediaPlatform.BANDCAMP, "Bandcamp", "Requires Cloud yt-dlp • audio & album sets"),
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "Supported Sources",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "VYBE routes direct links to the Local Engine and extractor platforms to your Cloud yt-dlp backend.",
                style = MaterialTheme.typography.bodySmall,
                color = VybeTextSecondary,
            )
            Spacer(Modifier.height(6.dp))
        }

        items(sources, key = { it.first.name }) { (platform, name, desc) ->
            val available = platform.supportsLocalDirect || diagnostics.isOnline
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectPlatformExample("https://") },
                shape = RoundedCornerShape(16.dp),
                color = VybeSurface,
                border = BorderStroke(1.dp, VybeBorder),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (available) MaterialTheme.colorScheme.primaryContainer else VybeSurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = platform.badgeCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (available) VybeAccent else VybeTextSecondary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
                    }
                    Text(
                        text = if (platform.supportsLocalDirect) "LOCAL" else if (diagnostics.isOnline) "READY" else "CLOUD",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (available) VybeSuccess else VybeTextMuted,
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VybeBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Backend Status", color = MaterialTheme.colorScheme.onBackground)
                }
                Button(
                    onClick = onOpenConverter,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Converter")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SubtitlesDiscoveryContent(
    searchInput: String,
    diagnostics: BackendDiagnostics,
    onInputChange: (String) -> Unit,
    onInspectSubtitleUrl: () -> Unit,
    onPaste: () -> Unit,
    onImportSubtitle: (android.net.Uri) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val subPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onImportSubtitle) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Subtitles Studio",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Download direct .SRT, .VTT, or .ASS subtitle URLs, extract captions via Cloud yt-dlp, or import local subtitle files.",
                style = MaterialTheme.typography.bodySmall,
                color = VybeTextSecondary,
            )
        }
        item {
            VybeUniversalSearchBar(
                value = searchInput,
                onValueChange = onInputChange,
                classification = com.example.core.UrlAnalyzer.classify(searchInput),
                isLoading = false,
                onPaste = onPaste,
                onSubmit = onInspectSubtitleUrl,
            )
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = VybeSurface,
                border = BorderStroke(1.dp, VybeBorder),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = VybeAccent)
                        Text("Import Local Subtitle File", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Text(
                        text = "Uses Android Storage Access Framework — zero broad storage permissions required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VybeTextSecondary,
                    )
                    Button(
                        onClick = { subPicker.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("import_subtitle_button"),
                    ) {
                        Text("Browse SRT / VTT / ASS")
                    }
                }
            }
        }
        if (!diagnostics.isOnline) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = VybeSurface,
                    border = BorderStroke(1.dp, VybeBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, tint = VybeInfo)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Direct subtitle links work locally", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                            Text("Platform auto-captions require your FastAPI backend.", style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
                        }
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, VybeBorder),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Server", color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    item: SearchResultItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = VybeSurface,
        border = BorderStroke(1.dp, VybeBorder),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            VybeMediaThumbnail(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                modifier = Modifier.size(width = 88.dp, height = 58.dp),
                cornerRadiusDp = 10,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append(item.creator)
                        if (item.durationSec > 0) append(" • ${FormatUtils.formatDurationSeconds(item.durationSec)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VybeTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
