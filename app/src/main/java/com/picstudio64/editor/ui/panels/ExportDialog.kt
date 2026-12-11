package com.picstudio64.editor.ui.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.ExportFormat
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioPanel
import com.picstudio64.editor.ui.theme.StudioTextMuted
import com.picstudio64.editor.ui.theme.StudioTextPrimary

@Composable
fun ExportDialog(
    onDismiss: () -> Unit,
    onSaveToGallery: (ExportFormat, Int, Float) -> Unit,
    onShare: (ExportFormat, Int, Float) -> Unit
) {
    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var quality by remember { mutableIntStateOf(95) }
    var scale by remember { mutableFloatStateOf(1f) }

    val scales = listOf("100%" to 1f, "75%" to 0.75f, "50%" to 0.5f)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioPanel,
        title = {
            Text("Export & Share", color = StudioTextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Format", fontSize = 12.sp, color = StudioTextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            label = { Text(fmt.extension.uppercase(), fontSize = 11.sp) }
                        )
                    }
                }

                if (format != ExportFormat.PNG) {
                    StudioSliderRow(
                        label = "Quality",
                        value = quality.toFloat(),
                        valueRange = 50f..100f,
                        displayValue = "$quality%",
                        onValueChange = { quality = it.toInt() }
                    )
                }

                Text("Resolution Scale", fontSize = 12.sp, color = StudioTextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    scales.forEach { (label, s) ->
                        FilterChip(
                            selected = scale == s,
                            onClick = { scale = s },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onShare(format, quality, scale) }) {
                    Text("Share", color = StudioCyan)
                }
                Button(
                    onClick = { onSaveToGallery(format, quality, scale) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)
                ) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = StudioTextMuted)
            }
        }
    )
}
