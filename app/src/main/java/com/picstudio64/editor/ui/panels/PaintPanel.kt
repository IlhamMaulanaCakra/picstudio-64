package com.picstudio64.editor.ui.panels

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.BrushType
import com.picstudio64.editor.ui.components.ColorSwatchRow
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioPink
import com.picstudio64.editor.ui.theme.StudioTextMuted
import kotlin.math.roundToInt

@Composable
fun PaintPanel(
    brushType: BrushType,
    color: Int,
    size: Float,
    opacity: Float,
    onSelectBrush: (BrushType) -> Unit,
    onSelectColor: (Int) -> Unit,
    onSizeChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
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
            Text("Draw directly on the canvas", fontSize = 11.sp, color = StudioTextMuted)
            TextButton(onClick = onClearAll) {
                Text("Clear Strokes", color = StudioPink, fontSize = 12.sp)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BrushType.entries.forEach { bt ->
                FilterChip(
                    selected = brushType == bt,
                    onClick = { onSelectBrush(bt) },
                    label = { Text(bt.label, fontSize = 11.sp) }
                )
            }
        }

        if (brushType != BrushType.ERASER && brushType != BrushType.MOSAIC_CENSOR) {
            ColorSwatchRow("Brush Color", color, onSelectColor)
        }

        StudioSliderRow(
            label = "Brush Size",
            value = size,
            valueRange = 0.005f..0.09f,
            displayValue = "${(size * 1000).roundToInt()}",
            onValueChange = onSizeChange
        )
        StudioSliderRow(
            label = "Opacity",
            value = opacity,
            valueRange = 0.1f..1f,
            displayValue = "${(opacity * 100).roundToInt()}%",
            onValueChange = onOpacityChange
        )
    }
}
