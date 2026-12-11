package com.picstudio64.editor.ui.panels

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.NormalizedPoint
import com.picstudio64.editor.model.RetouchMode
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioPink
import com.picstudio64.editor.ui.theme.StudioTextMuted
import com.picstudio64.editor.ui.theme.StudioTextPrimary
import kotlin.math.roundToInt

@Composable
fun RetouchPanel(
    mode: RetouchMode,
    brushSize: Float,
    hasPendingMasks: Boolean,
    cloneSourcePoint: NormalizedPoint?,
    isSettingCloneSource: Boolean,
    onSelectMode: (RetouchMode) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onApplySmartErase: () -> Unit,
    onClearMasks: () -> Unit,
    onToggleSetCloneSource: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RetouchMode.entries.forEach { rm ->
                FilterChip(
                    selected = mode == rm,
                    onClick = { onSelectMode(rm) },
                    label = { Text(rm.label, fontSize = 11.sp) }
                )
            }
        }

        when (mode) {
            RetouchMode.SMART_ERASE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (hasPendingMasks) "Mask ready — tap Erase Object" else "Brush over unwanted object",
                        fontSize = 11.sp,
                        color = StudioTextMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (hasPendingMasks) {
                            TextButton(onClick = onClearMasks) {
                                Text("Clear", color = StudioPink, fontSize = 12.sp)
                            }
                        }
                        Button(
                            onClick = onApplySmartErase,
                            enabled = hasPendingMasks,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null)
                            Text(" Erase Object", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            RetouchMode.SPOT_HEAL -> {
                Text("Tap or brush over small blemishes & dust to heal automatically.", fontSize = 11.sp, color = StudioTextMuted)
            }
            RetouchMode.RED_EYE -> {
                Text("Brush directly over red pupils to restore natural dark eyes.", fontSize = 11.sp, color = StudioTextMuted)
            }
            RetouchMode.CLONE_STAMP -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (cloneSourcePoint == null) "Tap image to set clone source" else "Source ready — brush to clone",
                        fontSize = 11.sp,
                        color = StudioCyan
                    )
                    OutlinedButton(onClick = onToggleSetCloneSource) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = StudioCyan)
                        Text(
                            if (isSettingCloneSource) " Tap Image..." else " Set Source",
                            fontSize = 11.sp,
                            color = StudioTextPrimary
                        )
                    }
                }
            }
        }

        StudioSliderRow(
            label = "Brush Size",
            value = brushSize,
            valueRange = 0.015f..0.14f,
            displayValue = "${(brushSize * 1000).roundToInt()}",
            onValueChange = onBrushSizeChange
        )
    }
}
