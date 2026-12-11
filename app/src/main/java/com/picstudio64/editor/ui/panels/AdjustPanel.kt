package com.picstudio64.editor.ui.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.AdjustmentState
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioBorder
import com.picstudio64.editor.ui.theme.StudioCard
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioTextMuted
import com.picstudio64.editor.ui.theme.StudioTextPrimary
import kotlin.math.roundToInt

private enum class AdjustParam(val label: String, val isAdvanced: Boolean = false) {
    BRIGHTNESS("Brightness"),
    CONTRAST("Contrast"),
    SATURATION("Saturation"),
    WARMTH("Warmth"),
    HIGHLIGHTS("Highlights"),
    SHADOWS("Shadows"),
    SHARPEN("Sharpen"),
    VIGNETTE("Vignette"),
    TINT("Tint", isAdvanced = true),
    HUE("Hue", isAdvanced = true),
    RED("Red", isAdvanced = true),
    GREEN("Green", isAdvanced = true),
    BLUE("Blue", isAdvanced = true)
}

@Composable
fun AdjustPanel(
    adjustments: AdjustmentState,
    onLiveChange: (AdjustmentState) -> Unit,
    onCommit: (AdjustmentState, AdjustmentState) -> Unit,
    onAutoEnhance: () -> Unit,
    onReset: () -> Unit
) {
    var selected by remember { mutableStateOf(AdjustParam.BRIGHTNESS) }
    var beforeSlide by remember { mutableStateOf<AdjustmentState?>(null) }
    var showAdvanced by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = adjustments.grayscale,
                    onClick = { onCommit(adjustments, adjustments.copy(grayscale = !adjustments.grayscale)) },
                    label = { Text("B&W", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = adjustments.invert,
                    onClick = { onCommit(adjustments, adjustments.copy(invert = !adjustments.invert)) },
                    label = { Text("Invert", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = showAdvanced,
                    onClick = { showAdvanced = !showAdvanced },
                    label = { Text("Adv", fontSize = 11.sp) }
                )
            }
            Row {
                TextButton(onClick = onAutoEnhance) {
                    Text("Auto", color = StudioCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onReset) {
                    Text("Reset", color = StudioTextMuted, fontSize = 12.sp)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AdjustParam.entries.filter { showAdvanced || !it.isAdvanced }.forEach { param ->
                val isSel = param == selected
                Text(
                    text = param.label,
                    fontSize = 12.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSel) Color.White else StudioTextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) StudioAccent else StudioCard)
                        .border(1.dp, if (isSel) StudioAccent else StudioBorder, RoundedCornerShape(10.dp))
                        .clickable { selected = param }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        val (valNow, range, display) = when (selected) {
            AdjustParam.BRIGHTNESS -> Triple(adjustments.brightness, -1f..1f, "${(adjustments.brightness * 100).roundToInt()}")
            AdjustParam.CONTRAST -> Triple(adjustments.contrast, 0.2f..2f, "${(adjustments.contrast * 100).roundToInt()}%")
            AdjustParam.SATURATION -> Triple(adjustments.saturation, 0f..2f, "${(adjustments.saturation * 100).roundToInt()}%")
            AdjustParam.WARMTH -> Triple(adjustments.warmth, -1f..1f, "${(adjustments.warmth * 100).roundToInt()}")
            AdjustParam.TINT -> Triple(adjustments.tint, -1f..1f, "${(adjustments.tint * 100).roundToInt()}")
            AdjustParam.HUE -> Triple(adjustments.hue, -180f..180f, "${adjustments.hue.roundToInt()}°")
            AdjustParam.HIGHLIGHTS -> Triple(adjustments.highlights, -1f..1f, "${(adjustments.highlights * 100).roundToInt()}")
            AdjustParam.SHADOWS -> Triple(adjustments.shadows, -1f..1f, "${(adjustments.shadows * 100).roundToInt()}")
            AdjustParam.SHARPEN -> Triple(adjustments.sharpen, 0f..1f, "${(adjustments.sharpen * 100).roundToInt()}%")
            AdjustParam.VIGNETTE -> Triple(adjustments.vignette, 0f..1f, "${(adjustments.vignette * 100).roundToInt()}%")
            AdjustParam.RED -> Triple(adjustments.redGain, 0f..2f, "${(adjustments.redGain * 100).roundToInt()}%")
            AdjustParam.GREEN -> Triple(adjustments.greenGain, 0f..2f, "${(adjustments.greenGain * 100).roundToInt()}%")
            AdjustParam.BLUE -> Triple(adjustments.blueGain, 0f..2f, "${(adjustments.blueGain * 100).roundToInt()}%")
        }

        StudioSliderRow(
            label = selected.label,
            value = valNow,
            valueRange = range,
            displayValue = display,
            onValueChange = { v ->
                if (beforeSlide == null) beforeSlide = adjustments
                val updated = when (selected) {
                    AdjustParam.BRIGHTNESS -> adjustments.copy(brightness = v)
                    AdjustParam.CONTRAST -> adjustments.copy(contrast = v)
                    AdjustParam.SATURATION -> adjustments.copy(saturation = v)
                    AdjustParam.WARMTH -> adjustments.copy(warmth = v)
                    AdjustParam.TINT -> adjustments.copy(tint = v)
                    AdjustParam.HUE -> adjustments.copy(hue = v)
                    AdjustParam.HIGHLIGHTS -> adjustments.copy(highlights = v)
                    AdjustParam.SHADOWS -> adjustments.copy(shadows = v)
                    AdjustParam.SHARPEN -> adjustments.copy(sharpen = v)
                    AdjustParam.VIGNETTE -> adjustments.copy(vignette = v)
                    AdjustParam.RED -> adjustments.copy(redGain = v)
                    AdjustParam.GREEN -> adjustments.copy(greenGain = v)
                    AdjustParam.BLUE -> adjustments.copy(blueGain = v)
                }
                onLiveChange(updated)
            },
            onValueChangeFinished = {
                beforeSlide?.let { prev ->
                    onCommit(prev, adjustments)
                    beforeSlide = null
                }
            }
        )
    }
}
