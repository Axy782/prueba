package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GuideState
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.RadioBg
import com.example.ui.theme.RadioBgDeep
import com.example.ui.theme.RadioBorder
import com.example.ui.theme.RadioCard
import com.example.ui.theme.RadioCardElevated
import com.example.ui.theme.RadioMuted
import com.example.ui.theme.RadioTextPrimary

private data class GuideStepContent(
    val label: String,
    val title: String,
    val subtitle: String,
    val bullets: List<String>,
    val note: String
)

private val GUIDE_STEPS = listOf(
    GuideStepContent(
        label = "BIENVENIDO",
        title = "Tu música,\ncomo debe sonar",
        subtitle = "En menos de dos minutos te enseñamos todo lo que hace tu radio.",
        bullets = emptyList(),
        note = ""
    ),
    GuideStepContent(
        label = "PASO 1 DE 7",
        title = "Conecta tu\nmemoria USB",
        subtitle = "El radio busca la música solo. Si no aparece:",
        bullets = listOf(
            "Ajustes > Música",
            "Toca *Detectar música del USB*",
            "O elige la carpeta exacta"
        ),
        note = ""
    ),
    GuideStepContent(
        label = "PASO 2 DE 7",
        title = "Escoge cómo\nsuena",
        subtitle = "",
        bullets = listOf(
            "*En orden*, *Aleat. carpeta* o *todo USB*",
            "*Sigue* con la próxima o *Repite 1*",
            "Abajo, a los lados del play"
        ),
        note = "Siempre arranca en orden, con la siguiente pista."
    ),
    GuideStepContent(
        label = "PASO 3 DE 7",
        title = "Encuentra\ncualquier canción",
        subtitle = "Toca Canciones, arriba a la derecha.",
        bullets = listOf(
            "*Carpetas*: tal como están en el USB",
            "*Listas*: las que tú armas",
            "*Buscar* escribiendo o *por voz*"
        ),
        note = "Desliza la carátula para cambiar de canción."
    ),
    GuideStepContent(
        label = "PASO 4 DE 7",
        title = "Guarda tus\nfavoritas",
        subtitle = "",
        bullets = listOf(
            "*★* marca la canción que suena",
            "*+ Lista* la agrega a una lista",
            "Mantén presionada para más opciones"
        ),
        note = "Las favoritas quedan guardadas en Listas."
    ),
    GuideStepContent(
        label = "PASO 5 DE 7",
        title = "Ponle\nefectos",
        subtitle = "",
        bullets = listOf(
            "*◉ Vista*: barras, disco o letras",
            "Las barras bailan con cada instrumento",
            "*EQ*: ajusta graves y agudos"
        ),
        note = ""
    ),
    GuideStepContent(
        label = "PASO 6 DE 7",
        title = "Carátulas\nautomáticas",
        subtitle = "Con internet, el radio busca las carátulas solo.",
        bullets = listOf(
            "Ajustes > *Carátulas*",
            "Toca *Descargar carátulas*",
            "Calidad *Normal*, *Alta* o *Máxima*"
        ),
        note = "También las buscas desde el celular."
    ),
    GuideStepContent(
        label = "PASO 7 DE 7",
        title = "Controla desde\nel celular",
        subtitle = "",
        bullets = listOf(
            "Prende el *hotspot* del celular",
            "Conecta el radio a esa red WiFi",
            "Escanea el *QR* con el celular"
        ),
        note = "No gasta datos. Cambias canciones, volumen y listas."
    ),
    GuideStepContent(
        label = "LISTO",
        title = "¡Todo listo!",
        subtitle = "Esta guía no vuelve a salir sola. Para verla de nuevo:",
        bullets = listOf("Ajustes > *Ver guía de inicio*"),
        note = ""
    )
)

