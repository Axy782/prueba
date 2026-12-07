package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RadioUiState
import com.example.model.Song
import com.example.model.SongsTab
import com.example.ui.theme.RadioBg
import com.example.ui.theme.RadioBorder
import com.example.ui.theme.RadioCard
import com.example.ui.theme.RadioCardElevated
import com.example.ui.theme.RadioMuted
import com.example.ui.theme.RadioSurfaceBar
import com.example.ui.theme.RadioTextPrimary
import com.example.viewmodel.formatTimeMs

private val FOLDER_COLORS = listOf(
    Color(0xFFFFB020),
    Color(0xFF7AC0FF),
    Color(0xFFE07AFF),
    Color(0xFF7EE0A8),
    Color(0xFFFF8AA0),
    Color(0xFFFFE27A)
)

@Composable
fun SongsScreen(
    state: RadioUiState,
    accentColor: Color,
    onBack: () -> Unit,
    onSelectTab: (SongsTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onPlaySong: (Song, String?, List<Long>?) -> Unit,
    onSongOptions: (Song) -> Unit,
    onPlayFolderOrList: () -> Unit,
    onShuffleFolder: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onDeletePlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val foldersMap = state.songs.groupBy { it.folder }
    val query = state.searchQuery.trim().lowercase()

    val headerText = when {
        query.isNotEmpty() -> {
            val count = state.songs.count {
                "${it.title} ${it.artist} ${it.folder}".lowercase().contains(query)
            }
            "$count resultados"
        }
        state.openFolder != null -> {
            val count = foldersMap[state.openFolder]?.size ?: 0
            "${state.openFolder} · $count"
        }
        state.openPlaylist != null -> {
            val count = state.playlists[state.openPlaylist]?.size ?: 0
            "${state.openPlaylist} · $count"
        }
        state.selectedTab == SongsTab.CARPETAS -> "${foldersMap.size} carpetas · ${state.songs.size} canciones"
        state.selectedTab == SongsTab.LISTAS -> "${state.playlists.size} listas"
        else -> "Videos"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RadioBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RadioSurfaceBar)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = onBack,
                colors = ButtonDefaults.textButtonColors(
                    containerColor = RadioCardElevated,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("songs_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Volver", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Text(
                text = headerText,
                color = RadioTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (state.openFolder != null || state.openPlaylist != null) {
                TextButton(
                    onClick = onPlayFolderOrList,
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = RadioCardElevated,
                        contentColor = accentColor
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("play_folder_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Reproducir", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            if (state.openFolder != null) {
                TextButton(
                    onClick = onShuffleFolder,
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = RadioCardElevated,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("shuffle_folder_button")
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Aleatorio", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Search row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Buscar canción o artista…", color = RadioMuted, fontSize = 14.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF0B0B10),
                    unfocusedContainerColor = Color(0xFF0B0B10),
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = RadioBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_input")
            )

            Surface(
                onClick = onVoiceSearch,
                color = RadioCardElevated,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("voice_search_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Buscar por voz", tint = accentColor, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Voz", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            if (state.searchQuery.isNotEmpty()) {
                Surface(
                    onClick = { onSearchChange("") },
                    color = RadioCardElevated,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("clear_search_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda", tint = Color.White)
                    }
                }
            }
        }

        // Tabs
        Row(modifier = Modifier.fillMaxWidth()) {
            SongsTab.entries.forEach { tab ->
                val isSelected = state.selectedTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .background(if (isSelected) RadioCardElevated else RadioCard)
                        .clickable { onSelectTab(tab) }
                        .testTag("tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) accentColor else RadioMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Content List
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                query.isNotEmpty() -> {
                    val matches = state.songs.filter {
                        "${it.title} ${it.artist} ${it.folder}".lowercase().contains(query)
                    }
                    if (matches.isEmpty()) {
                        item {
                            EmptyListNotice("No se encontró «${state.searchQuery.trim()}»")
                        }
                    } else {
                        itemsIndexed(matches, key = { _, s -> s.id }) { _, song ->
                            SongListRow(
                                song = song,
                                isPlayingCurrent = song.id == state.currentSongId,
                                accentColor = accentColor,
                                onClick = { onPlaySong(song, null, null) },
                                onLongOrMenuClick = { onSongOptions(song) }
                            )
                        }
                    }
                }

                state.openFolder != null -> {
                    val folderSongs = foldersMap[state.openFolder].orEmpty()
                    itemsIndexed(folderSongs, key = { _, s -> s.id }) { _, song ->
                        SongListRow(
                            song = song,
                            isPlayingCurrent = song.id == state.currentSongId,
                            accentColor = accentColor,
                            onClick = { onPlaySong(song, null, null) },
                            onLongOrMenuClick = { onSongOptions(song) }
                        )
                    }
                }

                state.openPlaylist != null -> {
                    val keys = state.playlists[state.openPlaylist].orEmpty()
                    val playlistSongs = keys.mapNotNull { key -> state.songs.find { it.key == key } }
                    val ids = playlistSongs.map { it.id }
                    if (playlistSongs.isEmpty()) {
                        item {
                            EmptyListNotice("Lista vacía. Toca «+ Lista» mientras suena una canción.")
                        }
                    } else {
                        itemsIndexed(playlistSongs, key = { idx, s -> "${s.id}_$idx" }) { _, song ->
                            SongListRow(
                                song = song,
                                isPlayingCurrent = song.id == state.currentSongId,
                                accentColor = accentColor,
                                onClick = { onPlaySong(song, state.openPlaylist, ids) },
                                onLongOrMenuClick = { onSongOptions(song) }
                            )
                        }
                    }
                }

                state.selectedTab == SongsTab.CARPETAS -> {
                    val folderNames = foldersMap.keys.toList()
                    if (folderNames.isEmpty()) {
                        item {
                            EmptyListNotice("No hay música. Ajustes › Música › Detectar música del USB")
                        }
                    } else {
                        itemsIndexed(folderNames) { index, folderName ->
                            val count = foldersMap[folderName]?.size ?: 0
                            ListEntryRow(
                                iconBg = FOLDER_COLORS[index % FOLDER_COLORS.size],
                                iconContent = {
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = Color(0xFF1A1A1A))
                                },
                                title = folderName,
                                subtitle = "$count canciones",
                                onClick = { onOpenFolder(folderName) }
                            )
                        }
                    }
                }

                state.selectedTab == SongsTab.LISTAS -> {
                    val names = state.playlists.keys.toList()
                    itemsIndexed(names) { _, name ->
                        val count = state.playlists[name]?.size ?: 0
                        val isFav = name == "Favoritas"
                        ListEntryRow(
                            iconBg = if (isFav) Color(0xFFFFB020) else Color(0xFF7AC0FF),
                            iconContent = {
                                Icon(
                                    imageVector = if (isFav) Icons.Default.Star else Icons.AutoMirrored.Filled.PlaylistPlay,
                                    contentDescription = null,
                                    tint = Color(0xFF1A1A1A)
                                )
                            },
                            title = name,
                            subtitle = "$count canciones",
                            onClick = { onOpenPlaylist(name) },
                            onLongClick = if (isFav) null else ({ onDeletePlaylist(name) })
                        )
                    }
                    item {
                        ListEntryRow(
                            iconBg = Color(0xFF2E2614),
                            iconContent = {
                                Icon(Icons.Default.Add, contentDescription = null, tint = accentColor)
                            },
                            title = "Nueva lista",
                            subtitle = "Crea una lista vacía",
                            onClick = onCreatePlaylist
                        )
                    }
                }

                else -> {
                    item {
                        EmptyListNotice("No hay videos en la memoria USB.")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongListRow(
    song: Song,
    isPlayingCurrent: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    onLongOrMenuClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongOrMenuClick
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (song.hasCover) song.secondaryColor else Color(0xFF3A3A48)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = Color(0xFF1A1A1A)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = if (isPlayingCurrent) accentColor else RadioTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${song.artist} · ${formatTimeMs(song.durationMs)}",
                    color = RadioMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onLongOrMenuClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Opciones de canción",
                    tint = RadioMuted
                )
            }
        }
        HorizontalDivider(color = Color(0xFF191922), thickness = 1.dp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListEntryRow(
    iconBg: Color,
    iconContent: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                iconContent()
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = RadioTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = RadioMuted,
                    fontSize = 12.sp
                )
            }
        }
        HorizontalDivider(color = Color(0xFF191922), thickness = 1.dp)
    }
}

@Composable
private fun EmptyListNotice(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = RadioMuted,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
    }
}
