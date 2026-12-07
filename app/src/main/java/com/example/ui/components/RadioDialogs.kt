package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Song
import com.example.ui.theme.RadioCard
import com.example.ui.theme.RadioCardElevated
import com.example.ui.theme.RadioMuted
import com.example.ui.theme.RadioTextPrimary

@Composable
fun EqualizerDialog(
    gainsDb: List<Int>,
    accentColor: Color,
    onBandChange: (Int, Int) -> Unit,
    onResetFlat: () -> Unit,
    onDismiss: () -> Unit
) {
    val labels = listOf("60", "230", "910", "3.6k", "14k")
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RadioCard,
        title = {
            Text("Ecualizador", color = RadioTextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                labels.forEachIndexed { idx, freq ->
                    val db = gainsDb.getOrElse(idx) { 0 }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Text(
                            text = "${if (db > 0) "+" else ""}$db",
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .width(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Slider(
                                value = db.toFloat(),
                                onValueChange = { onBandChange(idx, it.toInt()) },
                                valueRange = -12f..12f,
                                steps = 23,
                                colors = SliderDefaults.colors(
                                    thumbColor = accentColor,
                                    activeTrackColor = accentColor,
                                    inactiveTrackColor = RadioCardElevated
                                ),
                                modifier = Modifier
                                    .graphicsLayer {
                                        rotationZ = 270f
                                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                                    }
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(
                                            Constraints(
                                                minWidth = constraints.minHeight,
                                                maxWidth = constraints.maxHeight,
                                                minHeight = constraints.minWidth,
                                                maxHeight = constraints.maxHeight
                                            )
                                        )
                                        layout(placeable.height, placeable.width) {
                                            placeable.place(
                                                x = -(placeable.width - placeable.height) / 2,
                                                y = -(placeable.height - placeable.width) / 2
                                            )
                                        }
                                    }
                            )
                        }
                        Text(freq, color = RadioMuted, fontSize = 11.sp)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onResetFlat,
                modifier = Modifier.testTag("eq_flat_button")
            ) {
                Text("Plano", color = RadioTextPrimary)
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF1A1A1A)
                ),
                modifier = Modifier.testTag("eq_done_button")
            ) {
                Text("Listo", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddToPlaylistDialog(
    song: Song,
    playlists: Map<String, List<String>>,
    accentColor: Color,
    onSelectPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RadioCard,
        title = {
            Text("Agregar a una lista", color = RadioTextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    playlists.keys.forEach { name ->
                        val alreadyIn = playlists[name]?.contains(song.key) == true
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (alreadyIn) accentColor.copy(alpha = 0.25f) else RadioCardElevated)
                                .clickable {
                                    onSelectPlaylist(name)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = (if (alreadyIn) "✓ " else "") + name,
                                color = if (alreadyIn) accentColor else RadioTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("O escribe una lista nueva") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = RadioTextPrimary)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onCreateAndAdd(newName.trim())
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF1A1A1A)
                )
            ) {
                Text("Agregar", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun SongOptionsDialog(
    song: Song,
    onAddToPlaylist: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RadioCard,
        title = {
            Text(song.title, color = RadioTextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onAddToPlaylist()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("+ Agregar a lista", color = RadioTextPrimary, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onRename()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Editar nombre", color = RadioTextPrimary, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onDelete()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Borrar del USB", color = Color(0xFFFF5A6E), fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = RadioTextPrimary)
            }
        }
    )
}

@Composable
fun TextPromptDialog(
    title: String,
    initialValue: String,
    placeholder: String = "",
    accentColor: Color,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RadioCard,
        title = {
            Text(title, color = RadioTextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = { if (placeholder.isNotEmpty()) Text(placeholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = RadioTextPrimary)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = value.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(trimmed)
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF1A1A1A)
                )
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun ConfirmDialog(
    message: String,
    accentColor: Color,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RadioCard,
        title = {
            Text(message, color = RadioTextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("No", color = RadioTextPrimary)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF1A1A1A)
                )
            ) {
                Text("Sí", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun WifiRemoteDialog(
    ipAddress: String,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val url = "http://$ipAddress:8080"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RadioCard,
        title = {
            Text("Control del celular encendido", color = RadioTextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Abre en el celular $url o escanea el QR.",
                    color = Color(0xFFB8B8C6),
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                QrMatrixCanvas(
                    seedText = url,
                    modifier = Modifier.size(180.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF1A1A1A)
                )
            ) {
                Text("OK", fontWeight = FontWeight.Bold)
            }
        }
    )
}
