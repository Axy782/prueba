package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.CoverQuality
import com.example.model.PlaybackMode
import com.example.model.RadioUiState
import com.example.model.SettingsSection
import com.example.model.SortOrder
import com.example.model.VisualEffect
import com.example.ui.components.QrMatrixCanvas
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.RadioBg
import com.example.ui.theme.RadioBorder
import com.example.ui.theme.RadioCard
import com.example.ui.theme.RadioCardElevated
import com.example.ui.theme.RadioMuted
import com.example.ui.theme.RadioSurfaceBar
import com.example.ui.theme.RadioTextPrimary

@Composable
fun SettingsScreen(
    state: RadioUiState,
    accentColor: Color,
    onBack: () -> Unit,
    onOpenSection: (SettingsSection) -> Unit,
    onOpenGuide: () -> Unit,
    onDetectUsb: () -> Unit,
    onPickFolder: () -> Unit,
    onPickAudioFiles: () -> Unit,
    onSortSongs: (SortOrder) -> Unit,
    onSetAutoCoverSearch: (Boolean) -> Unit,
    onSetUseEmbeddedCover: (Boolean) -> Unit,
    onSetCoverQuality: (CoverQuality) -> Unit,
    onDownloadMissingCovers: () -> Unit,
    onSetVisualEffect: (VisualEffect) -> Unit,
    onSetFineEq: (Boolean) -> Unit,
    onSetAccentColorIndex: (Int) -> Unit,
    onSetAutoplay: (Boolean) -> Unit,
    onSetPlaybackMode: (PlaybackMode) -> Unit,
    onSetRepeatOne: (Boolean) -> Unit,
    onSetWifiAuto: (Boolean) -> Unit,
    onToggleWifiControl: () -> Unit,
    onResetFreshInstall: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val backLabel = if (state.settingsSection == SettingsSection.MENU) "Reproduciendo" else "Menú"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RadioBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RadioSurfaceBar)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                    .testTag("settings_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(backLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Text(
                text = state.settingsSection.title,
                color = RadioTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            when (state.settingsSection) {
                SettingsSection.MENU -> {
                    SettingsMenuContent(
                        accentColor = accentColor,
                        onOpenSection = onOpenSection,
                        onOpenGuide = onOpenGuide,
                        onResetFreshInstall = onResetFreshInstall
                    )
                }

                SettingsSection.MUSICA -> {
                    MusicaSettingsSection(
                        state = state,
                        accentColor = accentColor,
                        onDetectUsb = onDetectUsb,
                        onPickFolder = onPickFolder,
                        onPickAudioFiles = onPickAudioFiles,
                        onSortSongs = onSortSongs
                    )
                }

                SettingsSection.CARATULAS -> {
                    CaratulasSettingsSection(
                        state = state,
                        accentColor = accentColor,
                        onSetAutoCoverSearch = onSetAutoCoverSearch,
                        onSetUseEmbeddedCover = onSetUseEmbeddedCover,
                        onSetCoverQuality = onSetCoverQuality,
                        onDownloadMissingCovers = onDownloadMissingCovers
                    )
                }

                SettingsSection.APARIENCIA -> {
                    AparienciaSettingsSection(
                        state = state,
                        accentColor = accentColor,
                        onSetVisualEffect = onSetVisualEffect,
                        onSetFineEq = onSetFineEq,
                        onSetAccentColorIndex = onSetAccentColorIndex
                    )
                }

                SettingsSection.REPRODUCCION -> {
                    ReproduccionSettingsSection(
                        state = state,
                        accentColor = accentColor,
                        onSetAutoplay = onSetAutoplay,
                        onSetPlaybackMode = onSetPlaybackMode,
                        onSetRepeatOne = onSetRepeatOne
                    )
                }

                SettingsSection.WIFI -> {
                    WifiSettingsSection(
                        state = state,
                        accentColor = accentColor,
                        onSetWifiAuto = onSetWifiAuto,
                        onToggleWifiControl = onToggleWifiControl
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuContent(
    accentColor: Color,
    onOpenSection: (SettingsSection) -> Unit,
    onOpenGuide: () -> Unit,
    onResetFreshInstall: () -> Unit
) {
    // Prominent Radio Version Card in Configuración
    Surface(
        color = RadioCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag("radio_version_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Info, contentDescription = "Versión del radio", tint = accentColor)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Versión del radio",
                    color = RadioMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Radio JFV ${BuildConfig.VERSION_NAME}",
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = "Compilación ${BuildConfig.VERSION_CODE} · APK Android",
                    color = Color(0xFFB8B8C6),
                    fontSize = 12.sp
                )
            }
        }
    }

    SettingsMenuRow(
        icon = Icons.Default.MusicNote,
        title = "Música",
        subtitle = "USB, carpeta y orden",
        accentColor = accentColor,
        testTag = "menu_musica",
        onClick = { onOpenSection(SettingsSection.MUSICA) }
    )
    SettingsMenuRow(
        icon = Icons.Default.Album,
        title = "Carátulas",
        subtitle = "Buscar y descargar carátulas",
        accentColor = accentColor,
        testTag = "menu_caratulas",
        onClick = { onOpenSection(SettingsSection.CARATULAS) }
    )
    SettingsMenuRow(
        icon = Icons.Default.Palette,
        title = "Apariencia",
        subtitle = "Vista, ecualizador y colores",
        accentColor = accentColor,
        testTag = "menu_apariencia",
        onClick = { onOpenSection(SettingsSection.APARIENCIA) }
    )
    SettingsMenuRow(
        icon = Icons.Default.PlayArrow,
        title = "Reproducción",
        subtitle = "Auto-reproducir al encender",
        accentColor = accentColor,
        testTag = "menu_reproduccion",
        onClick = { onOpenSection(SettingsSection.REPRODUCCION) }
    )
    SettingsMenuRow(
        icon = Icons.Default.Wifi,
        title = "Control del celular",
        subtitle = "Controla el radio por WiFi",
        accentColor = accentColor,
        testTag = "menu_wifi",
        onClick = { onOpenSection(SettingsSection.WIFI) }
    )
    SettingsMenuRow(
        icon = Icons.AutoMirrored.Filled.HelpOutline,
        title = "Ver guía de inicio",
        subtitle = "Repasa todo lo que hace el radio",
        accentColor = accentColor,
        testTag = "menu_guia",
        onClick = onOpenGuide
    )
    SettingsMenuRow(
        icon = Icons.Default.RestartAlt,
        title = "Reiniciar como recién instalado",
        subtitle = "Restaura preferencias y muestra la guía",
        accentColor = accentColor,
        testTag = "menu_reset",
        onClick = onResetFreshInstall
    )

    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = "Radio JFV · Versión ${BuildConfig.VERSION_NAME} (Android APK)",
        color = RadioMuted,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("settings_version_footer")
    )
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(RadioCard)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accentColor)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = RadioTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, color = RadioMuted, fontSize = 12.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MusicaSettingsSection(
    state: RadioUiState,
    accentColor: Color,
    onDetectUsb: () -> Unit,
    onPickFolder: () -> Unit,
    onPickAudioFiles: () -> Unit,
    onSortSongs: (SortOrder) -> Unit
) {
    SectionHeader("MEMORIA USB", accentColor)
    Button(
        onClick = onDetectUsb,
        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF1A1A1A)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("detect_usb_button")
    ) {
        Text("Detectar música del USB", fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
    Text(
        text = state.usbStatusMessage.ifBlank { "${state.songs.size} canciones en el USB" },
        color = Color(0xFFB8B8C6),
        fontSize = 13.sp,
        modifier = Modifier.padding(vertical = 6.dp)
    )

    SectionHeader("VINCULAR CARPETA", accentColor)
    OutlinedButton(
        onClick = onPickFolder,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF1F1A0A)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("pick_folder_button")
    ) {
        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Elegir carpeta (tu música real)", color = accentColor, fontWeight = FontWeight.Bold)
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
        onClick = onPickAudioFiles,
        border = BorderStroke(1.dp, RadioBorder),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = RadioCard),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("pick_files_button")
    ) {
        Icon(Icons.Default.AudioFile, contentDescription = null, tint = RadioTextPrimary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Seleccionar archivos MP3 / audio", color = RadioTextPrimary, fontWeight = FontWeight.Bold)
    }
    Text(
        text = "Escoge una carpeta o archivos MP3/M4A/WAV/FLAC reales de tu dispositivo o USB.",
        color = Color(0xFFB8B8C6),
        fontSize = 13.sp,
        modifier = Modifier.padding(vertical = 8.dp)
    )

    SectionHeader("ORDENAR POR", accentColor)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SortOrder.entries.forEach { order ->
            OptionChip(
                label = order.label,
                selected = false,
                accentColor = accentColor,
                onClick = { onSortSongs(order) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaratulasSettingsSection(
    state: RadioUiState,
    accentColor: Color,
    onSetAutoCoverSearch: (Boolean) -> Unit,
    onSetUseEmbeddedCover: (Boolean) -> Unit,
    onSetCoverQuality: (CoverQuality) -> Unit,
    onDownloadMissingCovers: () -> Unit
) {
    SettingsSwitchRow(
        title = "Buscar carátulas solo (con internet)",
        checked = state.autoCoverSearch,
        accentColor = accentColor,
        onCheckedChange = onSetAutoCoverSearch
    )
    SettingsSwitchRow(
        title = "Usar carátula guardada en el archivo",
        checked = state.useEmbeddedCover,
        accentColor = accentColor,
        onCheckedChange = onSetUseEmbeddedCover
    )
    SectionHeader("CALIDAD", accentColor)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CoverQuality.entries.forEach { quality ->
            OptionChip(
                label = quality.label,
                selected = state.coverQuality == quality,
                accentColor = accentColor,
                onClick = { onSetCoverQuality(quality) }
            )
        }
    }
    Spacer(modifier = Modifier.height(14.dp))
    Button(
        onClick = onDownloadMissingCovers,
        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF1A1A1A)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text("Descargar carátulas que faltan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
    if (state.coverDownloadStatus.isNotBlank()) {
        Text(
            text = state.coverDownloadStatus,
            color = Color(0xFFB8B8C6),
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AparienciaSettingsSection(
    state: RadioUiState,
    accentColor: Color,
    onSetVisualEffect: (VisualEffect) -> Unit,
    onSetFineEq: (Boolean) -> Unit,
    onSetAccentColorIndex: (Int) -> Unit
) {
    SectionHeader("VISTA DE LA PANTALLA", accentColor)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        VisualEffect.entries.forEach { effect ->
            OptionChip(
                label = effect.settingsLabel,
                selected = state.visualEffect == effect,
                accentColor = accentColor,
                onClick = { onSetVisualEffect(effect) }
            )
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    SettingsSwitchRow(
        title = "Ecualizador fino (barras por instrumento)",
        checked = state.fineEq,
        accentColor = accentColor,
        onCheckedChange = onSetFineEq
    )
    SectionHeader("COLOR", accentColor)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AccentPalette.forEachIndexed { idx, color ->
            val selected = state.accentColorIndex == idx
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color)
                    .then(
                        if (selected) Modifier.border(3.dp, Color.White, RoundedCornerShape(12.dp))
                        else Modifier
                    )
                    .clickable { onSetAccentColorIndex(idx) }
                    .testTag("accent_color_$idx")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReproduccionSettingsSection(
    state: RadioUiState,
    accentColor: Color,
    onSetAutoplay: (Boolean) -> Unit,
    onSetPlaybackMode: (PlaybackMode) -> Unit,
    onSetRepeatOne: (Boolean) -> Unit
) {
    SettingsSwitchRow(
        title = "Auto-reproducir al encender el radio",
        checked = state.autoplay,
        accentColor = accentColor,
        onCheckedChange = onSetAutoplay
    )
    Text(
        text = "Al encender, sigue con la última canción donde se quedó.",
        color = Color(0xFFB8B8C6),
        fontSize = 13.sp,
        modifier = Modifier.padding(vertical = 4.dp)
    )
    SectionHeader("MODO", accentColor)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PlaybackMode.entries.forEach { mode ->
            OptionChip(
                label = mode.label,
                selected = state.playbackMode == mode,
                accentColor = accentColor,
                onClick = { onSetPlaybackMode(mode) }
            )
        }
    }
    SectionHeader("AL TERMINAR UNA CANCIÓN", accentColor)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OptionChip(
            label = "Sigue con la próxima",
            selected = !state.repeatOne,
            accentColor = accentColor,
            onClick = { onSetRepeatOne(false) }
        )
        OptionChip(
            label = "Repite la misma",
            selected = state.repeatOne,
            accentColor = accentColor,
            onClick = { onSetRepeatOne(true) }
        )
    }
}

@Composable
private fun WifiSettingsSection(
    state: RadioUiState,
    accentColor: Color,
    onSetWifiAuto: (Boolean) -> Unit,
    onToggleWifiControl: () -> Unit
) {
    SettingsSwitchRow(
        title = "Encender el control solo al prender",
        checked = state.wifiAuto,
        accentColor = accentColor,
        onCheckedChange = onSetWifiAuto
    )
    Spacer(modifier = Modifier.height(8.dp))
    Button(
        onClick = onToggleWifiControl,
        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF1A1A1A)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("toggle_wifi_control_button")
    ) {
        Text(
            text = if (state.wifiControlOn) "Apagar control del celular" else "Encender control del celular",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
    val url = "http://${state.localIpAddress}:8080"
    Text(
        text = if (state.wifiControlOn) {
            "Abre en el celular: $url  (o escanea el QR). No gasta datos."
        } else {
            "Prende el hotspot del celular, conecta el radio a esa red y enciende el control."
        },
        color = Color(0xFFB8B8C6),
        fontSize = 13.sp,
        modifier = Modifier.padding(vertical = 10.dp)
    )
    if (state.wifiControlOn) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            QrMatrixCanvas(seedText = url, modifier = Modifier.size(180.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String, accentColor: Color) {
    Text(
        text = title,
        color = accentColor,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(RadioCard)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = RadioTextPrimary,
            fontSize = 14.sp,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF1A1A1A),
                checkedTrackColor = accentColor,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = RadioCardElevated
            )
        )
    }
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accentColor else RadioCardElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF1A1A1A) else Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}
