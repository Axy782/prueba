package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GuideState
import com.example.model.PlaybackMode
import com.example.model.RadioUiState
import com.example.ui.components.InteractiveGuideOverlay
import com.example.ui.components.RadioVisualizerStage
import com.example.ui.theme.RadioBg
import com.example.ui.theme.RadioCardElevated
import com.example.ui.theme.RadioTextPrimary
import com.example.ui.theme.RadioTextSecondary
import com.example.viewmodel.formatTimeMs
import kotlin.math.abs

private val GUIDE_STEP_NAMES = listOf(
    "Bienvenido",
    "Paso 1 de 7 · Memoria USB",
    "Paso 2 de 7 · Cómo suena",
    "Paso 3 de 7 · Canciones y búsqueda",
    "Paso 4 de 7 · Favoritas y listas",
    "Paso 5 de 7 · Vistas y ecualizador",
    "Paso 6 de 7 · Carátulas",
    "Paso 7 de 7 · Control del celular",
    "Todo listo"
)

@Composable
fun PlayerScreen(
    state: RadioUiState,
    accentColor: Color,
    onOpenSettings: () -> Unit,
    onOpenSongs: () -> Unit,
    onCycleVista: () -> Unit,
    onCycleMode: () -> Unit,
    onToggleRepeat: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenAddToPlaylist: () -> Unit,
    onOpenEq: () -> Unit,
    onRequestDeleteCurrent: () -> Unit,
    onGuideAction: (String) -> Unit,
    onFinishGuide: () -> Unit,
    onGuideTouchBackground: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = state.currentSong
    val isFavorite = song != null && state.playlists["Favoritas"]?.contains(song.key) == true

    val bgBrush = if (song != null && song.hasCover && !state.guide.active) {
        Brush.radialGradient(
            colors = listOf(song.primaryColor.copy(alpha = 0.52f), RadioBg),
            radius = 950f
        )
    } else {
        Brush.verticalGradient(listOf(RadioBg, RadioBg))
    }

    var dragAccumulated by remember { mutableFloatStateOf(0f) }
    var lastSwipeMs by remember { mutableLongStateOf(0L) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top / Main Stage area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(state.guide.active) {
                        if (!state.guide.active) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragAccumulated = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    dragAccumulated += dragAmount
                                },
                                onDragEnd = {
                                    val now = System.currentTimeMillis()
                                    if (abs(dragAccumulated) > 160f && now - lastSwipeMs > 700L) {
                                        lastSwipeMs = now
                                        if (dragAccumulated < 0f) onNext() else onPrevious()
                                    }
                                    dragAccumulated = 0f
                                }
                            )
                        }
                    }
            ) {
                if (state.guide.active) {
                    InteractiveGuideOverlay(
                        guide = state.guide,
                        accentColor = accentColor,
                        onAction = onGuideAction,
                        onFinish = onFinishGuide,
                        onTouchBackground = onGuideTouchBackground,
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        RadioVisualizerStage(
                            song = song,
                            isPlaying = state.isPlaying,
                            positionMs = state.positionMs,
                            visualEffect = state.visualEffect,
                            spectrumBands = state.spectrumBands,
                            fineEq = state.fineEq,
                            accentColor = accentColor,
                            hasSongsInLibrary = state.songs.isNotEmpty()
                        )
                    }
                }

                // Floating top buttons (Ajustes, Vista, Canciones)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        TopOverlayPill(
                            text = "Ajustes",
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            onClick = onOpenSettings,
                            testTag = "settings_button"
                        )
                        if (!state.guide.active) {
                            TopOverlayPill(
                                text = "◉ Vista",
                                onClick = onCycleVista,
                                testTag = "vista_button"
                            )
                        }
                    }

                    TopOverlayPill(
                        text = "Canciones",
                        icon = {
                            Icon(
                                imageVector = Icons.Default.LibraryMusic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = onOpenSongs,
                        testTag = "songs_button",
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }

            // Bottom transport & track info bar
            PlayerBottomBar(
                state = state,
                accentColor = accentColor,
                isFavorite = isFavorite,
                onCycleMode = onCycleMode,
                onToggleRepeat = onToggleRepeat,
                onPrevious = onPrevious,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onOpenAddToPlaylist = onOpenAddToPlaylist,
                onOpenEq = onOpenEq,
                onRequestDeleteCurrent = onRequestDeleteCurrent
            )
        }
    }
}