@Composable
fun InteractiveGuideOverlay(
    guide: GuideState,
    accentColor: Color,
    onAction: (String) -> Unit,
    onFinish: () -> Unit,
    onTouchBackground: () -> Unit,
    modifier: Modifier = Modifier
) {
    val content = GUIDE_STEPS.getOrElse(guide.stepIndex) { GUIDE_STEPS.first() }
    val showFeedback = guide.feedbackText != null &&
        (System.currentTimeMillis() - guide.feedbackStartedAtMs) < 6000L

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.16f),
                        RadioBg,
                        RadioBgDeep
                    ),
                    radius = 950f
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onTouchBackground() }
            .padding(top = 62.dp, start = 20.dp, end = 20.dp, bottom = 12.dp)
    ) {
        val isWide = maxWidth >= 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GuideLeftColumn(
                        content = content,
                        isLast = guide.stepIndex == GUIDE_STEPS.lastIndex,
                        accentColor = accentColor,
                        modifier = Modifier.weight(1f)
                    )
                    GuideInteractiveVisualColumn(
                        guide = guide,
                        accentColor = accentColor,
                        showFeedback = showFeedback,
                        onAction = onAction,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    GuideLeftColumn(
                        content = content,
                        isLast = guide.stepIndex == GUIDE_STEPS.lastIndex,
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GuideInteractiveVisualColumn(
                        guide = guide,
                        accentColor = accentColor,
                        showFeedback = showFeedback,
                        onAction = onAction,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Footer of guide
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (guide.stepIndex == GUIDE_STEPS.lastIndex) {
                    Spacer(modifier = Modifier.width(1.dp))
                    Button(
                        onClick = onFinish,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color(0xFF1A1A1A)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("guide_start_listening_button")
                    ) {
                        Text(
                            text = "Empezar a escuchar",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null
                        )
                    }
                } else {
                    Text(
                        text = if (guide.paused) {
                            "En pausa · toca play abajo para seguir"
                        } else {
                            "Usa play, anterior y siguiente de abajo"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = RadioMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = onFinish,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("guide_finish_button")
                    ) {
                        Text("Terminar guía", color = Color(0xFFB8B8C6), fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Terminar guía",
                            tint = Color(0xFFB8B8C6),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideLeftColumn(
    content: GuideStepContent,
    isLast: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = content.label,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = content.title,
            style = MaterialTheme.typography.displaySmall,
            color = RadioTextPrimary
        )
        if (content.subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content.subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFB8B8C6)
            )
        }
        if (content.bullets.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            content.bullets.forEachIndexed { idx, bullet ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.16f))
                            .border(1.dp, accentColor.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isLast) "+" else "${idx + 1}",
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = buildMarkedString(bullet, accentColor),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
        if (content.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content.note,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB8B8C6)
            )
        }
    }
}

@Composable
private fun GuideInteractiveVisualColumn(
    guide: GuideState,
    accentColor: Color,
    showFeedback: Boolean,
    onAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (guide.stepIndex) {
            0 -> {
                // Vinyl disc
                val angle = (guide.stepElapsedMs / 1000f * 120f) % 360f
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(CircleShape)
                        .clickable { onAction("pausa") }
                        .testTag("guide_action_disc"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        drawCircle(color = Color(0xFF0A0A0C), radius = r)
                        var groove = r * 0.45f
                        while (groove < r - 8f) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.08f),
                                radius = groove,
                                style = Stroke(width = 1.5f)
                            )
                            groove += 7f
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .rotate(angle)
                            .clip(CircleShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("JFV", color = Color(0xFF1A1A1A), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(RadioBgDeep)
                    )
                }
            }

            1 -> {
                GuideCard {
                    Text("MÚSICA", style = MaterialTheme.typography.labelMedium, color = accentColor)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Vincular carpeta de música", style = MaterialTheme.typography.titleMedium, color = RadioTextPrimary)
                    Text("Solo mostrará esa carpeta", style = MaterialTheme.typography.bodyMedium, color = RadioMuted)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onAction("carpeta") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Elegir carpeta", color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onAction("usb") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color(0xFF1A1A1A)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Detectar música del USB", fontWeight = FontWeight.Bold)
                    }
                }
            }

            2 -> {
                GuideCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = accentColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAction("modo") }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = guide.interactiveModeLabel ?: "En orden",
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                                .clickable { onAction("pausa") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (guide.paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = "Pausa o play",
                                tint = Color(0xFF1A1A1A)
                            )
                        }
                        Surface(
                            color = RadioCardElevated,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAction("repetir") }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            val isRep = guide.interactiveRepeatLabel == "Repite 1"
                            Text(
                                text = guide.interactiveRepeatLabel ?: "Sigue",
                                color = if (isRep) accentColor else RadioTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            3 -> {
                GuideCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Carpetas", "Listas", "Videos").forEachIndexed { idx, label ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (idx == 0) RadioCardElevated else RadioCard)
                                    .clickable { onAction("canciones") }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (idx == 0) accentColor else RadioMuted,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RadioBg)
                                .clickable { onAction("canciones") }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text("bachata", color = RadioTextPrimary, fontSize = 14.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                                .clickable { onAction("voz") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Buscar por voz", tint = Color(0xFF1A1A1A))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    listOf("Bachatas" to "5 canciones", "Merengue clásico" to "5 canciones").forEach { (f, sub) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAction("canciones") }
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = accentColor)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(f, color = RadioTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(sub, color = RadioMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            4 -> {
                GuideCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFD0601A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = accentColor)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Canción que suena", color = RadioTextPrimary, fontWeight = FontWeight.Bold)
                            Text("Artista", color = RadioMuted, fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onAction("fav") },
                            colors = ButtonDefaults.buttonColors(containerColor = RadioCardElevated),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = "Favorita", tint = accentColor)
                        }
                        Button(
                            onClick = { onAction("lista") },
                            colors = ButtonDefaults.buttonColors(containerColor = RadioCardElevated),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("+ Lista", color = RadioTextPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            5 -> {
                GuideCard {
                    Text("◉ VISTA INTERACTIVA", style = MaterialTheme.typography.labelMedium, color = accentColor)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val heights = listOf(0.4f, 0.7f, 0.9f, 0.55f, 0.8f, 0.45f, 0.75f, 0.95f, 0.5f, 0.65f)
                        heights.forEachIndexed { idx, ratio ->
                            val pulse = ((guide.stepElapsedMs / 180L + idx) % 4) / 4f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((22 + 44 * ((ratio + pulse) % 1f)).dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (idx < 3) Color(0xFFD0601A) else accentColor)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onAction("vista") },
                            colors = ButtonDefaults.buttonColors(containerColor = RadioCardElevated),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("◉ Vista", color = RadioTextPrimary, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onAction("eq") },
                            colors = ButtonDefaults.buttonColors(containerColor = RadioCardElevated),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = accentColor)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("EQ", color = RadioTextPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            6 -> {
                GuideCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(Color(0xFFD0601A), Color(0xFF2E6FD0), Color(0xFF8A2ED0)).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c)
                                    .clickable { onAction("caratulas") },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.25f))
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Toca para abrir Carátulas",
                        color = AccentGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { onAction("caratulas") }
                    )
                }
            }

            7 -> {
                GuideCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAction("wifi") },
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QrMatrixCanvas(
                            seedText = "RadioJFV",
                            modifier = Modifier.size(84.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = "WiFi",
                            tint = accentColor,
                            modifier = Modifier.size(36.dp)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("CELULAR", color = RadioTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Toca para QR", color = accentColor, fontSize = 11.sp)
                        }
                    }
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(4.dp, accentColor, CircleShape)
                        .clickable { onAction("escuchar") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Listo",
                        tint = accentColor,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedVisibility(visible = showFeedback, enter = fadeIn(), exit = fadeOut()) {
            Surface(
                color = Color(0xEE163422),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.border(1.dp, AccentGreen, RoundedCornerShape(16.dp))
            ) {
                Text(
                    text = guide.feedbackText.orEmpty(),
                    color = Color(0xFFDCFFE6),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        if (!showFeedback && guide.stepIndex in 1..7) {
            Text(
                text = "TOCA PARA PROBARLO DE VERDAD",
                color = accentColor.copy(alpha = 0.85f),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GuideCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(RadioCard)
            .border(1.dp, RadioBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

private fun buildMarkedString(text: String, accentColor: Color) = buildAnnotatedString {
    val parts = text.split("*")
    parts.forEachIndexed { idx, part ->
        if (idx % 2 == 1) {
            withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) {
                append(part)
            }
        } else {
            withStyle(SpanStyle(color = Color(0xFFE4E4EC))) {
                append(part)
            }
        }
    }
}
