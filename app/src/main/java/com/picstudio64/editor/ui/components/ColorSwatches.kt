package com.picstudio64.editor.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioBorder
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioTextMuted
import com.picstudio64.editor.ui.theme.StudioTextPrimary

val StudioPalette: List<Int> = listOf(
    AndroidColor.WHITE,
    AndroidColor.BLACK,
    AndroidColor.parseColor("#00D4FF"),
    AndroidColor.parseColor("#7C6CFF"),
    AndroidColor.parseColor("#FF3D6E"),
    AndroidColor.parseColor("#FFD600"),
    AndroidColor.parseColor("#00E676"),
    AndroidColor.parseColor("#FF6D00"),
    AndroidColor.parseColor("#FF4081"),
    AndroidColor.parseColor("#2979FF"),
    AndroidColor.parseColor("#9C27B0"),
    AndroidColor.parseColor("#8D6E63")
)

@Composable
fun ColorSwatchRow(
    label: String,
    selectedColor: Int,
    onSelect: (Int) -> Unit,
    allowNone: Boolean = false,
    onSelectNone: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 11.sp, color = StudioTextMuted, modifier = Modifier.padding(bottom = 4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (allowNone && onSelectNone != null) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF252B38))
                        .border(1.5.dp, StudioBorder, CircleShape)
                        .clickable { onSelectNone() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("×", color = StudioTextMuted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            for (c in StudioPalette) {
                val isSelected = c == selectedColor
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) StudioCyan else StudioBorder,
                            shape = CircleShape
                        )
                        .clickable { onSelect(c) }
                )
            }
        }
    }
}

@Composable
fun StudioSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    displayValue: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 12.sp, color = StudioTextPrimary, fontWeight = FontWeight.Medium)
            Text(displayValue, fontSize = 12.sp, color = StudioCyan, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            modifier = Modifier.height(32.dp),
            colors = SliderDefaults.colors(
                thumbColor = StudioCyan,
                activeTrackColor = StudioAccent,
                inactiveTrackColor = StudioBorder
            )
        )
    }
}
