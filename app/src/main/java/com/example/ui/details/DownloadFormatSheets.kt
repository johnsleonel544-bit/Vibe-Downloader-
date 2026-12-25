package com.example.ui.details

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FormatPresentation
import com.example.core.FormatRowDisplay
import com.example.core.FormatUtils
import com.example.core.MediaFormatOption
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBorderSubtle
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeSurfaceElevated
import com.example.ui.theme.VybeTextMuted
import com.example.ui.theme.VybeTextSecondary

/**
 * Image 3 — Compact "Download video as" modal bottom sheet shown first when tapping Download.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickDownloadFormatSheet(
    formats: List<MediaFormatOption>,
    selectedFormat: MediaFormatOption?,
    onSelectFormat: (MediaFormatOption) -> Unit,
    onMoreFormatsClick: () -> Unit,
    onConfirmDownload: (MediaFormatOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val (quickMusic, quickVideo) = remember(formats) {
        FormatPresentation.buildQuickChoices(formats)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1A1A),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4A4A4A)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 18.dp),
        ) {
            Text(
                text = "Download video as",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )

            Spacer(Modifier.height(4.dp))

            if (quickMusic.isNotEmpty()) {
                SheetSectionLabel("Music")
                quickMusic.forEach { row ->
                    QuickFormatRow(
                        row = row,
                        isAudio = true,
                        selected = selectedFormat?.formatId == row.option.formatId,
                        onClick = { onSelectFormat(row.option) },
                    )
                }
            }

            if (quickVideo.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                SheetSectionLabel("Video")
                quickVideo.forEach { row ->
                    QuickFormatRow(
                        row = row,
                        isAudio = false,
                        selected = selectedFormat?.formatId == row.option.formatId,
                        onClick = { onSelectFormat(row.option) },
                    )
                }
            }

            if (quickMusic.isEmpty() && quickVideo.isEmpty()) {
                Text(
                    text = "No downloadable formats found for this item.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VybeTextSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                )
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = VybeBorderSubtle, thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onMoreFormatsClick)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("more_formats_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "More formats",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "All",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                        color = VybeTextSecondary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "View all formats",
                        tint = VybeTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            val canDownload = selectedFormat != null
            Button(
                onClick = { selectedFormat?.let(onConfirmDownload) },
                enabled = canDownload,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VybeAccent,
                    contentColor = VybeOnAccent,
                    disabledContainerColor = VybeSurfaceElevated,
                    disabledContentColor = VybeTextMuted,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(50.dp)
                    .testTag("quick_sheet_download_button"),
            ) {
                Text(
                    text = "Download",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

/**
 * Image 4 — Full-screen "More formats" view with descriptions, Low/Slow tags,
 * real subtitle options, and a pinned yellow Download pill button.
 */
@Composable
fun MoreFormatsScreen(
    formats: List<MediaFormatOption>,
    subtitles: List<MediaFormatOption>,
    selectedFormat: MediaFormatOption?,
    onSelectFormat: (MediaFormatOption) -> Unit,
    onConfirmDownload: (MediaFormatOption) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val (allMusic, allVideo) = remember(formats) {
        FormatPresentation.buildMoreChoices(formats)
    }
    var subtitlesExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = VybeBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            // Top bar: Back arrow + bold "More formats"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("more_formats_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "More formats",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                if (allMusic.isNotEmpty()) {
                    item {
                        MoreSectionHeader("Music")
                    }
                    items(allMusic, key = { "mf_a_${it.option.formatId}" }) { row ->
                        DetailedFormatRow(
                            row = row,
                            isAudio = true,
                            selected = selectedFormat?.formatId == row.option.formatId,
                            onClick = { onSelectFormat(row.option) },
                        )
                    }
                }

                if (allVideo.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(8.dp))
                        MoreSectionHeader("Video")
                    }
                    items(allVideo, key = { "mf_v_${it.option.formatId}" }) { row ->
                        DetailedFormatRow(
                            row = row,
                            isAudio = false,
                            selected = selectedFormat?.formatId == row.option.formatId,
                            onClick = { onSelectFormat(row.option) },
                        )
                    }
                }

                item {
                    val hasSubs = subtitles.isNotEmpty()
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hasSubs) { subtitlesExpanded = !subtitlesExpanded }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("more_formats_subtitles_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ClosedCaption,
                            contentDescription = null,
                            tint = if (hasSubs) Color.White else VybeTextMuted,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Subtitles/CC",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                color = if (hasSubs) Color.White else VybeTextMuted,
                            )
                            if (!hasSubs) {
                                Text(
                                    text = "None available",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VybeTextMuted.copy(alpha = 0.7f),
                                )
                            }
                        }
                        Icon(
                            imageVector = if (subtitlesExpanded) Icons.Rounded.KeyboardArrowDown
                            else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = if (hasSubs) "Toggle subtitles" else "No subtitles available",
                            tint = if (hasSubs) VybeTextSecondary else VybeTextMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    AnimatedVisibility(visible = subtitlesExpanded && hasSubs) {
                        Column(modifier = Modifier.padding(bottom = 8.dp)) {
                            subtitles.forEach { sub ->
                                val sizeText = FormatUtils.formatSizeBadge(sub.fileSizeBytes, sub.isEstimatedSize)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectFormat(sub) }
                                        .padding(start = 56.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sub.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = sub.ext.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VybeTextSecondary,
                                        )
                                    }
                                    Text(
                                        text = sizeText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VybeTextSecondary,
                                    )
                                    SelectionRadioCircle(selected = selectedFormat?.formatId == sub.formatId)
                                }
                            }
                        }
                    }
                }
            }

            // Pinned yellow Download pill CTA respecting navigation bar insets
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VybeBackground)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Button(
                    onClick = { selectedFormat?.let(onConfirmDownload) },
                    enabled = selectedFormat != null,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VybeAccent,
                        contentColor = VybeOnAccent,
                        disabledContainerColor = VybeSurfaceElevated,
                        disabledContentColor = VybeTextMuted,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("more_formats_download_button"),
                ) {
                    Text(
                        text = "Download",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
        ),
        color = VybeTextMuted,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
    )
}

@Composable
private fun MoreSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        ),
        color = VybeTextMuted,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun QuickFormatRow(
    row: FormatRowDisplay,
    isAudio: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("quick_format_${row.option.formatId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = if (isAudio) Icons.Outlined.MusicNote else Icons.Outlined.SmartDisplay,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = row.title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = row.sizeText,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = VybeTextSecondary,
        )
        SelectionRadioCircle(selected = selected)
    }
}

@Composable
private fun DetailedFormatRow(
    row: FormatRowDisplay,
    isAudio: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp)
            .testTag("more_format_${row.option.formatId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = if (isAudio) Icons.Outlined.MusicNote else Icons.Outlined.SmartDisplay,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(23.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!row.badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFF282828),
                    ) {
                        Text(
                            text = row.badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                        )
                    }
                }
            }
            Text(
                text = row.description,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                ),
                color = VybeTextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = row.sizeText,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = VybeTextSecondary,
        )
        SelectionRadioCircle(selected = selected)
    }
}

@Composable
private fun SelectionRadioCircle(selected: Boolean) {
    if (selected) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(VybeAccent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = VybeOnAccent,
                modifier = Modifier.size(14.dp),
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(width = 1.5.dp, color = Color(0xFF686868), shape = CircleShape),
        )
    }
}
