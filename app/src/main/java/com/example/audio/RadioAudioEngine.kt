package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.ui.graphics.Color
import com.example.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

class RadioAudioEngine(
    private val context: Context,
    private val onProgress: (posMs: Long, durMs: Long) -> Unit,
    private val onSpectrum: (List<Float>) -> Unit,
    private val onTrackCompleted: () -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var synthJob: Job? = null
    private var tickerJob: Job? = null

    private var currentSong: Song? = null
    private var isPlayingState: Boolean = false
    private var synthPositionMs: Long = 0L
    private var eqGainsDb: List<Int> = listOf(0, 0, 0, 0, 0)

    private val bandValues = FloatArray(24)
    private var phaseCounter = 0.0

    fun loadSong(song: Song, autoStart: Boolean) {
        stopPlaybackInternal()
        currentSong = song
        synthPositionMs = 0L

        if (song.uriString != null) {
            try {
                val uri = Uri.parse(song.uriString)
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(context, uri)
                    setOnPreparedListener { preparedPlayer ->
                        attachEqualizer(preparedPlayer.audioSessionId)
                        onProgress(0L, preparedPlayer.duration.toLong().coerceAtLeast(song.durationMs))
                        if (autoStart) {
                            preparedPlayer.start()
                            isPlayingState = true
                            startTicker()
                        }
                    }
                    setOnCompletionListener {
                        isPlayingState = false
                        onTrackCompleted()
                    }
                    setOnErrorListener { _, _, _ ->
                        isPlayingState = false
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = mp
            } catch (_: Exception) {
                isPlayingState = false
            }
        } else {
            onProgress(0L, song.durationMs)
            if (autoStart) {
                play()
            }
        }
    }

    fun play() {
        val song = currentSong ?: return
        isPlayingState = true
        if (song.uriString != null) {
            mediaPlayer?.let { mp ->
                if (!mp.isPlaying) {
                    mp.start()
                }
            }
            startTicker()
        } else {
            startSynth(song)
            startTicker()
        }
    }

    fun pause() {
        isPlayingState = false
        mediaPlayer?.let { mp ->
            if (mp.isPlaying) {
                mp.pause()
            }
        }
        synthJob?.cancel()
        synthJob = null
    }

    fun seekTo(positionMs: Long) {
        val song = currentSong ?: return
        val clamped = positionMs.coerceIn(0L, max(1L, song.durationMs))
        synthPositionMs = clamped
        if (song.uriString != null) {
            try {
                mediaPlayer?.seekTo(clamped.toInt())
            } catch (_: Exception) {
            }
        }
        onProgress(clamped, song.durationMs)
    }

    fun setEqGains(gainsDb: List<Int>) {
        eqGainsDb = gainsDb
        applyEqualizerToHardware()
    }

    private fun attachEqualizer(audioSessionId: Int) {
        try {
            equalizer?.release()
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = true
            }
            applyEqualizerToHardware()
        } catch (_: Exception) {
            equalizer = null
        }
    }

    private fun applyEqualizerToHardware() {
        val eq = equalizer ?: return
        try {
            val numBands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()
            val targetFreqs = listOf(60_000, 230_000, 910_000, 3_600_000, 14_000_000)

            for (band in 0 until numBands) {
                val centerFreq = eq.getCenterFreq(band.toShort())
                val nearestIdx = targetFreqs.indices.minByOrNull { abs(targetFreqs[it] - centerFreq) } ?: 0
                val db = eqGainsDb.getOrElse(nearestIdx) { 0 }
                val level = (db * 100).coerceIn(minLevel, maxLevel).toShort()
                eq.setBandLevel(band.toShort(), level)
            }
        } catch (_: Exception) {
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var lastTime = System.currentTimeMillis()
            while (isActive) {
                delay(40L)
                val now = System.currentTimeMillis()
                val dt = (now - lastTime).coerceIn(1L, 200L)
                lastTime = now

                val song = currentSong
                if (song != null && isPlayingState) {
                    if (song.uriString != null) {
                        val mp = mediaPlayer
                        if (mp != null) {
                            try {
                                val pos = mp.currentPosition.toLong()
                                val dur = mp.duration.toLong().coerceAtLeast(song.durationMs)
                                onProgress(pos, dur)
                            } catch (_: Exception) {
                            }
                        }
                    } else {
                        synthPositionMs += dt
                        if (synthPositionMs >= song.durationMs) {
                            synthPositionMs = song.durationMs
                            onProgress(synthPositionMs, song.durationMs)
                            isPlayingState = false
                            synthJob?.cancel()
                            onTrackCompleted()
                            break
                        } else {
                            onProgress(synthPositionMs, song.durationMs)
                        }
                    }
                }
                updateSpectrum(song, isPlayingState)
            }
        }
    }

    private fun updateSpectrum(song: Song?, playing: Boolean) {
        phaseCounter += if (playing) 0.14 else 0.03
        val seed = song?.seed ?: 1
        for (i in 0 until 24) {
            val target = if (playing) {
                val eqBoost = 1f + (eqGainsDb[i * 5 / 24] / 24f)
                val wave1 = sin(phaseCounter * (1.2 + i * 0.17) + seed + i * 0.65)
                val wave2 = cos(phaseCounter * 0.65 + i * 1.1)
                val bassKick = if (i < 5) (sin(phaseCounter * 2.1).coerceAtLeast(0.0) * 0.45) else 0.0
                val raw = ((0.38 + 0.36 * abs(wave1 * wave2) + bassKick) * eqBoost).toFloat()
                raw.coerceIn(0.06f, 1.0f)
            } else {
                bandValues[i] * 0.82f
            }
            val factor = if (target > bandValues[i]) 0.55f else 0.22f
            bandValues[i] += (target - bandValues[i]) * factor
        }
        onSpectrum(bandValues.toList())
    }

    private fun startSynth(song: Song) {
        synthJob?.cancel()
        synthJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 22050
            val chunkSamples = 1024
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 2)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                null
            }

            if (track == null) return@launch

            try {
                track.play()
                val scale = intArrayOf(0, 2, 4, 5, 7, 9, 11)
                val chordDegrees = intArrayOf(0, 3, 4, 3)
                val melodyPattern = intArrayOf(0, 2, 4, 2, 5, 4, 2, 0)
                val baseFreq = 110.0 * 2.0.pow((song.seed % 5) / 12.0)
                val stepSec = 0.14 + (song.seed % 3) * 0.014
                val samplesPerStep = (sampleRate * stepSec).toInt()
                val buffer = ShortArray(chunkSamples)

                var sampleIndex = 0L
                var bassPhase = 0.0
                var leadPhase = 0.0
                var padPhase = 0.0

                while (isActive && isPlayingState) {
                    val lowGain = 1.0 + eqGainsDb[0] / 24.0
                    val midGain = 1.0 + eqGainsDb[2] / 24.0
                    val highGain = 1.0 + eqGainsDb[4] / 24.0

                    for (i in 0 until chunkSamples) {
                        val step = ((sampleIndex / samplesPerStep) % 64).toInt()
                        val posInStep = (sampleIndex % samplesPerStep).toDouble() / samplesPerStep
                        val p = step % 16
                        val bar = (step / 16) % 4
                        val rootDeg = chordDegrees[bar]

                        val bassFreq = (baseFreq * 0.5) * 2.0.pow(scale[rootDeg % 7] / 12.0)
                        val bassEnv = if (p % 4 == 0 || p % 4 == 3) {
                            (1.0 - posInStep).pow(1.6)
                        } else {
                            0.18 * (1.0 - posInStep)
                        }
                        bassPhase += 2.0 * PI * bassFreq / sampleRate
                        val bassSample = sin(bassPhase) * 0.28 * bassEnv * lowGain

                        val melDeg = (rootDeg + melodyPattern[p % 8] + (song.seed % 2) * 2) % 7
                        val octave = if (p > 11) 2.0 else 1.0
                        val leadFreq = baseFreq * 2.0 * octave * 2.0.pow(scale[melDeg] / 12.0)
                        val playLead = ((p * (song.seed % 4 + 2)) % 3) != 1
                        val leadEnv = if (playLead) (1.0 - posInStep).pow(2.2) else 0.0
                        leadPhase += 2.0 * PI * leadFreq / sampleRate
                        val leadSample = (sin(leadPhase) * 0.7 + sin(leadPhase * 2.0) * 0.25) * 0.14 * leadEnv * midGain

                        val padFreq = baseFreq * 2.0.pow(scale[(rootDeg + 2) % 7] / 12.0)
                        padPhase += 2.0 * PI * padFreq / sampleRate
                        val padSample = sin(padPhase) * 0.05 * midGain

                        // Soft percussive click on beat
                        val kickEnv = if (p == 0 || p == 8 || p == 11) {
                            if (posInStep < 0.25) (1.0 - posInStep / 0.25).pow(3.0) else 0.0
                        } else 0.0
                        val kickSample = sin(posInStep * 240.0) * 0.18 * kickEnv * lowGain

                        val hihatEnv = if (p % 2 == 0 && posInStep < 0.08) (1.0 - posInStep / 0.08) else 0.0
                        val hihatSample = (((sampleIndex * 1103515245L + 12345L) and 0xFFFF).toDouble() / 32768.0 - 1.0) *
                            0.045 * hihatEnv * highGain

                        val mixed = (bassSample + leadSample + padSample + kickSample + hihatSample)
                            .coerceIn(-0.95, 0.95)
                        buffer[i] = (mixed * 16000.0).toInt().toShort()
                        sampleIndex++
                    }
                    track.write(buffer, 0, chunkSamples)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun stopPlaybackInternal() {
        isPlayingState = false
        synthJob?.cancel()
        synthJob = null
        tickerJob?.cancel()
        tickerJob = null
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun release() {
        stopPlaybackInternal()
    }

    companion object {
        private val AUDIO_EXT_REGEX = Regex("\\.(mp3|m4a|ogg|wav|flac|aac)$", RegexOption.IGNORE_CASE)

        val SAMPLE_COLORS = listOf(
            Color(0xFFD0601A) to Color(0xFFFFB020),
            Color(0xFF2E6FD0) to Color(0xFF7AC0FF),
            Color(0xFF8A2ED0) to Color(0xFFE07AFF),
            Color(0xFF1F9A5A) to Color(0xFF7EE0A8),
            Color(0xFFC0304A) to Color(0xFFFF8AA0),
            Color(0xFFB08A10) to Color(0xFFFFE27A)
        )

        suspend fun loadAudioFromTreeUri(
            context: Context,
            treeUri: Uri,
            startingId: Long
        ): List<Song> = withContext(Dispatchers.IO) {
            val result = mutableListOf<Song>()
            var nextId = startingId
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootFolderName = rootDocId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Música" }
            scanTreeRecursive(context, treeUri, rootDocId, rootFolderName, result) {
                nextId++
            }
            result
        }

        private fun scanTreeRecursive(
            context: Context,
            treeUri: Uri,
            parentDocId: String,
            folderName: String,
            out: MutableList<Song>,
            nextIdProvider: () -> Long
        ) {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idIdx)
                    val displayName = cursor.getString(nameIdx) ?: continue
                    val mime = cursor.getString(mimeIdx) ?: ""
                    val lastMod = if (modIdx >= 0) cursor.getLong(modIdx) else System.currentTimeMillis()

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        scanTreeRecursive(context, treeUri, docId, displayName, out, nextIdProvider)
                    } else if (mime.startsWith("audio/") || AUDIO_EXT_REGEX.containsMatchIn(displayName)) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        out.add(extractSongMetadata(context, docUri, displayName, folderName, lastMod, nextIdProvider()))
                    }
                }
            }
        }

        suspend fun loadAudioFromUris(
            context: Context,
            uris: List<Uri>,
            startingId: Long
        ): List<Song> = withContext(Dispatchers.IO) {
            var nextId = startingId
            uris.mapNotNull { uri ->
                val name = queryDisplayName(context, uri) ?: uri.lastPathSegment ?: "Pista"
                if (AUDIO_EXT_REGEX.containsMatchIn(name) || context.contentResolver.getType(uri)?.startsWith("audio/") == true) {
                    extractSongMetadata(context, uri, name, "Música del dispositivo", System.currentTimeMillis(), nextId++)
                } else {
                    null
                }
            }
        }

        private fun queryDisplayName(context: Context, uri: Uri): String? {
            return try {
                context.contentResolver.query(
                    uri,
                    arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            } catch (_: Exception) {
                null
            }
        }

        private fun extractSongMetadata(
            context: Context,
            uri: Uri,
            fileName: String,
            folderName: String,
            lastModified: Long,
            id: Long
        ): Song {
            val cleanName = fileName.replace(AUDIO_EXT_REGEX, "").replace("_", " ").trim()
            val parts = cleanName.split(" - ")
            var title = if (parts.size > 1) parts[1].trim() else cleanName
            var artist = if (parts.size > 1) parts[0].trim() else "Desconocido"
            var durationMs = 180_000L
            var artBytes: ByteArray? = null

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.takeIf { it > 0L }?.let { durationMs = it }
                artBytes = retriever.embeddedPicture
            } catch (_: Exception) {
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }

            val pair = SAMPLE_COLORS[(id.toInt()) % SAMPLE_COLORS.size]
            return Song(
                id = id,
                originalTitle = title,
                title = title,
                artist = artist,
                folder = folderName,
                durationMs = durationMs,
                primaryColor = pair.first,
                secondaryColor = pair.second,
                hasCover = true,
                seed = id.toInt() * 7 + 3,
                uriString = uri.toString(),
                albumArtBytes = artBytes,
                dateAdded = lastModified
            )
        }
    }
}
