package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.RadioScreen
import com.example.model.Song
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EqualizerDialog
import com.example.ui.components.SongOptionsDialog
import com.example.ui.components.TextPromptDialog
import com.example.ui.components.WifiRemoteDialog
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SongsScreen
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.RadioJfvTheme
import com.example.viewmodel.RadioViewModel

class MainActivity : ComponentActivity() {
    private val radioViewModel: RadioViewModel by viewModels()
    private var lastWheelKeyMs = 0L
    private var lastWheelKeyGroup = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            RadioJfvApp(viewModel = radioViewModel)
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event?.repeatCount ?: 0 > 0) {
            return super.onKeyDown(keyCode, event)
        }
        val group = when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_DPAD_RIGHT -> "next"
            KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_DPAD_LEFT -> "prev"
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "play"
            else -> null
        }
        if (group != null) {
            val now = System.currentTimeMillis()
            if (group == lastWheelKeyGroup && now - lastWheelKeyMs < 200L) {
                return true
            }
            lastWheelKeyGroup = group
            lastWheelKeyMs = now
            when (group) {
                "next" -> radioViewModel.nextTrack()
                "prev" -> radioViewModel.previousTrack()
                "play" -> radioViewModel.togglePlayPause()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

@Composable
fun RadioJfvApp(viewModel: RadioViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accentColor = AccentPalette.getOrElse(state.accentColorIndex) { AccentPalette[0] }

    var showEqDialog by remember { mutableStateOf(false) }
    var showWifiDialog by remember { mutableStateOf(false) }
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }
    var optionsTargetSong by remember { mutableStateOf<Song?>(null) }
    var renameTargetSong by remember { mutableStateOf<Song?>(null) }
    var deleteConfirmSong by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var deleteConfirmPlaylist by remember { mutableStateOf<String?>(null) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.linkFolderTree(uri)
        }
    }

    val audioFilesPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.linkAudioFiles(uris)
        }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val query = matches?.firstOrNull()
            if (!query.isNullOrBlank()) {
                viewModel.updateSearchQuery(query)
            } else {
                viewModel.showToast("No se escuchó bien")
            }
        }
    }

    fun launchVoiceSearch() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-DO")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla ahora…")
            }
            voiceSearchLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.showToast("Este dispositivo no tiene búsqueda por voz")
        }
    }

    RadioJfvTheme(accentColor = accentColor) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (state.currentScreen) {
                RadioScreen.Player -> {
                    PlayerScreen(
                        state = state,
                        accentColor = accentColor,
                        onOpenSettings = { viewModel.openScreen(RadioScreen.Settings) },
                        onOpenSongs = { viewModel.openScreen(RadioScreen.Songs) },
                        onCycleVista = { viewModel.cycleVisualEffect() },
                        onCycleMode = { viewModel.cyclePlaybackMode() },
                        onToggleRepeat = { viewModel.toggleRepeatOne() },
                        onPrevious = { viewModel.previousTrack() },
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onNext = { viewModel.nextTrack() },
                        onSeek = { viewModel.seekTo(it) },
                        onToggleFavorite = { viewModel.toggleFavorite() },
                        onOpenAddToPlaylist = {
                            val song = state.currentSong
                            if (song != null) playlistTargetSong = song
                            else viewModel.showToast("Pon una canción primero")
                        },
                        onOpenEq = {
                            if (state.currentSong != null) showEqDialog = true
                            else viewModel.showToast("Pon una canción primero para usar el ecualizador")
                        },
                        onRequestDeleteCurrent = {
                            state.currentSong?.let { deleteConfirmSong = it }
                        },
                        onGuideAction = { action ->
                            viewModel.performGuideAction(
                                action = action,
                                onOpenEqDialog = { showEqDialog = true },
                                onOpenWifiDialog = { showWifiDialog = true },
                                onVoiceSearch = { launchVoiceSearch() }
                            )
                        },
                        onFinishGuide = { viewModel.closeGuide() },
                        onGuideTouchBackground = { viewModel.pauseGuideTemporarily() }
                    )
                }

                RadioScreen.Songs -> {
                    SongsScreen(
                        state = state,
                        accentColor = accentColor,
                        onBack = { viewModel.navigateBackFromSongs() },
                        onSelectTab = { viewModel.selectSongsTab(it) },
                        onSearchChange = { viewModel.updateSearchQuery(it) },
                        onVoiceSearch = { launchVoiceSearch() },
                        onOpenFolder = { viewModel.setOpenFolder(it) },
                        onOpenPlaylist = { viewModel.setOpenPlaylist(it) },
                        onPlaySong = { song, playlistName, ids ->
                            viewModel.playFromFolderOrAll(song, playlistName, ids)
                        },
                        onSongOptions = { optionsTargetSong = it },
                        onPlayFolderOrList = {
                            val folder = state.openFolder
                            val playlist = state.openPlaylist
                            if (folder != null) {
                                val first = state.songs.firstOrNull { it.folder == folder }
                                if (first != null) viewModel.playFromFolderOrAll(first)
                            } else if (playlist != null) {
                                val keys = state.playlists[playlist].orEmpty()
                                val listSongs = keys.mapNotNull { key -> state.songs.find { it.key == key } }
                                val first = listSongs.firstOrNull()
                                if (first != null) {
                                    viewModel.playFromFolderOrAll(first, playlist, listSongs.map { it.id })
                                }
                            }
                        },
                        onShuffleFolder = {
                            state.openFolder?.let { viewModel.playFolderShuffle(it) }
                        },
                        onCreatePlaylist = { showCreatePlaylistDialog = true },
                        onDeletePlaylist = { deleteConfirmPlaylist = it }
                    )
                }

                RadioScreen.Settings -> {
                    SettingsScreen(
                        state = state,
                        accentColor = accentColor,
                        onBack = { viewModel.navigateBackFromSettings() },
                        onOpenSection = { viewModel.openSettingsSection(it) },
                        onOpenGuide = { viewModel.showGuide() },
                        onDetectUsb = { viewModel.detectUsbMusic() },
                        onPickFolder = { folderPickerLauncher.launch(null) },
                        onPickAudioFiles = { audioFilesPickerLauncher.launch(arrayOf("audio/*")) },
                        onSortSongs = { viewModel.sortSongs(it) },
                        onSetAutoCoverSearch = { viewModel.setAutoCoverSearch(it) },
                        onSetUseEmbeddedCover = { viewModel.setUseEmbeddedCover(it) },
                        onSetCoverQuality = { viewModel.setCoverQuality(it) },
                        onDownloadMissingCovers = { viewModel.downloadMissingCovers() },
                        onSetVisualEffect = { viewModel.setVisualEffect(it) },
                        onSetFineEq = { viewModel.setFineEq(it) },
                        onSetAccentColorIndex = { viewModel.setAccentColorIndex(it) },
                        onSetAutoplay = { viewModel.setAutoplay(it) },
                        onSetPlaybackMode = { viewModel.setPlaybackMode(it) },
                        onSetRepeatOne = { viewModel.setRepeatOne(it) },
                        onSetWifiAuto = { viewModel.setWifiAuto(it) },
                        onToggleWifiControl = { viewModel.toggleWifiControl() },
                        onResetFreshInstall = { viewModel.resetRadioAsFreshInstall() }
                    )
                }
            }

            // Floating Toast Pill
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 96.dp)
            ) {
                Surface(
                    color = Color(0xF01E1E24),
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Dialogs
        if (showEqDialog) {
            EqualizerDialog(
                gainsDb = state.eqGainsDb,
                accentColor = accentColor,
                onBandChange = { idx, db -> viewModel.setEqBand(idx, db) },
                onResetFlat = { viewModel.resetEqFlat() },
                onDismiss = { showEqDialog = false }
            )
        }

        playlistTargetSong?.let { song ->
            AddToPlaylistDialog(
                song = song,
                playlists = state.playlists,
                accentColor = accentColor,
                onSelectPlaylist = { name -> viewModel.addSongToPlaylist(name, song) },
                onCreateAndAdd = { name -> viewModel.addSongToPlaylist(name, song) },
                onDismiss = { playlistTargetSong = null }
            )
        }

        optionsTargetSong?.let { song ->
            SongOptionsDialog(
                song = song,
                onAddToPlaylist = { playlistTargetSong = song },
                onRename = { renameTargetSong = song },
                onDelete = { deleteConfirmSong = song },
                onDismiss = { optionsTargetSong = null }
            )
        }

        renameTargetSong?.let { song ->
            TextPromptDialog(
                title = "Nuevo nombre",
                initialValue = song.title,
                accentColor = accentColor,
                onConfirm = { newTitle -> viewModel.renameSong(song, newTitle) },
                onDismiss = { renameTargetSong = null }
            )
        }

        deleteConfirmSong?.let { song ->
            ConfirmDialog(
                message = "¿Borrar «${song.title}» de la memoria USB?",
                accentColor = accentColor,
                onConfirm = { viewModel.deleteSong(song) },
                onDismiss = { deleteConfirmSong = null }
            )
        }

        if (showCreatePlaylistDialog) {
            TextPromptDialog(
                title = "Nombre de la lista",
                initialValue = "",
                placeholder = "Ej. Viaje largo",
                accentColor = accentColor,
                onConfirm = { name -> viewModel.createPlaylist(name) },
                onDismiss = { showCreatePlaylistDialog = false }
            )
        }

        deleteConfirmPlaylist?.let { playlistName ->
            ConfirmDialog(
                message = "¿Borrar la lista «$playlistName»?",
                accentColor = accentColor,
                onConfirm = { viewModel.deletePlaylist(playlistName) },
                onDismiss = { deleteConfirmPlaylist = null }
            )
        }

        if (showWifiDialog) {
            WifiRemoteDialog(
                ipAddress = state.localIpAddress,
                accentColor = accentColor,
                onDismiss = { showWifiDialog = false }
            )
        }
    }
}
