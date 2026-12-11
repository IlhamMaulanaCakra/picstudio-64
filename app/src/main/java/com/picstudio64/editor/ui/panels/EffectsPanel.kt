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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.EffectCategory
import com.picstudio64.editor.model.EffectConfig
import com.picstudio64.editor.model.EffectType
import com.picstudio64.editor.ui.components.ColorSwatchRow
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioBorder
import com.picstudio64.editor.ui.theme.StudioCard
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioTextMuted
import kotlin.math.roundToInt

@Composable
fun EffectsPanel(
    effect: EffectConfig,
    isMaskingEffect: Boolean,
    onToggleMasking: () -> Unit,
    onToggleInvertMask: () -> Unit,
    onClearMask: () -> Unit,
    onSelectEffect: (EffectType) -> Unit,
    onUpdateConfig: (EffectConfig, Boolean) -> Unit
) {
    var category by remember { mutableStateOf(EffectCategory.PRESETS) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EffectCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.title, fontSize = 11.sp) }
                )
            }
        }

        val items = EffectType.entries.filter { it.category == category }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                val isSel = effect.type == item
                Text(
                    text = item.displayName,
                    fontSize = 12.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSel) Color.White else StudioTextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) StudioAccent else StudioCard)
                        .border(1.dp, if (isSel) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectEffect(item) }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }

        if (effect.type != EffectType.NONE) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = isMaskingEffect,
                    onClick = onToggleMasking,
                    label = { Text(if (isMaskingEffect) "Painting Mask" else "Brush Mask", fontSize = 11.sp) }
                )
                if (effect.maskStrokes.isNotEmpty()) {
                    FilterChip(
                        selected = effect.invertMask,
                        onClick = onToggleInvertMask,
                        label = { Text("Invert Mask", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = onClearMask,
                        label = { Text("Clear Mask", fontSize = 11.sp) }
                    )
                }
            }
            StudioSliderRow(
                label = "Intensity",
                value = effect.intensity,
                valueRange = 0f..1f,
                displayValue = "${(effect.intensity * 100).roundToInt()}%",
                onValueChange = { onUpdateConfig(effect.copy(intensity = it), false) },
                onValueChangeFinished = { onUpdateConfig(effect, true) }
            )
            if (effect.type.hasParam1) {
                StudioSliderRow(
                    label = effect.type.param1Label,
                    value = effect.param1,
                    valueRange = 0f..1f,
                    displayValue = "${(effect.param1 * 100).roundToInt()}%",
                    onValueChange = { onUpdateConfig(effect.copy(param1 = it), false) },
                    onValueChangeFinished = { onUpdateConfig(effect, true) }
                )
            }
            if (effect.type.hasColors) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        ColorSwatchRow("Shadow Color", effect.color1, {
                            onUpdateConfig(effect.copy(color1 = it), true)
                        })
                    }
                    Column(Modifier.weight(1f)) {
                        ColorSwatchRow("Highlight Color", effect.color2, {
                            onUpdateConfig(effect.copy(color2 = it), true)
                        })
                    }
                }
            }
        }
    }
}
