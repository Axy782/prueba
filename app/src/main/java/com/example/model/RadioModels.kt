package com.example.model

import androidx.compose.ui.graphics.Color

data class Song(
    val id: Long,
    val originalTitle: String,
    val title: String,
    val artist: String,
    val folder: String,
    val durationMs: Long,
    val primaryColor: Color,
    val secondaryColor: Color,
    val hasCover: Boolean,
    val seed: Int,
    val uriString: String? = null,
    val albumArtBytes: ByteArray? = null,
    val dateAdded: Long = 0L
) {
    val key: String get() = "$folder/$originalTitle"
}

enum class PlaybackMode(val label: String) {
    EN_ORDEN("En orden"),
    ALEAT_CARPETA("Aleat. carpeta"),
    ALEAT_TODO("Aleat. todo USB");

    fun next(): PlaybackMode = entries[(ordinal + 1) % entries.size]
}

enum class VisualEffect(
    val code: Int,
    val toastName: String,
    val settingsLabel: String
) {
    BARRAS_CARATULA(5, "Ecualizador con carátula", "Barras con carátula"),
    DISCO_GIRANDO(6, "Disco girando", "Disco girando"),
    LETRAS(7, "Letras", "Letras"),
    SIN_EFECTOS(4, "Sin efectos", "Sin efectos");

    fun next(): VisualEffect = when (this) {
        BARRAS_CARATULA -> DISCO_GIRANDO
        DISCO_GIRANDO -> LETRAS
        LETRAS -> SIN_EFECTOS
        SIN_EFECTOS -> BARRAS_CARATULA
    }
}

enum class SortOrder(val label: String) {
    NOMBRE("Nombre"),
    ARTISTA("Artista"),
    FECHA("Fecha")
}

enum class CoverQuality(val label: String) {
    NORMAL("Normal"),
    ALTA("Alta"),
    MAXIMA("Máxima")
}

enum class SongsTab(val label: String) {
    CARPETAS("Carpetas"),
    LISTAS("Listas"),
    VIDEOS("Videos")
}

sealed interface RadioScreen {
    data object Player : RadioScreen
    data object Songs : RadioScreen
    data object Settings : RadioScreen
}

enum class SettingsSection(val title: String) {
    MENU("Configuración"),
    MUSICA("Música"),
    CARATULAS("Carátulas"),
    APARIENCIA("Apariencia"),
    REPRODUCCION("Reproducción"),
    WIFI("Control del celular")
}

data class GuideState(
    val active: Boolean = false,
    val stepIndex: Int = 0,
    val stepElapsedMs: Long = 0L,
    val paused: Boolean = false,
    val pauseUntilMs: Long = 0L,
    val noAutoOnFinish: Boolean = false,
    val feedbackText: String? = null,
    val feedbackStartedAtMs: Long = 0L,
    val interactiveModeLabel: String? = null,
    val interactiveRepeatLabel: String? = null,
    val userTouchedStep: Boolean = false
) {
    companion object {
        const val TOTAL_STEPS = 9
        const val STEP_DURATION_MS = 9000L
        const val LAST_STEP_DURATION_MS = 7000L
        const val TOTAL_DURATION_MS = TOTAL_STEPS * STEP_DURATION_MS
    }
}

data class RadioUiState(
    val currentScreen: RadioScreen = RadioScreen.Player,
    val settingsSection: SettingsSection = SettingsSection.MENU,
    val songs: List<Song> = emptyList(),
    val queueIds: List<Long> = emptyList(),
    val queuePos: Int = -1,
    val currentSongId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val spectrumBands: List<Float> = List(24) { 0f },
    val playbackMode: PlaybackMode = PlaybackMode.EN_ORDEN,
    val repeatOne: Boolean = false,
    val visualEffect: VisualEffect = VisualEffect.BARRAS_CARATULA,
    val accentColorIndex: Int = 0,
    val autoplay: Boolean = true,
    val wifiControlOn: Boolean = false,
    val wifiAuto: Boolean = false,
    val localIpAddress: String = "192.168.43.120",
    val fineEq: Boolean = true,
    val autoCoverSearch: Boolean = true,
    val useEmbeddedCover: Boolean = true,
    val coverQuality: CoverQuality = CoverQuality.ALTA,
    val coverDownloadStatus: String = "",
    val eqGainsDb: List<Int> = listOf(0, 0, 0, 0, 0),
    val playlists: Map<String, List<String>> = mapOf("Favoritas" to emptyList()),
    val selectedTab: SongsTab = SongsTab.CARPETAS,
    val openFolder: String? = null,
    val openPlaylist: String? = null,
    val searchQuery: String = "",
    val guide: GuideState = GuideState(),
    val toastMessage: String? = null,
    val usbStatusMessage: String = ""
) {
    val currentSong: Song? get() = songs.find { it.id == currentSongId }
}
