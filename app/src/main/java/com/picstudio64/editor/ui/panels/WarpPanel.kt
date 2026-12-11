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
import com.picstudio64.editor.model.WarpMode
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioPink
import com.picstudio64.editor.ui.theme.StudioTextMuted
import kotlin.math.roundToInt

@Composable
fun WarpPanel(
    mode: WarpMode,
    radius: Float,
    strength: Float,
    onSelectMode: (WarpMode) -> Unit,
    onRadiusChange: (Float) -> Unit,
    onStrengthChange: (Float) -> Unit,
    onResetWarp: () -> Unit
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
            Text("Drag on photo to distort mesh", fontSize = 11.sp, color = StudioTextMuted)
            TextButton(onClick = onResetWarp) {
                Text("Reset Warp", color = StudioPink, fontSize = 12.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WarpMode.entries.forEach { m ->
                FilterChip(
                    selected = mode == m,
                    onClick = { onSelectMode(m) },
                    label = { Text(m.label, fontSize = 11.sp) }
                )
            }
        }

        StudioSliderRow(
            label = "Brush Radius",
            value = radius,
            valueRange = 0.06f..0.45f,
            displayValue = "${(radius * 100).roundToInt()}%",
            onValueChange = onRadiusChange
        )
        StudioSliderRow(
            label = "Strength",
            value = strength,
            valueRange = 0.1f..1f,
            displayValue = "${(strength * 100).roundToInt()}%",
            onValueChange = onStrengthChange
        )
    }
}
