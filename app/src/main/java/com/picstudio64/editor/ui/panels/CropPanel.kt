package com.picstudio64.editor.ui.panels

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.TransformState
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioPanel
import com.picstudio64.editor.ui.theme.StudioTextMuted
import com.picstudio64.editor.ui.theme.StudioTextPrimary
import kotlin.math.roundToInt

@Composable
fun CropPanel(
    transform: TransformState,
    currentWidth: Int,
    currentHeight: Int,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onUpdateTransform: (TransformState, Boolean) -> Unit,
    onReset: () -> Unit,
    onResize: (Int, Int) -> Unit
) {
    var showResizeDialog by remember { mutableStateOf(false) }

    val ratios = listOf(
        "Full" to null,
        "1:1" to 1f,
        "4:3" to 4f / 3f,
        "3:2" to 3f / 2f,
        "16:9" to 16f / 9f,
        "4:5" to 4f / 5f,
        "9:16" to 9f / 16f
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                IconButton(onClick = onRotateLeft) {
                    Icon(Icons.Rounded.RotateLeft, contentDescription = "Rotate Left", tint = StudioTextPrimary)
                }
                IconButton(onClick = onRotateRight) {
                    Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate Right", tint = StudioTextPrimary)
                }
                IconButton(onClick = onFlipH) {
                    Icon(Icons.Rounded.Flip, contentDescription = "Flip Horizontal", tint = StudioTextPrimary)
                }
                IconButton(onClick = { showResizeDialog = true }) {
                    Icon(Icons.Rounded.PhotoSizeSelectLarge, contentDescription = "Resize", tint = StudioCyan)
                }
            }
            TextButton(onClick = onReset) {
                Text("Reset", color = StudioTextMuted, fontSize = 12.sp)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ratios.forEach { (label, ratio) ->
                FilterChip(
                    selected = false,
                    onClick = {
                        if (ratio == null) {
                            onUpdateTransform(
                                transform.copy(cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f),
                                true
                            )
                        } else {
                            val imgAspect = currentWidth.toFloat() / currentHeight.coerceAtLeast(1)
                            val rel = ratio / imgAspect
                            val (w, h) = if (rel > 1f) 1f to (1f / rel) else rel to 1f
                            val dx = (1f - w) / 2f
                            val dy = (1f - h) / 2f
                            onUpdateTransform(
                                transform.copy(cropLeft = dx, cropTop = dy, cropRight = 1f - dx, cropBottom = 1f - dy),
                                true
                            )
                        }
                    },
                    label = { Text(label, fontSize = 11.sp) }
                )
            }
        }

        StudioSliderRow(
            label = "Straighten",
            value = transform.straightenDeg,
            valueRange = -45f..45f,
            displayValue = "${transform.straightenDeg.roundToInt()}°",
            onValueChange = { onUpdateTransform(transform.copy(straightenDeg = it), false) },
            onValueChangeFinished = { onUpdateTransform(transform, true) }
        )
    }

    if (showResizeDialog) {
        var wText by remember { mutableStateOf(currentWidth.toString()) }
        var hText by remember { mutableStateOf(currentHeight.toString()) }
        AlertDialog(
            onDismissRequest = { showResizeDialog = false },
            containerColor = StudioPanel,
            title = { Text("Resize Image", color = StudioTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wText,
                        onValueChange = { wText = it.filter(Char::isDigit) },
                        label = { Text("Width (px)") }
                    )
                    OutlinedTextField(
                        value = hText,
                        onValueChange = { hText = it.filter(Char::isDigit) },
                        label = { Text("Height (px)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nw = wText.toIntOrNull() ?: currentWidth
                        val nh = hText.toIntOrNull() ?: currentHeight
                        showResizeDialog = false
                        onResize(nw, nh)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showResizeDialog = false }) { Text("Cancel") }
            }
        )
    }
}