@Composable
private fun TopOverlayPill(
    text: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        color = Color(0x80000000),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun PlayerBottomBar(
    state: RadioUiState,
    accentColor: Color,
    isFavorite: Boolean,
    onCycleMode: () -> Unit,
    onToggleRepeat: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenAddToPlaylist: () -> Unit,
    onOpenEq: () -> Unit,
    onRequestDeleteCurrent: () -> Unit
) {
    val guideActive = state.guide.active
    val isPlayingShown = if (guideActive) !state.guide.paused else state.isPlaying
    val titleShown = if (guideActive) {
        "Guía de inicio"
    } else {
        state.currentSong?.title ?: "Sonido JFV"
    }
    val artistShown = if (guideActive) {
        "Sonido JFV · ${GUIDE_STEP_NAMES.getOrElse(state.guide.stepIndex) { "" }}"
    } else {
        state.currentSong?.artist ?: "Desliza para cambiar canción"
    }

    val maxDuration = if (guideActive) {
        GuideState.TOTAL_DURATION_MS
    } else {
        state.durationMs.coerceAtLeast(1L)
    }
    val currentPos = if (guideActive) {
        (state.guide.stepIndex * GuideState.STEP_DURATION_MS + state.guide.stepElapsedMs)
            .coerceIn(0L, maxDuration)
    } else {
        state.positionMs.coerceIn(0L, maxDuration)
    }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubMs by remember { mutableFloatStateOf(0f) }
    val sliderValue = if (isScrubbing) scrubMs else currentPos.toFloat()

    Surface(
        color = Color(0x45000000),
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val isWide = maxWidth >= 620.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TransportControlsRow(
                        playbackMode = state.playbackMode,
                        repeatOne = state.repeatOne,
                        isPlaying = isPlayingShown,
                        accentColor = accentColor,
                        onCycleMode = onCycleMode,
                        onToggleRepeat = onToggleRepeat,
                        onPrevious = onPrevious,
                        onTogglePlayPause = onTogglePlayPause,
                        onNext = onNext
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        TrackActionsRow(
                            title = titleShown,
                            artist = artistShown,
                            isFavorite = isFavorite,
                            accentColor = accentColor,
                            onToggleFavorite = onToggleFavorite,
                            onOpenAddToPlaylist = onOpenAddToPlaylist,
                            onOpenEq = onOpenEq,
                            onRequestDeleteCurrent = onRequestDeleteCurrent
                        )
                        SeekBarRow(
                            currentMs = sliderValue.toLong(),
                            maxDurationMs = maxDuration,
                            sliderValue = sliderValue,
                            accentColor = accentColor,
                            onValueChange = {
                                isScrubbing = true
                                scrubMs = it
                            },
                            onValueChangeFinished = {
                                isScrubbing = false
                                onSeek(scrubMs.toLong())
                            }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TrackActionsRow(
                        title = titleShown,
                        artist = artistShown,
                        isFavorite = isFavorite,
                        accentColor = accentColor,
                        onToggleFavorite = onToggleFavorite,
                        onOpenAddToPlaylist = onOpenAddToPlaylist,
                        onOpenEq = onOpenEq,
                        onRequestDeleteCurrent = onRequestDeleteCurrent
                    )
                    SeekBarRow(
                        currentMs = sliderValue.toLong(),
                        maxDurationMs = maxDuration,
                        sliderValue = sliderValue,
                        accentColor = accentColor,
                        onValueChange = {
                            isScrubbing = true
                            scrubMs = it
                        },
                        onValueChangeFinished = {
                            isScrubbing = false
                            onSeek(scrubMs.toLong())
                        }
                    )
                    TransportControlsRow(
                        playbackMode = state.playbackMode,
                        repeatOne = state.repeatOne,
                        isPlaying = isPlayingShown,
                        accentColor = accentColor,
                        onCycleMode = onCycleMode,
                        onToggleRepeat = onToggleRepeat,
                        onPrevious = onPrevious,
                        onTogglePlayPause = onTogglePlayPause,
                        onNext = onNext,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun TransportControlsRow(
    playbackMode: PlaybackMode,
    repeatOne: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    onCycleMode: () -> Unit,
    onToggleRepeat: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(
            onClick = onCycleMode,
            colors = ButtonDefaults.textButtonColors(
                containerColor = RadioCardElevated,
                contentColor = if (playbackMode != PlaybackMode.EN_ORDEN) accentColor else Color.White
            ),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("mode_button")
        ) {
            Text(
                text = playbackMode.label,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("prev_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Canción anterior",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("play_pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("next_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Siguiente canción",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        TextButton(
            onClick = onToggleRepeat,
            colors = ButtonDefaults.textButtonColors(
                containerColor = RadioCardElevated,
                contentColor = if (repeatOne) accentColor else Color.White
            ),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("repeat_button")
        ) {
            Text(
                text = if (repeatOne) "Repite 1" else "Sigue",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TrackActionsRow(
    title: String,
    artist: String,
    isFavorite: Boolean,
    accentColor: Color,
    onToggleFavorite: () -> Unit,
    onOpenAddToPlaylist: () -> Unit,
    onOpenEq: () -> Unit,
    onRequestDeleteCurrent: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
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
                text = artist,
                color = RadioTextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        MiniActionButton(
            onClick = onToggleFavorite,
            testTag = "favorite_button"
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                contentDescription = "Favorita",
                tint = if (isFavorite) accentColor else Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        MiniActionButton(
            onClick = onOpenAddToPlaylist,
            testTag = "add_to_playlist_button"
        ) {
            Icon(
                imageVector = Icons.Default.PlaylistAdd,
                contentDescription = "Agregar a lista",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        MiniActionButton(
            onClick = onOpenEq,
            testTag = "eq_button"
        ) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = "Ecualizador",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        MiniActionButton(
            onClick = onRequestDeleteCurrent,
            testTag = "delete_track_button"
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Borrar canción",
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun MiniActionButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun SeekBarRow(
    currentMs: Long,
    maxDurationMs: Long,
    sliderValue: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = formatTimeMs(currentMs),
            color = RadioTextSecondary,
            fontSize = 11.sp
        )
        Slider(
            value = sliderValue.coerceIn(0f, maxDurationMs.toFloat()),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = 0f..maxDurationMs.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
            ),
            modifier = Modifier
                .weight(1f)
                .height(26.dp)
                .testTag("seek_slider")
        )
        Text(
            text = formatTimeMs(maxDurationMs),
            color = RadioTextSecondary,
            fontSize = 11.sp
        )
    }
}
