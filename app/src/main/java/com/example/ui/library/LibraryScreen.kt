package com.example.ui.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FormatUtils
import com.example.core.MediaCategory
import com.example.data.local.MediaRecordEntity
import com.example.data.local.PlaylistEntity
import com.example.ui.components.VybeEmptyState
import com.example.ui.components.VybeMediaThumbnail
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBorder
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeSurface
import com.example.ui.theme.VybeTextSecondary
import com.example.ui.theme.VybeWarning

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    MUSIC("Music"),
    VIDEO("Videos"),
    CONVERTED("Converted"),
    SUBTITLE("Subtitles"),
    PLAYLISTS("Playlists"),
}

@Composable
fun LibraryScreen(
    records: List<MediaRecordEntity>,
    playlists: List<PlaylistEntity>,
    onPlayMedia: (MediaRecordEntity, List<MediaRecordEntity>) -> Unit,
    onImportLocalMedia: (Uri) -> Unit,
    onRenameMedia: (String, String) -> Unit,
    onDeleteMedia: (MediaRecordEntity) -> Unit,
    onShareMedia: (MediaRecordEntity) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddToPlaylist: (playlistId: String, mediaId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var sortNewest by remember { mutableStateOf(true) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<MediaRecordEntity?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var playlistPickerTarget by remember { mutableStateOf<MediaRecordEntity?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onImportLocalMedia) }

    val duplicateHashes = remember(records) {
        records.mapNotNull { it.sha256Hash }.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    }

    val filtered = remember(records, selectedFilter, searchQuery, sortNewest) {
        val base = when (selectedFilter) {
            LibraryFilter.ALL -> records
            LibraryFilter.MUSIC -> records.filter { it.category == MediaCategory.MUSIC.name }
            LibraryFilter.VIDEO -> records.filter { it.category == MediaCategory.VIDEO.name }
            LibraryFilter.CONVERTED -> records.filter { it.category == MediaCategory.CONVERTED.name }
            LibraryFilter.SUBTITLE -> records.filter { it.category == MediaCategory.SUBTITLE.name }
            LibraryFilter.PLAYLISTS -> emptyList()
        }
        val searched = if (searchQuery.isBlank()) base else base.filter {
            it.title.contains(searchQuery, true) || it.artist.contains(searchQuery, true)
        }
        if (sortNewest) searched.sortedByDescending { it.addedAt } else searched.sortedBy { it.title.lowercase() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VybeBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Play & Library", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("${records.size} media file(s) • ${playlists.size} playlist(s)", style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VybeSurface,
                border = BorderStroke(1.dp, VybeBorder),
                modifier = Modifier
                    .clickable {
                        if (selectedFilter == LibraryFilter.PLAYLISTS) showCreatePlaylist = true
                        else mediaPicker.launch(arrayOf("audio/*", "video/*"))
                    }
                    .testTag("library_add_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = VybeAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (selectedFilter == LibraryFilter.PLAYLISTS) "Playlist" else "Import",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        // Category filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LibraryFilter.entries.forEach { tab ->
                val selected = tab == selectedFilter
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else VybeSurface,
                    border = BorderStroke(1.dp, if (selected) VybeAccent.copy(alpha = 0.7f) else VybeBorder),
                    modifier = Modifier.clickable { selectedFilter = tab },
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) VybeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
        }

        if (selectedFilter != LibraryFilter.PLAYLISTS) {
            // Search & sort row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search library…", color = VybeTextSecondary) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = VybeTextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VybeAccent,
                        unfocusedBorderColor = VybeBorder,
                        focusedTextColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VybeSurface,
                    border = BorderStroke(1.dp, VybeBorder),
                    modifier = Modifier
                        .clickable { sortNewest = !sortNewest }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = if (sortNewest) "Recent" else "A–Z",
                        style = MaterialTheme.typography.labelMedium,
                        color = VybeAccent,
                    )
                }
            }
        }

        if (selectedFilter == LibraryFilter.PLAYLISTS) {
            if (playlists.isEmpty()) {
                VybeEmptyState(
                    icon = Icons.Rounded.QueueMusic,
                    title = "No Playlists Yet",
                    message = "Organize downloaded music and local videos into custom playlists.",
                    actionLabel = "Create Playlist",
                    onAction = { showCreatePlaylist = true },
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = VybeSurface,
                            border = BorderStroke(1.dp, VybeBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = VybeAccent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                    Text("Created ${FormatUtils.formatRelativeTime(pl.createdAt)}", style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = VybeTextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            VybeEmptyState(
                icon = Icons.Rounded.LibraryMusic,
                title = "Your Library is Empty",
                message = "Downloaded or converted media appears here automatically. You can also import existing local audio or video files via the system picker.",
                actionLabel = "Import Local Media",
                onAction = { mediaPicker.launch(arrayOf("audio/*", "video/*")) },
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { rec ->
                    val isDup = rec.sha256Hash != null && rec.sha256Hash in duplicateHashes
                    LibraryItemRow(
                        record = rec,
                        isDuplicate = isDup,
                        onPlay = { onPlayMedia(rec, filtered) },
                        onRename = {
                            renameTarget = rec
                            renameValue = rec.title
                        },
                        onShare = { onShareMedia(rec) },
                        onAddToPlaylist = { playlistPickerTarget = rec },
                        onDelete = { onDeleteMedia(rec) },
                    )
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreatePlaylist = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel", color = VybeTextSecondary) }
            },
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Rename Media") },
            text = {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = { renameValue = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameMedia(target.id, renameValue)
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = VybeTextSecondary) }
            },
        )
    }

    playlistPickerTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { playlistPickerTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add to Playlist") },
            text = {
                if (playlists.isEmpty()) {
                    Text("Create a playlist first from the Playlists tab.", color = VybeTextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        playlists.forEach { pl ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VybeSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddToPlaylist(pl.id, target.id)
                                        playlistPickerTarget = null
                                    },
                            ) {
                                Text(pl.name, modifier = Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { playlistPickerTarget = null }) { Text("Close", color = VybeAccent) }
            },
        )
    }
}

@Composable
private fun LibraryItemRow(
    record: MediaRecordEntity,
    isDuplicate: Boolean,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(16.dp),
        color = VybeSurface,
        border = BorderStroke(1.dp, VybeBorder),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                VybeMediaThumbnail(
                    model = record.thumbnailUri,
                    contentDescription = record.title,
                    cornerRadiusDp = 12,
                    modifier = Modifier.size(54.dp),
                )
                Icon(
                    imageVector = when (record.category) {
                        MediaCategory.VIDEO.name -> Icons.Rounded.Videocam
                        MediaCategory.SUBTITLE.name -> Icons.Rounded.Subtitles
                        else -> Icons.Rounded.MusicNote
                    },
                    contentDescription = null,
                    tint = VybeAccent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = buildString {
                        append(record.fileExtension.uppercase().ifBlank { record.category })
                        if (record.sizeBytes > 0) append(" • ${FormatUtils.formatBytes(record.sizeBytes)}")
                        if (record.durationMs > 0) append(" • ${FormatUtils.formatDuration(record.durationMs)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VybeTextSecondary,
                    maxLines = 1,
                )
                if (isDuplicate) {
                    Text(
                        text = "Duplicate hash detected",
                        style = MaterialTheme.typography.labelSmall,
                        color = VybeWarning,
                    )
                }
            }
            IconButton(onClick = onPlay) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play media", tint = VybeAccent)
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = VybeTextSecondary)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                        onClick = { menuExpanded = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Playlist") },
                        leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null) },
                        onClick = { menuExpanded = false; onAddToPlaylist() },
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(Icons.Rounded.Share, null) },
                        onClick = { menuExpanded = false; onShare() },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                        onClick = { menuExpanded = false; onDelete() },
                    )
                }
            }
        }
    }
}
