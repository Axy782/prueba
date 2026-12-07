package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RadioAudioEngine
import com.example.data.RadioPreferences
import com.example.model.CoverQuality
import com.example.model.GuideState
import com.example.model.PlaybackMode
import com.example.model.RadioScreen
import com.example.model.RadioUiState
import com.example.model.SettingsSection
import com.example.model.Song
import com.example.model.SongsTab
import com.example.model.SortOrder
import com.example.model.VisualEffect
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.NetworkInterface

class RadioViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = RadioPreferences(application)
    private var nextSongId = 1L
    private val playbackHistory = mutableListOf<Long>()
    private var toastJob: Job? = null
    private var guideJob: Job? = null
    private var coverJob: Job? = null

    private val _uiState = MutableStateFlow(
        RadioUiState(
            playbackMode = prefs.getPlaybackMode(),
            repeatOne = prefs.isRepeatOne(),
            visualEffect = prefs.getVisualEffect(),
            accentColorIndex = prefs.getAccentColorIndex(),
            autoplay = prefs.isAutoplay(),
            wifiAuto = prefs.isWifiAuto(),
            wifiControlOn = prefs.isWifiAuto(),
            fineEq = prefs.isFineEq(),
            autoCoverSearch = prefs.isAutoCoverSearch(),
            useEmbeddedCover = prefs.isUseEmbeddedCover(),
            coverQuality = prefs.getCoverQuality(),
            eqGainsDb = prefs.loadEqGains(),
            playlists = prefs.loadPlaylists(),
            localIpAddress = resolveLocalIp()
        )
    )
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()

    private val audioEngine = RadioAudioEngine(
        context = application,
        onProgress = { posMs, durMs ->
            _uiState.update { state ->
                if (state.guide.active) state else state.copy(positionMs = posMs, durationMs = durMs)
            }
        },
        onSpectrum = { bands ->
            _uiState.update { it.copy(spectrumBands = bands) }
        },
        onTrackCompleted = {
            viewModelScope.launch {
                onTrackEnded()
            }
        }
    )

    init {
        audioEngine.setEqGains(_uiState.value.eqGainsDb)
        bootRadio()
    }

    private fun bootRadio() {
        viewModelScope.launch {
            if (!prefs.isGuideSeen()) {
                delay(450L)
                showGuide()
            }
            delay(450L)
            loadSampleLibrary()
            val currentSongs = _uiState.value.songs
            val lastKey = prefs.getLastTrackKey()
            val initial = currentSongs.find { it.key == lastKey } ?: currentSongs.firstOrNull()
            if (initial != null) {
                buildQueue(initial.folder, initial.id)
                loadTrack(initial.id, autoStart = false)
            }
            if (prefs.isGuideSeen() && _uiState.value.autoplay && !_uiState.value.guide.active) {
                delay(300L)
                play()
            }
        }
    }

    private fun loadSampleLibrary() {
        val sampleData = linkedMapOf(
            "Bachatas" to listOf(
                Triple("Noche en la carretera", "Los del Cibao", 182),
                Triple("Amor de colmado", "Grupo Yaque", 204),
                Triple("Bachata del puente", "Ramón y su Güira", 197),
                Triple("Corazón de aluminio", "Los Euro", 215),
                Triple("Lluvia en Santiago", "Nelson R.", 188)
            ),
            "Merengue clásico" to listOf(
                Triple("Merengue pa' gozar", "La Banda JFV", 176),
                Triple("Tambora y güira", "Orquesta Mar", 192),
                Triple("El baile del carro", "Los Hermanos Peña", 168),
                Triple("Mañana de domingo", "Conjunto Típico", 201),
                Triple("Fiesta en el barrio", "Orquesta Sol", 184)
            ),
            "Salsa 90" to listOf(
                Triple("Salsa en la ruta", "Combo del Sur", 226),
                Triple("Timbal caliente", "Son Caribe", 233),
                Triple("Clave de oro", "La Sonora JFV", 219),
                Triple("Pa' la calle", "Grupo Caney", 241)
            )
        )

        val renamed = prefs.loadRenamedTitles()
        val deleted = prefs.loadDeletedKeys()
        val loaded = mutableListOf<Song>()
        var idx = 0
        sampleData.forEach { (folder, items) ->
            items.forEach { (title, artist, sec) ->
                val colors = RadioAudioEngine.SAMPLE_COLORS[idx % RadioAudioEngine.SAMPLE_COLORS.size]
                val displayTitle = renamed["$title|$folder"] ?: title
                val song = Song(
                    id = nextSongId++,
                    originalTitle = title,
                    title = displayTitle,
                    artist = artist,
                    folder = folder,
                    durationMs = sec * 1000L,
                    primaryColor = colors.first,
                    secondaryColor = colors.second,
                    hasCover = (idx % 3) != 2,
                    seed = idx * 7 + 3,
                    dateAdded = idx.toLong()
                )
                if (!deleted.contains(song.key)) {
                    loaded.add(song)
                }
                idx++
            }
        }
        _uiState.update {
            it.copy(
                songs = loaded,
                usbStatusMessage = "${loaded.size} canciones en el USB"
            )
        }
    }

    private fun buildQueue(folder: String, startSongId: Long?) {
        val state = _uiState.value
        val sourceList = if (state.playbackMode == PlaybackMode.ALEAT_TODO) {
            state.songs
        } else {
            state.songs.filter { it.folder == folder }
        }
        var ids = sourceList.map { it.id }
        if (state.playbackMode != PlaybackMode.EN_ORDEN) {
            ids = ids.shuffled().toMutableList()
            if (startSongId != null) {
                ids = ids.filter { it != startSongId }.toMutableList()
                ids.add(0, startSongId)
            }
        }
        val pos = if (startSongId != null) ids.indexOf(startSongId).coerceAtLeast(0) else 0
        _uiState.update { it.copy(queueIds = ids, queuePos = pos) }
    }

    private fun loadTrack(songId: Long, autoStart: Boolean) {
        val song = _uiState.value.songs.find { it.id == songId } ?: return
        if (playbackHistory.lastOrNull() != songId) {
            playbackHistory.add(songId)
            if (playbackHistory.size > 60) playbackHistory.removeAt(0)
        }
        prefs.setLastTrackKey(song.key)
        _uiState.update {
            it.copy(
                currentSongId = song.id,
                positionMs = 0L,
                durationMs = song.durationMs,
                isPlaying = autoStart
            )
        }
        audioEngine.loadSong(song, autoStart)
    }

    fun play() {
        val state = _uiState.value
        if (state.guide.active) return
        val song = state.currentSong
        if (song == null) {
            val first = state.songs.firstOrNull()
            if (first != null) {
                buildQueue(first.folder, first.id)
                loadTrack(first.id, autoStart = true)
            } else {
                showToast("No hay música. Ajustes › Música")
            }
            return
        }
        _uiState.update { it.copy(isPlaying = true) }
        audioEngine.play()
    }

    fun pause() {
        _uiState.update { it.copy(isPlaying = false) }
        audioEngine.pause()
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (state.guide.active) {
            toggleGuidePlayPause()
            return
        }
        if (state.isPlaying) pause() else play()
    }

    fun nextTrack(isAutoEnd: Boolean = false) {
        val state = _uiState.value
        if (state.guide.active) {
            guideNextStep()
            return
        }
        if (state.queueIds.isEmpty()) return
        if (isAutoEnd && state.repeatOne) {
            seekTo(0L)
            play()
            return
        }
        val nextPos = (state.queuePos + 1) % state.queueIds.size
        _uiState.update { it.copy(queuePos = nextPos) }
        loadTrack(state.queueIds[nextPos], autoStart = true)
    }

    fun previousTrack() {
        val state = _uiState.value
        if (state.guide.active) {
            guidePreviousStep()
            return
        }
        if (state.queueIds.isEmpty()) return
        if (state.positionMs > 3000L) {
            seekTo(0L)
            showToast("Desde el principio")
            return
        }
        while (playbackHistory.size >= 2) {
            playbackHistory.removeAt(playbackHistory.lastIndex)
            val prevId = playbackHistory.last()
            val idx = state.queueIds.indexOf(prevId)
            if (idx >= 0) {
                playbackHistory.removeAt(playbackHistory.lastIndex)
                _uiState.update { it.copy(queuePos = idx) }
                loadTrack(state.queueIds[idx], autoStart = true)
                return
            }
        }
        val prevPos = (state.queuePos - 1 + state.queueIds.size) % state.queueIds.size
        _uiState.update { it.copy(queuePos = prevPos) }
        loadTrack(state.queueIds[prevPos], autoStart = true)
    }

    private fun onTrackEnded() {
        nextTrack(isAutoEnd = true)
    }

    fun seekTo(ms: Long) {
        val state = _uiState.value
        if (state.guide.active) {
            guideSeekTo(ms)
            return
        }
        _uiState.update { it.copy(positionMs = ms) }
        audioEngine.seekTo(ms)
    }

    fun cyclePlaybackMode(): String {
        val nextMode = _uiState.value.playbackMode.next()
        prefs.setPlaybackMode(nextMode)
        _uiState.update { it.copy(playbackMode = nextMode) }
        _uiState.value.currentSong?.let { buildQueue(it.folder, it.id) }
        showToast(nextMode.label)
        return nextMode.label
    }

    fun setPlaybackMode(mode: PlaybackMode) {
        prefs.setPlaybackMode(mode)
        _uiState.update { it.copy(playbackMode = mode) }
        _uiState.value.currentSong?.let { buildQueue(it.folder, it.id) }
        showToast(mode.label)
    }

    fun toggleRepeatOne(): String {
        val next = !_uiState.value.repeatOne
        prefs.setRepeatOne(next)
        _uiState.update { it.copy(repeatOne = next) }
        val label = if (next) "Repite 1" else "Sigue"
        showToast(label)
        return label
    }

    fun setRepeatOne(repeat: Boolean) {
        prefs.setRepeatOne(repeat)
        _uiState.update { it.copy(repeatOne = repeat) }
    }

    fun cycleVisualEffect(): String {
        val next = _uiState.value.visualEffect.next()
        prefs.setVisualEffect(next)
        _uiState.update { it.copy(visualEffect = next) }
        showToast(next.toastName)
        return next.toastName
    }

    fun setVisualEffect(effect: VisualEffect) {
        prefs.setVisualEffect(effect)
        _uiState.update { it.copy(visualEffect = effect) }
    }

    fun setAccentColorIndex(index: Int) {
        prefs.setAccentColorIndex(index)
        _uiState.update { it.copy(accentColorIndex = index) }
    }

    fun toggleFavorite(): String? {
        val song = _uiState.value.currentSong
        if (song == null) {
            showToast("Pon una canción primero")
            return null
        }
        val currentMap = _uiState.value.playlists.toMutableMap()
        val favs = (currentMap["Favoritas"] ?: emptyList()).toMutableList()
        val added: Boolean
        if (favs.contains(song.key)) {
            favs.remove(song.key)
            added = false
        } else {
            favs.add(song.key)
            added = true
        }
        currentMap["Favoritas"] = favs
        prefs.savePlaylists(currentMap)
        _uiState.update { it.copy(playlists = currentMap) }
        val msg = if (added) "★ Agregada a Favoritas" else "Quitada de Favoritas"
        showToast(msg)
        return msg
    }

    fun isSongInPlaylist(playlistName: String, song: Song): Boolean {
        return _uiState.value.playlists[playlistName]?.contains(song.key) == true
    }

    fun addSongToPlaylist(playlistName: String, song: Song) {
        val cleanName = playlistName.trim()
        if (cleanName.isEmpty()) return
        val currentMap = _uiState.value.playlists.toMutableMap()
        val items = (currentMap[cleanName] ?: emptyList()).toMutableList()
        if (!items.contains(song.key)) {
            items.add(song.key)
        }
        currentMap[cleanName] = items
        prefs.savePlaylists(currentMap)
        _uiState.update { it.copy(playlists = currentMap) }
        showToast("Agregada a $cleanName")
    }

    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val currentMap = _uiState.value.playlists.toMutableMap()
        if (!currentMap.containsKey(clean)) {
            currentMap[clean] = emptyList()
            prefs.savePlaylists(currentMap)
            _uiState.update { it.copy(playlists = currentMap) }
            showToast("Lista «$clean» creada")
        }
    }

    fun deletePlaylist(name: String) {
        if (name == "Favoritas") return
        val currentMap = _uiState.value.playlists.toMutableMap()
        currentMap.remove(name)
        prefs.savePlaylists(currentMap)
        _uiState.update {
            it.copy(
                playlists = currentMap,
                openPlaylist = if (it.openPlaylist == name) null else it.openPlaylist
            )
        }
        showToast("Lista eliminada")
    }

    fun renameSong(song: Song, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        prefs.saveRenamedTitle(song.originalTitle, song.folder, clean)
        _uiState.update { state ->
            state.copy(
                songs = state.songs.map { if (it.id == song.id) it.copy(title = clean) else it }
            )
        }
        showToast("Nombre actualizado")
    }

    fun deleteSong(song: Song) {
        prefs.addDeletedKey(song.key)
        val state = _uiState.value
        val wasCurrent = state.currentSongId == song.id
        val wasPlaying = state.isPlaying
        val updatedSongs = state.songs.filter { it.id != song.id }
        val updatedQueue = state.queueIds.filter { it != song.id }
        _uiState.update {
            it.copy(
                songs = updatedSongs,
                queueIds = updatedQueue
            )
        }
        if (wasCurrent) {
            if (updatedQueue.isNotEmpty()) {
                val newPos = state.queuePos.coerceAtMost(updatedQueue.lastIndex).coerceAtLeast(0)
                _uiState.update { it.copy(queuePos = newPos) }
                loadTrack(updatedQueue[newPos], autoStart = wasPlaying)
            } else {
                pause()
                _uiState.update { it.copy(currentSongId = null, positionMs = 0L, durationMs = 0L) }
            }
        }
        showToast("Borrada")
    }

    fun setEqBand(bandIndex: Int, gainDb: Int) {
        val current = _uiState.value.eqGainsDb.toMutableList()
        if (bandIndex in current.indices) {
            current[bandIndex] = gainDb.coerceIn(-12, 12)
            prefs.saveEqGains(current)
            audioEngine.setEqGains(current)
            _uiState.update { it.copy(eqGainsDb = current) }
        }
    }

    fun resetEqFlat() {
        val flat = listOf(0, 0, 0, 0, 0)
        prefs.saveEqGains(flat)
        audioEngine.setEqGains(flat)
        _uiState.update { it.copy(eqGainsDb = flat) }
    }

    fun playFromFolderOrAll(song: Song, customPlaylist: String? = null, customIds: List<Long>? = null) {
        if (_uiState.value.guide.active) {
            closeGuide(noAutoPlay = true)
        }
        if (customPlaylist != null && customIds != null) {
            val pos = customIds.indexOf(song.id).coerceAtLeast(0)
            _uiState.update {
                it.copy(
                    queueIds = customIds,
                    queuePos = pos,
                    currentScreen = RadioScreen.Player
                )
            }
        } else {
            prefs.setPlaybackMode(PlaybackMode.EN_ORDEN)
            _uiState.update {
                it.copy(
                    playbackMode = PlaybackMode.EN_ORDEN,
                    currentScreen = RadioScreen.Player
                )
            }
            buildQueue(song.folder, song.id)
        }
        loadTrack(song.id, autoStart = true)
    }

    fun playFolderShuffle(folder: String) {
        val folderSongs = _uiState.value.songs.filter { it.folder == folder }
        if (folderSongs.isEmpty()) return
        prefs.setPlaybackMode(PlaybackMode.ALEAT_CARPETA)
        _uiState.update {
            it.copy(
                playbackMode = PlaybackMode.ALEAT_CARPETA,
                currentScreen = RadioScreen.Player
            )
        }
        val chosen = folderSongs.random()
        buildQueue(folder, chosen.id)
        loadTrack(chosen.id, autoStart = true)
    }

    // Navigation & Songs screen state
    fun openScreen(screen: RadioScreen) {
        _uiState.update {
            it.copy(
                currentScreen = screen,
                settingsSection = if (screen == RadioScreen.Settings) SettingsSection.MENU else it.settingsSection
            )
        }
    }

    fun openSettingsSection(section: SettingsSection) {
        _uiState.update { it.copy(settingsSection = section) }
    }

    fun navigateBackFromSettings(): Boolean {
        val state = _uiState.value
        return if (state.settingsSection != SettingsSection.MENU) {
            _uiState.update { it.copy(settingsSection = SettingsSection.MENU) }
            true
        } else {
            _uiState.update { it.copy(currentScreen = RadioScreen.Player) }
            true
        }
    }

    fun navigateBackFromSongs() {
        val state = _uiState.value
        if (state.openFolder != null || state.openPlaylist != null) {
            _uiState.update { it.copy(openFolder = null, openPlaylist = null) }
        } else {
            _uiState.update { it.copy(currentScreen = RadioScreen.Player) }
        }
    }

    fun selectSongsTab(tab: SongsTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                openFolder = null,
                openPlaylist = null,
                searchQuery = ""
            )
        }
    }

    fun setOpenFolder(folder: String?) {
        _uiState.update { it.copy(openFolder = folder) }
    }

    fun setOpenPlaylist(playlist: String?) {
        _uiState.update { it.copy(openPlaylist = playlist) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    // USB & Local folder linking
    fun detectUsbMusic(onComplete: ((Int) -> Unit)? = null) {
        showToast("Buscando la memoria USB…")
        viewModelScope.launch {
            delay(1100L)
            val hasRealFiles = _uiState.value.songs.any { it.uriString != null }
            if (!hasRealFiles) {
                loadSampleLibrary()
            }
            val state = _uiState.value
            if (state.currentSongId == null && state.songs.isNotEmpty()) {
                val first = state.songs.first()
                buildQueue(first.folder, first.id)
                loadTrack(first.id, autoStart = false)
            }
            val count = _uiState.value.songs.size
            _uiState.update { it.copy(usbStatusMessage = "USB: $count canciones (solo memoria USB)") }
            showToast("USB: $count canciones")
            onComplete?.invoke(count)
        }
    }

    fun linkFolderTree(treeUri: Uri) {
        val app = getApplication<Application>()
        try {
            app.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        showToast("Escaneando carpeta de música…")
        viewModelScope.launch {
            val scanned = RadioAudioEngine.loadAudioFromTreeUri(app, treeUri, nextSongId)
            if (scanned.isEmpty()) {
                showToast("No hay música en esa carpeta")
                return@launch
            }
            nextSongId += scanned.size + 1
            pause()
            playbackHistory.clear()
            _uiState.update {
                it.copy(
                    songs = scanned,
                    openFolder = null,
                    usbStatusMessage = "Carpeta vinculada: ${scanned.size} canciones"
                )
            }
            val first = scanned.first()
            buildQueue(first.folder, first.id)
            loadTrack(first.id, autoStart = false)
            showToast("Carpeta vinculada: ${scanned.size} canciones")
        }
    }

    fun linkAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val app = getApplication<Application>()
        showToast("Cargando archivos de audio…")
        viewModelScope.launch {
            val scanned = RadioAudioEngine.loadAudioFromUris(app, uris, nextSongId)
            if (scanned.isEmpty()) {
                showToast("No se encontraron archivos de audio válidos")
                return@launch
            }
            nextSongId += scanned.size + 1
            pause()
            playbackHistory.clear()
            _uiState.update {
                it.copy(
                    songs = scanned,
                    openFolder = null,
                    usbStatusMessage = "Archivos cargados: ${scanned.size} canciones"
                )
            }
            val first = scanned.first()
            buildQueue(first.folder, first.id)
            loadTrack(first.id, autoStart = false)
            showToast("${scanned.size} canciones cargadas")
        }
    }

    fun sortSongs(order: SortOrder) {
        _uiState.update { state ->
            val sorted = when (order) {
                SortOrder.NOMBRE -> state.songs.sortedBy { it.title.lowercase() }
                SortOrder.ARTISTA -> state.songs.sortedBy { it.artist.lowercase() }
                SortOrder.FECHA -> state.songs.sortedBy { it.dateAdded }
            }
            state.copy(songs = sorted)
        }
        showToast("Ordenado por ${order.label}")
    }

    // Settings toggles
    fun setAutoCoverSearch(enabled: Boolean) {
        prefs.setAutoCoverSearch(enabled)
        _uiState.update { it.copy(autoCoverSearch = enabled) }
    }

    fun setUseEmbeddedCover(enabled: Boolean) {
        prefs.setUseEmbeddedCover(enabled)
        _uiState.update { it.copy(useEmbeddedCover = enabled) }
    }

    fun setCoverQuality(quality: CoverQuality) {
        prefs.setCoverQuality(quality)
        _uiState.update { it.copy(coverQuality = quality) }
    }

    fun downloadMissingCovers() {
        val missingIds = _uiState.value.songs.filter { !it.hasCover }.map { it.id }
        if (missingIds.isEmpty()) {
            _uiState.update { it.copy(coverDownloadStatus = "Todas las canciones tienen carátula.") }
            return
        }
        coverJob?.cancel()
        coverJob = viewModelScope.launch {
            missingIds.forEachIndexed { idx, id ->
                delay(350L)
                _uiState.update { state ->
                    state.copy(
                        songs = state.songs.map { if (it.id == id) it.copy(hasCover = true) else it },
                        coverDownloadStatus = "Descargando ${idx + 1} de ${missingIds.size}…"
                    )
                }
            }
            _uiState.update {
                it.copy(coverDownloadStatus = "Listo: ${missingIds.size} carátulas nuevas")
            }
        }
    }

    fun setFineEq(enabled: Boolean) {
        prefs.setFineEq(enabled)
        _uiState.update { it.copy(fineEq = enabled) }
    }

    fun setAutoplay(enabled: Boolean) {
        prefs.setAutoplay(enabled)
        _uiState.update { it.copy(autoplay = enabled) }
    }

    fun setWifiAuto(enabled: Boolean) {
        prefs.setWifiAuto(enabled)
        _uiState.update { it.copy(wifiAuto = enabled) }
    }

    fun toggleWifiControl() {
        _uiState.update {
            it.copy(
                wifiControlOn = !it.wifiControlOn,
                localIpAddress = resolveLocalIp()
            )
        }
    }

    // =========================================================================
    // Interactive 9-step Guía de inicio
    // =========================================================================
    fun showGuide() {
        if (_uiState.value.guide.active) return
        if (_uiState.value.isPlaying) pause()
        _uiState.update {
            it.copy(
                currentScreen = RadioScreen.Player,
                guide = GuideState(
                    active = true,
                    stepIndex = 0,
                    stepElapsedMs = 0L,
                    paused = false
                )
            )
        }
        startGuideTicker()
    }

    fun closeGuide(noAutoPlay: Boolean = false) {
        if (!_uiState.value.guide.active) return
        guideJob?.cancel()
        guideJob = null
        prefs.setGuideSeen(true)
        val shouldAutoPlay = !(noAutoPlay || _uiState.value.guide.noAutoOnFinish)
        _uiState.update { it.copy(guide = GuideState(active = false)) }
        if (shouldAutoPlay) {
            viewModelScope.launch {
                var attempts = 0
                while (attempts < 15) {
                    if (_uiState.value.guide.active || _uiState.value.isPlaying) return@launch
                    if (_uiState.value.songs.isNotEmpty()) {
                        play()
                        showToast("▶ Sonando")
                        return@launch
                    }
                    attempts++
                    delay(500L)
                }
            }
        }
    }

    private fun startGuideTicker() {
        guideJob?.cancel()
        guideJob = viewModelScope.launch {
            var last = System.currentTimeMillis()
            while (isActive) {
                delay(40L)
                val now = System.currentTimeMillis()
                val dt = (now - last).coerceIn(1L, 150L)
                last = now

                val state = _uiState.value
                val g = state.guide
                if (!g.active) break

                val pauseActive = g.paused || g.pauseUntilMs > now || state.currentScreen != RadioScreen.Player
                if (!pauseActive) {
                    val newElapsed = g.stepElapsedMs + dt
                    val limit = if (g.stepIndex == GuideState.TOTAL_STEPS - 1) {
                        GuideState.LAST_STEP_DURATION_MS
                    } else {
                        GuideState.STEP_DURATION_MS
                    }
                    if (newElapsed >= limit) {
                        if (g.stepIndex >= GuideState.TOTAL_STEPS - 1) {
                            closeGuide()
                            break
                        } else {
                            guideGoToStep(g.stepIndex + 1)
                        }
                    } else {
                        _uiState.update { s -> s.copy(guide = s.guide.copy(stepElapsedMs = newElapsed)) }
                    }
                }
            }
        }
    }

    private fun guideGoToStep(step: Int) {
        if (step < 0) return
        if (step >= GuideState.TOTAL_STEPS) {
            closeGuide()
            return
        }
        _uiState.update {
            it.copy(
                guide = it.guide.copy(
                    stepIndex = step,
                    stepElapsedMs = 0L,
                    feedbackText = null,
                    userTouchedStep = false,
                    pauseUntilMs = 0L
                )
            )
        }
    }

    fun toggleGuidePlayPause() {
        _uiState.update {
            it.copy(
                guide = it.guide.copy(
                    paused = !it.guide.paused,
                    pauseUntilMs = 0L
                )
            )
        }
    }

    fun guideNextStep() {
        val step = _uiState.value.guide.stepIndex
        if (step < GuideState.TOTAL_STEPS - 1) {
            guideGoToStep(step + 1)
        }
    }

    fun guidePreviousStep() {
        val g = _uiState.value.guide
        if (g.stepElapsedMs > 2500L || g.stepIndex == 0) {
            guideGoToStep(g.stepIndex)
        } else {
            guideGoToStep(g.stepIndex - 1)
        }
    }

    fun guideSeekTo(totalMs: Long) {
        val step = (totalMs / GuideState.STEP_DURATION_MS).toInt().coerceIn(0, GuideState.TOTAL_STEPS - 1)
        val offset = (totalMs - step * GuideState.STEP_DURATION_MS).coerceAtLeast(0L)
        _uiState.update {
            it.copy(
                guide = it.guide.copy(
                    stepIndex = step,
                    stepElapsedMs = offset,
                    feedbackText = null
                )
            )
        }
    }

    fun pauseGuideTemporarily(durationMs: Long = 6000L) {
        val until = System.currentTimeMillis() + durationMs
        _uiState.update { it.copy(guide = it.guide.copy(pauseUntilMs = until)) }
    }

    fun performGuideAction(action: String, onOpenEqDialog: () -> Unit, onOpenWifiDialog: () -> Unit, onVoiceSearch: () -> Unit) {
        val now = System.currentTimeMillis()
        val pauseUntil = now + if (action == "wifi") 12000L else 7000L
        _uiState.update {
            it.copy(guide = it.guide.copy(userTouchedStep = true, pauseUntilMs = pauseUntil))
        }

        when (action) {
            "escuchar" -> closeGuide()
            "pausa" -> {
                toggleGuidePlayPause()
                val msg = if (_uiState.value.guide.paused) {
                    "Guía en pausa · así pausas la música"
                } else {
                    "Sigue sonando"
                }
                setGuideFeedback(msg)
            }
            "modo" -> {
                val label = cyclePlaybackMode()
                _uiState.update { it.copy(guide = it.guide.copy(interactiveModeLabel = label)) }
                setGuideFeedback(label)
            }
            "repetir" -> {
                val label = toggleRepeatOne()
                _uiState.update { it.copy(guide = it.guide.copy(interactiveRepeatLabel = label)) }
                setGuideFeedback(label)
            }
            "usb" -> {
                setGuideFeedback("Buscando música en el USB…")
                detectUsbMusic { count ->
                    setGuideFeedback(if (count > 0) "Listo: $count canciones en el USB" else "No encontré música en el USB")
                }
            }
            "carpeta" -> {
                _uiState.update { it.copy(guide = it.guide.copy(noAutoOnFinish = true)) }
                closeGuide(noAutoPlay = true)
                openScreen(RadioScreen.Settings)
                openSettingsSection(SettingsSection.MUSICA)
            }
            "canciones" -> {
                _uiState.update { it.copy(guide = it.guide.copy(noAutoOnFinish = true)) }
                closeGuide(noAutoPlay = true)
                openScreen(RadioScreen.Songs)
            }
            "voz" -> {
                _uiState.update { it.copy(guide = it.guide.copy(noAutoOnFinish = true)) }
                closeGuide(noAutoPlay = true)
                openScreen(RadioScreen.Songs)
                onVoiceSearch()
            }
            "fav" -> {
                val res = toggleFavorite()
                setGuideFeedback(res ?: "Pon una canción y toca ★")
            }
            "lista" -> {
                val msg = if (_uiState.value.currentSong != null) {
                    "Toca + Lista abajo, junto a ★"
                } else {
                    "Pon una canción y toca + Lista"
                }
                setGuideFeedback(msg)
            }
            "vista" -> {
                val name = cycleVisualEffect()
                setGuideFeedback("Vista: ${name.lowercase()}")
            }
            "eq" -> {
                if (_uiState.value.currentSong == null) {
                    setGuideFeedback("Pon una canción para usar el EQ")
                } else {
                    if (!_uiState.value.guide.paused) toggleGuidePlayPause()
                    onOpenEqDialog()
                }
            }
            "caratulas" -> {
                _uiState.update { it.copy(guide = it.guide.copy(noAutoOnFinish = true)) }
                closeGuide(noAutoPlay = true)
                openScreen(RadioScreen.Settings)
                openSettingsSection(SettingsSection.CARATULAS)
            }
            "wifi" -> {
                _uiState.update { it.copy(wifiControlOn = true, localIpAddress = resolveLocalIp()) }
                onOpenWifiDialog()
                setGuideFeedback("Control del celular encendido")
            }
        }
    }

    private fun setGuideFeedback(text: String) {
        _uiState.update {
            it.copy(
                guide = it.guide.copy(
                    feedbackText = text,
                    feedbackStartedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun resetRadioAsFreshInstall() {
        pause()
        prefs.clearAll()
        playbackHistory.clear()
        _uiState.update {
            RadioUiState(
                localIpAddress = resolveLocalIp()
            )
        }
        loadSampleLibrary()
        val first = _uiState.value.songs.firstOrNull()
        if (first != null) {
            buildQueue(first.folder, first.id)
            loadTrack(first.id, autoStart = false)
        }
        showGuide()
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun resolveLocalIp(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "192.168.43.120"
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress ?: "192.168.43.120"
                    }
                }
            }
            "192.168.43.120"
        } catch (_: Exception) {
            "192.168.43.120"
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}

fun formatTimeMs(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSec = safeMs / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "$min:${sec.toString().padStart(2, '0')}"
}
