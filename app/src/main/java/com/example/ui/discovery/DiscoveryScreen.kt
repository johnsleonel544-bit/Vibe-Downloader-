package com.example.ui.discovery

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.clipboard.ClipboardSuggestion
import com.example.core.FormatUtils
import com.example.core.InputClassification
import com.example.core.SearchResultItem
import com.example.core.UrlAnalyzer
import com.example.data.backend.BackendDiagnostics
import com.example.data.local.SearchHistoryEntity
import com.example.ui.DiscoveryTab
import com.example.ui.FeedUiState
import com.example.ui.InspectUiState
import com.example.ui.SearchResultsUiState
import com.example.ui.components.VybeEmptyState
import com.example.ui.components.VybeErrorBanner
import com.example.ui.components.VybeMediaThumbnail
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBorder
import com.example.ui.theme.VybeError
import com.example.ui.theme.VybeOnAccent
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
    youtubeFeedState: FeedUiState,
    musicFeedState: FeedUiState,
    history: List<SearchHistoryEntity>,
    diagnostics: BackendDiagnostics,
    clipboardSuggestion: ClipboardSuggestion?,
    githubRepoUrl: String,
    onSelectTab: (DiscoveryTab) -> Unit,
    onInputChange: (String) -> Unit,
    onSubmit: (String?, String) -> Unit,
    onPaste: () -> Unit,
    onOpenClipboardSheet: () -> Unit,
    onDismissInspectError: () -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onRefreshYoutubeFeed: () -> Unit,
    onRefreshMusicFeed: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenConverter: () -> Unit,
    onOpenGitHub: (String) -> Unit,
    onImportSubtitle: (android.net.Uri) -> Unit,
    onResultClick: (SearchResultItem, Boolean) -> Unit,
    onQuickDownloadResult: (SearchResultItem, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VybeBackground),
    ) {
        // Subtle social-platform mosaic backdrop shown only on Search landing (matches Image 2)
        if (selectedTab == DiscoveryTab.SEARCH) {
            SearchBackdropMosaic(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            // Preserved Top Discovery Tabs: Search | YouTube | Music | More | Sub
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
                        clipboardSuggestion = clipboardSuggestion,
                        onInputChange = onInputChange,
                        onSubmit = { override -> onSubmit(override, "youtube") },
                        onPaste = onPaste,
                        onOpenClipboardSheet = onOpenClipboardSheet,
                        onDismissInspectError = onDismissInspectError,
                        onDeleteHistory = onDeleteHistory,
                        onClearHistory = onClearHistory,
                        onOpenSettings = onOpenSettings,
                        onResultClick = { item -> onResultClick(item, false) },
                    )

                    DiscoveryTab.YOUTUBE -> YouTubeFeedContent(
                        searchInput = searchInput,
                        feedState = youtubeFeedState,
                        searchResultsState = searchResultsState,
                        onInputChange = onInputChange,
                        onSearch = { onSubmit(searchInput, "youtube") },
                        onPaste = onPaste,
                        onRefresh = onRefreshYoutubeFeed,
                        onResultClick = onResultClick,
                        onQuickDownload = { item -> onQuickDownloadResult(item, false) },
                    )

                    DiscoveryTab.MUSIC -> MusicFeedContent(
                        searchInput = searchInput,
                        feedState = musicFeedState,
                        searchResultsState = searchResultsState,
                        onInputChange = onInputChange,
                        onSearch = { onSubmit(searchInput, "music") },
                        onPaste = onPaste,
                        onRefresh = onRefreshMusicFeed,
                        onResultClick = { item -> onResultClick(item, false) },
                        onQuickDownload = { item -> onQuickDownloadResult(item, true) },
                    )

                    DiscoveryTab.MORE -> MorePlatformsContent(
                        githubRepoUrl = githubRepoUrl,
                        onGoToSearchWithHint = {
                            onInputChange("")
                            onSelectTab(DiscoveryTab.SEARCH)
                        },
                        onOpenConverter = onOpenConverter,
                        onOpenGitHub = onOpenGitHub,
                        onOpenSettings = onOpenSettings,
                    )

                    DiscoveryTab.SUB -> SubtitlesDiscoveryContent(
                        searchInput = searchInput,
                        onInputChange = onInputChange,
                        onInspectSubtitleUrl = { onSubmit(searchInput, "subtitles") },
                        onPaste = onPaste,
                        onImportSubtitle = onImportSubtitle,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBackdropMosaic(modifier: Modifier = Modifier) {
    val tiles = remember {
        listOf(
            Triple(Color(0xFF1877F2), Icons.Outlined.PlayArrow, "f"),
            Triple(Color(0xFFFF0000), Icons.Outlined.PlayArrow, ""),
            Triple(Color(0xFF25D366), Icons.Outlined.ChatBubbleOutline, ""),
            Triple(Color(0xFFE1306C), Icons.Outlined.CameraAlt, ""),
            Triple(Color(0xFF1DA1F2), Icons.Outlined.Share, ""),
            Triple(Color(0xFFE60023), Icons.Outlined.PushPin, ""),
            Triple(Color(0xFF69C9D0), Icons.Outlined.MusicNote, ""),
            Triple(Color(0xFFFF9800), Icons.Outlined.Download, ""),
            Triple(Color(0xFF8B5CF6), Icons.Outlined.PlayArrow, ""),
        )
    }

    Box(modifier = modifier.clip(RoundedCornerShape(0.dp))) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-24).dp)
                .rotate(-14f)
                .scale(1.22f)
                .alpha(0.18f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            repeat(3) { rowIdx ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(4) { colIdx ->
                        val tile = tiles[(rowIdx * 4 + colIdx) % tiles.size]
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(tile.first),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (tile.third.isNotEmpty()) {
                                Text(
                                    text = tile.third,
                                    color = Color.White,
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            } else {
                                Icon(
                                    imageVector = tile.second,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to VybeBackground.copy(alpha = 0.25f),
                            0.42f to VybeBackground.copy(alpha = 0.68f),
                            0.85f to VybeBackground.copy(alpha = 0.96f),
                            1.0f to VybeBackground,
                        ),
                    ),
                ),
        )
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
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiscoveryTab.entries.forEach { tab ->
            val active = tab == selectedTab
            val indicatorWidth by animateDpAsState(
                targetValue = if (active) 24.dp else 0.dp,
                animationSpec = spring(),
                label = "tab_indicator",
            )
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 13.dp, vertical = 12.dp)
                    .testTag("top_tab_${tab.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = if (active) Color.White else VybeTextSecondary,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
                Spacer(Modifier.height(5.dp))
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
    clipboardSuggestion: ClipboardSuggestion?,
    onInputChange: (String) -> Unit,
    onSubmit: (String?) -> Unit,
    onPaste: () -> Unit,
    onOpenClipboardSheet: () -> Unit,
    onDismissInspectError: () -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onResultClick: (SearchResultItem) -> Unit,
) {
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Generous calm spacing + centered bold yellow VYBE wordmark (Image 2)
        item {
            Spacer(Modifier.height(104.dp))
            Text(
                text = "VYBE",
                color = VybeAccent,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.2).sp,
                ),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(30.dp))
        }

        // Single clean pill search bar with download arrow left & yellow circular button right
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
            ) {
                VybeHeroSearchBar(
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
            }
            Spacer(Modifier.height(18.dp))
        }

        // Subtle clipboard link pill when user has copied a media URL
        if (clipboardSuggestion != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .clickable(onClick = onOpenClipboardSheet)
                        .testTag("clipboard_indicator_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = VybeSurface.copy(alpha = 0.85f),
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
                                text = "Copied ${clipboardSuggestion.platform.displayName} link",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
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
                            contentDescription = "Inspect copied link",
                            tint = VybeAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        if (inspectState is InspectUiState.Error) {
            item {
                VybeErrorBanner(
                    error = inspectState.error,
                    onConfigureBackend = onOpenSettings,
                    onDismiss = onDismissInspectError,
                    modifier = Modifier.widthIn(max = 560.dp),
                )
                Spacer(Modifier.height(14.dp))
            }
        }

        if (searchResultsState is SearchResultsUiState.Error) {
            item {
                VybeErrorBanner(
                    error = searchResultsState.error,
                    onConfigureBackend = onOpenSettings,
                    modifier = Modifier.widthIn(max = 560.dp),
                )
                Spacer(Modifier.height(14.dp))
            }
        }

        if (searchResultsState is SearchResultsUiState.Success && searchResultsState.items.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Results for \"${searchResultsState.query}\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
            }
            items(searchResultsState.items, key = { it.id }) { item ->
                CompactMediaRow(
                    item = item,
                    onClick = { onResultClick(item) },
                    onDownloadClick = { onResultClick(item) },
                    modifier = Modifier.widthIn(max = 560.dp),
                )
            }
        } else if (history.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Recent",
                        style = MaterialTheme.typography.labelLarge,
                        color = VybeTextMuted,
                    )
                    Surface(
                        color = Color.Transparent,
                        modifier = Modifier
                            .clickable(onClick = onClearHistory)
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                    ) {
                        Text("Clear", style = MaterialTheme.typography.labelMedium, color = VybeTextSecondary)
                    }
                }
            }
            items(history.take(5), key = { it.id }) { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .clickable { onSubmit(entry.query) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (entry.isUrl) Icons.Rounded.Link else Icons.Rounded.History,
                        contentDescription = null,
                        tint = VybeTextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = entry.query,
                        style = MaterialTheme.typography.bodyMedium,
                        color = VybeTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onDeleteHistory(entry.query) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove recent search",
                            tint = VybeTextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun VybeHeroSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    classification: InputClassification,
    isLoading: Boolean,
    onPaste: () -> Unit,
    onSubmit: () -> Unit,
    hint: String = "Search or paste video link",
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
            .height(58.dp),
        shape = CircleShape,
        color = Color(0xFF191919),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                classification is InputClassification.InvalidOrBlockedUrl -> VybeError.copy(alpha = 0.7f)
                isUrl -> VybeAccent.copy(alpha = 0.65f)
                else -> Color(0xFF333333)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPaste,
                modifier = Modifier.testTag("paste_url_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = "Paste link",
                    tint = if (isUrl) VybeAccent else VybeTextSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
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
                        color = Color.White,
                        fontSize = 15.sp,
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
                        contentDescription = "Clear",
                        tint = VybeTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .scale(buttonScale)
                    .size(48.dp)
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
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (isUrl) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Search,
                        contentDescription = if (isUrl) "Open media" else "Search",
                        tint = VybeOnAccent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun YouTubeFeedContent(
    searchInput: String,
    feedState: FeedUiState,
    searchResultsState: SearchResultsUiState,
    onInputChange: (String) -> Unit,
    onSearch: () -> Unit,
    onPaste: () -> Unit,
    onRefresh: () -> Unit,
    onResultClick: (SearchResultItem, Boolean) -> Unit,
    onQuickDownload: (SearchResultItem) -> Unit,
) {
    val activeSearch = searchResultsState is SearchResultsUiState.Success && searchResultsState.source == "youtube"
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        // Compact search bar above edge-to-edge feed
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                VybeHeroSearchBar(
                    value = searchInput,
                    onValueChange = onInputChange,
                    classification = UrlAnalyzer.classify(searchInput),
                    isLoading = searchResultsState is SearchResultsUiState.Loading,
                    onPaste = onPaste,
                    onSubmit = {
                        focusManager.clearFocus()
                        onSearch()
                    },
                    hint = "Search YouTube or paste link",
                )
            }
        }

        if (activeSearch) {
            val items = (searchResultsState as SearchResultsUiState.Success).items
            items(items, key = { it.id }) { item ->
                YouTubeEdgeCard(
                    item = item,
                    onClick = { onResultClick(item, false) },
                    onDownloadClick = { onQuickDownload(item) },
                )
            }
        } else {
            when (feedState) {
                FeedUiState.Idle, FeedUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(color = VybeAccent, strokeWidth = 2.5.dp)
                                Text("Loading YouTube feed…", style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
                            }
                        }
                    }
                }
                is FeedUiState.Error -> {
                    item {
                        Box(modifier = Modifier.padding(16.dp)) {
                            VybeErrorBanner(
                                error = feedState.error,
                                onRetry = onRefresh,
                            )
                        }
                    }
                }
                is FeedUiState.Success -> {
                    val primary = feedState.items
                    val topTwo = primary.take(2)
                    val rest = primary.drop(2)

                    items(topTwo, key = { it.id }) { item ->
                        YouTubeEdgeCard(
                            item = item,
                            onClick = { onResultClick(item, false) },
                            onDownloadClick = { onQuickDownload(item) },
                        )
                    }

                    // 3-column vertical Shorts strip matching Image 3
                    if (feedState.shortsOrAlt.isNotEmpty()) {
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(feedState.shortsOrAlt, key = { "short_${it.id}" }) { shortItem ->
                                    Column(
                                        modifier = Modifier
                                            .width(122.dp)
                                            .clickable { onResultClick(shortItem, true) },
                                    ) {
                                        VybeMediaThumbnail(
                                            model = shortItem.thumbnailUrl,
                                            contentDescription = shortItem.title,
                                            cornerRadiusDp = 10,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(9f / 15f),
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = shortItem.title,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(rest, key = { it.id }) { item ->
                        YouTubeEdgeCard(
                            item = item,
                            onClick = { onResultClick(item, false) },
                            onDownloadClick = { onQuickDownload(item) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeEdgeCard(
    item: SearchResultItem,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(bottom = 14.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            VybeMediaThumbnail(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                cornerRadiusDp = 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
            // Bottom-right playlist/mix badge or duration matching Image 3
            if (item.isPlaylist || item.title.startsWith("Mix -", ignoreCase = true)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = "Playlist",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else if (item.durationSec > 0L) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = FormatUtils.formatDurationSeconds(item.durationSec),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = buildString {
                        append(item.creator.ifBlank { "YouTube" })
                        val views = FormatUtils.formatCompactCount(item.viewCount)
                        if (views.isNotEmpty()) append(" • $views views")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VybeTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDownloadClick) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = "Download ${item.title}",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun MusicFeedContent(
    searchInput: String,
    feedState: FeedUiState,
    searchResultsState: SearchResultsUiState,
    onInputChange: (String) -> Unit,
    onSearch: () -> Unit,
    onPaste: () -> Unit,
    onRefresh: () -> Unit,
    onResultClick: (SearchResultItem) -> Unit,
    onQuickDownload: (SearchResultItem) -> Unit,
) {
    var expandMixes by remember { mutableStateOf(false) }
    val activeSearch = searchResultsState is SearchResultsUiState.Success && searchResultsState.source == "music"
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                VybeHeroSearchBar(
                    value = searchInput,
                    onValueChange = onInputChange,
                    classification = UrlAnalyzer.classify(searchInput),
                    isLoading = searchResultsState is SearchResultsUiState.Loading,
                    onPaste = onPaste,
                    onSubmit = {
                        focusManager.clearFocus()
                        onSearch()
                    },
                    hint = "Search songs, artists, or paste link",
                )
            }
        }

        if (activeSearch) {
            val items = (searchResultsState as SearchResultsUiState.Success).items
            items(items, key = { it.id }) { item ->
                CompactMediaRow(
                    item = item,
                    onClick = { onResultClick(item) },
                    onDownloadClick = { onQuickDownload(item) },
                )
            }
        } else {
            when (feedState) {
                FeedUiState.Idle, FeedUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(color = VybeAccent, strokeWidth = 2.5.dp)
                                Text("Loading music feed…", style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
                            }
                        }
                    }
                }
                is FeedUiState.Error -> {
                    item {
                        Box(modifier = Modifier.padding(16.dp)) {
                            VybeErrorBanner(error = feedState.error, onRetry = onRefresh)
                        }
                    }
                }
                is FeedUiState.Success -> {
                    val songs = feedState.items
                    val mixes = feedState.shortsOrAlt

                    // Section 1: Song mixes (Image 4)
                    val visibleMixSongs = if (expandMixes) songs.take(8) else songs.take(4)
                    if (visibleMixSongs.isNotEmpty()) {
                        item {
                            MusicSectionHeading("Song mixes")
                        }
                        items(visibleMixSongs, key = { "mix_${it.id}" }) { item ->
                            CompactMediaRow(
                                item = item,
                                onClick = { onResultClick(item) },
                                onDownloadClick = { onQuickDownload(item) },
                            )
                        }
                        if (songs.size > 4) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandMixes = !expandMixes }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (expandMixes) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (expandMixes) "Show less" else "Show more",
                                        tint = VybeTextSecondary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Section 2: Listen again horizontal square-card carousel (Image 4)
                    if (mixes.isNotEmpty()) {
                        item {
                            MusicSectionHeading("Listen again")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(mixes.take(8), key = { "again_${it.id}" }) { item ->
                                    Column(
                                        modifier = Modifier
                                            .width(136.dp)
                                            .clickable { onResultClick(item) },
                                    ) {
                                        VybeMediaThumbnail(
                                            model = item.thumbnailUrl,
                                            contentDescription = item.title,
                                            cornerRadiusDp = 10,
                                            modifier = Modifier
                                                .size(136.dp),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = item.creator.ifBlank { "Music" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VybeTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(
                                                onClick = { onQuickDownload(item) },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Download,
                                                    contentDescription = "Download audio",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Section 3: Listen together
                    val listenTogether = songs.drop(4).take(4)
                    if (listenTogether.isNotEmpty()) {
                        item {
                            MusicSectionHeading("Listen together")
                        }
                        items(listenTogether, key = { "tog_${it.id}" }) { item ->
                            CompactMediaRow(
                                item = item,
                                onClick = { onResultClick(item) },
                                onDownloadClick = { onQuickDownload(item) },
                            )
                        }
                    }

                    // Section 4: Trending songs for you
                    val trending = songs.drop(8)
                    if (trending.isNotEmpty()) {
                        item {
                            MusicSectionHeading("Trending songs for you")
                        }
                        items(trending, key = { "tr_${it.id}" }) { item ->
                            CompactMediaRow(
                                item = item,
                                onClick = { onResultClick(item) },
                                onDownloadClick = { onQuickDownload(item) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicSectionHeading(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
        color = Color.White,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
    )
}

@Composable
private fun CompactMediaRow(
    item: SearchResultItem,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VybeMediaThumbnail(
            model = item.thumbnailUrl,
            contentDescription = item.title,
            cornerRadiusDp = 8,
            modifier = Modifier.size(54.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = buildString {
                    append(item.creator.ifBlank { "Music" })
                    val plays = FormatUtils.formatCompactCount(item.viewCount)
                    if (plays.isNotEmpty()) append(" • $plays plays")
                    else if (item.durationSec > 0L) append(" • ${FormatUtils.formatDurationSeconds(item.durationSec)}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = VybeTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onDownloadClick) {
            Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = "Download ${item.title}",
                tint = Color.White,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

private data class PlatformCardSpec(
    val name: String,
    val accentColor: Color,
    val emblemIcon: ImageVector,
    val guideSteps: List<String>,
    val labelGlyph: String? = null,
)

@Composable
private fun MorePlatformsContent(
    githubRepoUrl: String,
    onGoToSearchWithHint: () -> Unit,
    onOpenConverter: () -> Unit,
    onOpenGitHub: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val platforms = remember {
        listOf(
            PlatformCardSpec(
                "YouTube",
                Color(0xFFFF1F1F),
                Icons.Outlined.PlayArrow,
                listOf("Open YouTube and copy a video, Short, or playlist link.", "Switch to Search in VYBE and tap Paste.", "Pick MP4 resolution or MP3 quality and tap Download."),
            ),
            PlatformCardSpec(
                "TikTok",
                Color(0xFF4FE3EC),
                Icons.Outlined.MusicNote,
                listOf("Tap Share on a public TikTok video.", "Choose Copy Link or share directly to VYBE.", "Select your preferred video or audio quality."),
            ),
            PlatformCardSpec(
                "Instagram",
                Color(0xFFE1306C),
                Icons.Outlined.CameraAlt,
                listOf("Open a public Reel or video post on Instagram.", "Tap Share → Copy Link (or share to VYBE).", "Pick your download format and save."),
            ),
            PlatformCardSpec(
                "Facebook",
                Color(0xFF1877F2),
                Icons.Outlined.PlayArrow,
                listOf("Find a public video on Facebook.", "Tap Share → Copy Link.", "Paste into Search in VYBE and tap the yellow arrow."),
                labelGlyph = "f",
            ),
            PlatformCardSpec(
                "WhatsApp Status",
                Color(0xFF25D366),
                Icons.Outlined.ChatBubbleOutline,
                listOf("Use Android's Share action from supported media chats.", "Send directly into VYBE or paste a public link.", "Saved items appear in Downloads and Play."),
            ),
            PlatformCardSpec(
                "Pinterest",
                Color(0xFFE60023),
                Icons.Outlined.PushPin,
                listOf("Copy the link of a public Pinterest video pin.", "Paste it into the Search tab.", "Select your preferred quality to save."),
            ),
            PlatformCardSpec(
                "Twitter/X",
                Color(0xFFD9D9D9),
                Icons.Outlined.Share,
                listOf("Tap Share on a public post with video.", "Copy link or share directly to VYBE.", "Pick MP4 quality or extract audio."),
                labelGlyph = "𝕏",
            ),
        )
    }

    var activeGuide by remember { mutableStateOf<PlatformCardSpec?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(platforms, key = { it.name }) { spec ->
            PlatformGuideCard(
                spec = spec,
                ctaLabel = "How to start",
                onAction = { activeGuide = spec },
            )
        }

        // GitHub link card (uses real configured URL only — never fabricated)
        item {
            PlatformGuideCard(
                spec = PlatformCardSpec(
                    name = "GitHub",
                    accentColor = Color(0xFFE5E5E5),
                    emblemIcon = Icons.Outlined.Code,
                    guideSteps = emptyList(),
                ),
                ctaLabel = if (githubRepoUrl.isNotBlank()) "Open Repo" else "Set Link",
                subtitle = if (githubRepoUrl.isNotBlank()) githubRepoUrl else "Add your repository URL in Settings",
                onAction = {
                    if (githubRepoUrl.isNotBlank()) {
                        onOpenGitHub(githubRepoUrl)
                    } else {
                        onOpenSettings()
                    }
                },
            )
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenConverter),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF181818),
                border = BorderStroke(1.dp, Color(0xFF262626)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Transform, contentDescription = null, tint = VybeAccent, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Media Converter", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Convert audio & video files on device", style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = VybeTextSecondary, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    activeGuide?.let { guide ->
        AlertDialog(
            onDismissRequest = { activeGuide = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Save from ${guide.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    guide.guideSteps.forEachIndexed { idx, step ->
                        Text("${idx + 1}. $step", style = MaterialTheme.typography.bodyMedium, color = VybeTextSecondary)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        activeGuide = null
                        onGoToSearchWithHint()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                ) {
                    Text("Go to Search", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeGuide = null }) {
                    Text("Close", color = VybeTextSecondary)
                }
            },
        )
    }
}

@Composable
private fun PlatformGuideCard(
    spec: PlatformCardSpec,
    ctaLabel: String,
    subtitle: String? = null,
    onAction: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clickable(onClick = onAction),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF181818),
        border = BorderStroke(1.dp, Color(0xFF232323)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Angled cropped emblem graphic bottom-right (Image 5)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 12.dp, y = 18.dp)
                    .rotate(-14f)
                    .size(76.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(3.dp, spec.accentColor.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                    .background(spec.accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                if (spec.labelGlyph != null) {
                    Text(
                        text = spec.labelGlyph,
                        color = spec.accentColor.copy(alpha = 0.9f),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                } else {
                    Icon(
                        imageVector = spec.emblemIcon,
                        contentDescription = null,
                        tint = spec.accentColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(38.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        tint = VybeTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = spec.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                        color = Color.White,
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = VybeTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 210.dp),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = VybeAccent,
                    modifier = Modifier.clickable(onClick = onAction),
                ) {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = VybeOnAccent,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SubtitlesDiscoveryContent(
    searchInput: String,
    onInputChange: (String) -> Unit,
    onInspectSubtitleUrl: () -> Unit,
    onPaste: () -> Unit,
    onImportSubtitle: (android.net.Uri) -> Unit,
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
                text = "Subtitles",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
            Text(
                text = "Save SRT, VTT, or ASS captions from a link or add a file from your device.",
                style = MaterialTheme.typography.bodySmall,
                color = VybeTextSecondary,
            )
        }
        item {
            VybeHeroSearchBar(
                value = searchInput,
                onValueChange = onInputChange,
                classification = UrlAnalyzer.classify(searchInput),
                isLoading = false,
                onPaste = onPaste,
                onSubmit = onInspectSubtitleUrl,
                hint = "Paste link for subtitles",
            )
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF181818),
                border = BorderStroke(1.dp, Color(0xFF282828)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = VybeAccent)
                        Text("Import Subtitle File", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    Button(
                        onClick = { subPicker.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("import_subtitle_button"),
                    ) {
                        Text("Browse SRT / VTT / ASS", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
