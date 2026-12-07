package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Song
import com.example.model.VisualEffect
import com.example.ui.theme.RadioBg
import com.example.ui.theme.RadioCard
import com.example.ui.theme.RadioTextPrimary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun RadioVisualizerStage(
    song: Song?,
    isPlaying: Boolean,
    positionMs: Long,
    visualEffect: VisualEffect,
    spectrumBands: List<Float>,
    fineEq: Boolean,
    accentColor: Color,
    hasSongsInLibrary: Boolean,
    modifier: Modifier = Modifier
) {
    if (song == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (hasSongsInLibrary) "Toca ▶ para escuchar" else "Buscando música…",
                style = MaterialTheme.typography.headlineSmall,
                color = RadioTextPrimary,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val stageWidth = maxWidth
        val stageHeight = maxHeight
        val isWide = stageWidth >= 560.dp

        when {
            !song.hasCover && visualEffect != VisualEffect.DISCO_GIRANDO -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.titleMedium,
                            color = accentColor
                        )
                        if (visualEffect == VisualEffect.BARRAS_CARATULA) {
                            Spacer(modifier = Modifier.height(20.dp))
                            OscilloscopeCanvas(
                                spectrumBands = spectrumBands,
                                isPlaying = isPlaying,
                                fineEq = fineEq,
                                accentColor = accentColor,
                                modifier = Modifier
                                    .width(240.dp)
                                    .height(72.dp)
                            )
                        }
                    }
                }
            }

            visualEffect == VisualEffect.DISCO_GIRANDO -> {
                val discSize = minOf(maxWidth, maxHeight) * 0.72f
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    SpinningVinylDisc(
                        song = song,
                        isPlaying = isPlaying,
                        discSize = discSize.coerceIn(190.dp, 310.dp)
                    )
                }
            }

            visualEffect == VisualEffect.LETRAS -> {
                val lyrics = remember(song.id, song.title, song.artist) {
                    val parts = song.title.split(" ")
                    val lastWord = parts.lastOrNull()?.lowercase() ?: "música"
                    listOf(
                        "♪ ${song.title} ♪",
                        "Suena en el radio JFV",
                        "${parts.firstOrNull().orEmpty()} en la carretera",
                        "Toda la noche $lastWord",
                        "Con ${song.artist}",
                        "♪ ♪ ♪"
                    )
                }
                val activeLine = ((positionMs / 3500L) % lyrics.size).toInt()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    AlbumArtCard(
                        song = song,
                        size = if (isWide) 130.dp else 148.dp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    for (offset in -1..1) {
                        val idx = (activeLine + offset + lyrics.size) % lyrics.size
                        val isCenter = offset == 0
                        Text(
                            text = lyrics[idx],
                            fontSize = if (isCenter) 24.sp else 17.sp,
                            fontWeight = if (isCenter) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCenter) Color.White else Color.White.copy(alpha = 0.42f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }

            else -> {
                // BARRAS_CARATULA (5) or SIN_EFECTOS (4)
                val showBars = visualEffect == VisualEffect.BARRAS_CARATULA
                if (isWide) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AlbumArtCard(
                            song = song,
                            size = (stageHeight * 0.78f).coerceIn(190.dp, 280.dp)
                        )
                        if (showBars) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(230.dp)
                                    .padding(end = 4.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = song.artist.uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 14.dp)
                                )
                                Text(
                                    text = song.title.uppercase(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = accentColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OscilloscopeCanvas(
                                    spectrumBands = spectrumBands,
                                    isPlaying = isPlaying,
                                    fineEq = fineEq,
                                    accentColor = accentColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(68.dp)
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val artSize = (minOf(stageWidth * 0.68f, stageHeight * 0.52f)).coerceIn(160.dp, 260.dp)
                        AlbumArtCard(song = song, size = artSize)
                        if (showBars) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = song.artist.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = song.title.uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OscilloscopeCanvas(
                                spectrumBands = spectrumBands,
                                isPlaying = isPlaying,
                                fineEq = fineEq,
                                accentColor = accentColor,
                                modifier = Modifier
                                    .width(240.dp)
                                    .height(64.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumArtCard(
    song: Song,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(song.id, song.albumArtBytes) {
        song.albumArtBytes?.let { bytes ->
            try {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(RadioCard)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Carátula de ${song.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(song.primaryColor, Color(0xFF1A1A24)),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )
                drawCircle(
                    color = song.secondaryColor.copy(alpha = 0.9f),
                    radius = w * 0.26f,
                    center = Offset(w * 0.62f, h * 0.42f)
                )
                drawCircle(
                    color = Color(0x88000000),
                    radius = w * 0.055f,
                    center = Offset(w * 0.62f, h * 0.42f)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = song.artist.uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.068f).coerceIn(10f, 16f).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.folder,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = (size.value * 0.055f).coerceIn(9f, 13f).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SpinningVinylDisc(
    song: Song,
    isPlaying: Boolean,
    discSize: Dp
) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            angle = (angle + 2.4f) % 360f
            delay(16L)
        }
    }

    Box(
        modifier = Modifier.size(discSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            drawCircle(color = Color(0xFF0A0A0C), radius = radius)
            var r = radius * 0.46f
            while (r < radius - 8f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    radius = r,
                    style = Stroke(width = 1.5f)
                )
                r += 7f
            }
        }

        Box(
            modifier = Modifier
                .size(discSize * 0.44f)
                .rotate(angle)
                .clip(CircleShape)
        ) {
            AlbumArtCard(song = song, size = discSize * 0.44f)
        }

        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(RadioBg)
        )
    }
}

@Composable
fun OscilloscopeCanvas(
    spectrumBands: List<Float>,
    isPlaying: Boolean,
    fineEq: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "osc_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f

        if (fineEq) {
            val barCount = 16
            val barW = w / barCount
            for (i in 0 until barCount) {
                val band = spectrumBands.getOrElse((i * 24) / barCount) { 0f }
                val barH = (h * 0.36f * band).coerceAtLeast(3f)
                val barColor = when {
                    i < 5 -> Color(0xFFD0601A).copy(alpha = 0.35f)
                    i < 11 -> accentColor.copy(alpha = 0.32f)
                    else -> Color(0xFFFFD27A).copy(alpha = 0.28f)
                }
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(i * barW + 2f, h - barH),
                    size = Size((barW - 4f).coerceAtLeast(2f), barH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }

        val groups = FloatArray(4) { g ->
            var mx = 0f
            for (i in g * 6 until (g + 1) * 6) {
                mx = maxOf(mx, spectrumBands.getOrElse(i) { 0f })
            }
            mx
        }
        val activePhase = if (isPlaying) phase else 0f
        val amp = h * 0.38f

        for (layer in 1 downTo 0) {
            val path = Path()
            val scale = if (layer == 1) 0.6f else 1f
            val steps = 72
            for (p in 0..steps) {
                val xx = p.toFloat() / steps
                var yv = 0f
                for (hm in 1..4) {
                    yv += sin(xx * PI * 2 * (hm * 2 + 1) + activePhase * hm + layer).toFloat() * groups[hm - 1] / hm
                }
                yv *= sin(xx * PI).toFloat() * amp * scale
                val px = xx * w
                val py = cy + yv
                if (p == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            if (layer == 1) {
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.45f),
                    style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawPath(
                    path = path,
                    color = accentColor.copy(alpha = 0.22f),
                    style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = accentColor,
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

@Composable
fun QrMatrixCanvas(
    seedText: String,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(10.dp)
    ) {
        val n = 25
        val cell = size.minDimension / n
        var r = seedText.hashCode().toLong().let { if (it == 0L) 12345L else kotlin.math.abs(it) }
        fun nextRnd(): Float {
            r = (r * 16807L) % 2147483647L
            return r.toFloat() / 2147483647f
        }
        for (y in 0 until n) {
            for (x in 0 until n) {
                val isFinder = (x < 7 && y < 7) || (x > n - 8 && y < 7) || (x < 7 && y > n - 8)
                val fill = if (isFinder) {
                    val ox = if (x < 7) 0 else n - 7
                    val oy = if (y < 7) 0 else n - 7
                    val a = x - ox
                    val b = y - oy
                    a == 0 || a == 6 || b == 0 || b == 6 || (a in 2..4 && b in 2..4)
                } else {
                    nextRnd() > 0.54f
                }
                if (fill) {
                    drawRect(
                        color = Color(0xFF111111),
                        topLeft = Offset(x * cell, y * cell),
                        size = Size(cell + 0.5f, cell + 0.5f)
                    )
                }
            }
        }
    }
}
