package com.picstudio64.editor.ui.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.MosaicStyle
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioPink
import com.picstudio64.editor.ui.theme.StudioTextMuted
import kotlin.math.roundToInt

@Composable
fun MosaicPanel(
    style: MosaicStyle,
    brushSize: Float,
    blockSize: Float,
    onSelectStyle: (MosaicStyle) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onBlockSizeChange: (Float) -> Unit,
    onClearAll: () -> Unit
) {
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
            Text("Brush over faces, plates, or text to censor", fontSize = 11.sp, color = StudioTextMuted)
            TextButton(onClick = onClearAll) {
                Text("Clear", color = StudioPink, fontSize = 12.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MosaicStyle.entries.forEach { ms ->
                FilterChip(
                    selected = style == ms,
                    onClick = { onSelectStyle(ms) },
                    label = { Text(ms.label, fontSize = 11.sp) }
                )
            }
        }

        StudioSliderRow(
            label = "Brush Size",
            value = brushSize,
            valueRange = 0.015f..0.14f,
            displayValue = "${(brushSize * 1000).roundToInt()}",
            onValueChange = onBrushSizeChange
        )

        if (style != MosaicStyle.BLACK_BAR) {
            StudioSliderRow(
                label = if (style == MosaicStyle.PIXELATE) "Pixel Block Size" else "Blur Strength",
                value = blockSize,
                valueRange = 0.1f..1f,
                displayValue = "${(blockSize * 100).roundToInt()}%",
                onValueChange = onBlockSizeChange
            )
        }
    }
}
