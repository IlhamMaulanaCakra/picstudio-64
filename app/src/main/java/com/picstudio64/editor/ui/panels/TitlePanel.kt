package com.picstudio64.editor.ui.panels

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.EditorFontStyle
import com.picstudio64.editor.model.TitleLayer
import com.picstudio64.editor.ui.components.ColorSwatchRow
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioPink
import com.picstudio64.editor.ui.theme.StudioTextMuted
import kotlin.math.roundToInt

@Composable
fun TitlePanel(
    selectedTitle: TitleLayer?,
    onAddTitle: () -> Unit,
    onUpdateTitle: (TitleLayer, Boolean) -> Unit,
    onDeleteTitle: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onAddTitle,
                colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)
            ) {
                Icon(Icons.Rounded.Title, contentDescription = null)
                Text("  Add Stylized Title", fontSize = 12.sp)
            }
            if (selectedTitle != null) {
                IconButton(onClick = { onDeleteTitle(selectedTitle.id) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StudioPink)
                }
            }
        }

        if (selectedTitle == null) {
            Text(
                "Tap a title on the canvas to customize gradients, outline, or arc curve.",
                fontSize = 12.sp,
                color = StudioTextMuted
            )
            return
        }

        OutlinedTextField(
            value = selectedTitle.text,
            onValueChange = { onUpdateTitle(selectedTitle.copy(text = it), false) },
            label = { Text("Title Text", fontSize = 11.sp) },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditorFontStyle.entries.forEach { fs ->
                FilterChip(
                    selected = selectedTitle.fontStyle == fs,
                    onClick = { onUpdateTitle(selectedTitle.copy(fontStyle = fs), true) },
                    label = { Text(fs.label, fontSize = 11.sp) }
                )
            }
        }

        ColorSwatchRow("Top Color", selectedTitle.fillColor, {
            onUpdateTitle(selectedTitle.copy(fillColor = it), true)
        })
        ColorSwatchRow(
            label = "Gradient End (or × for Solid)",
            selectedColor = selectedTitle.gradientEndColor ?: 0,
            onSelect = { onUpdateTitle(selectedTitle.copy(gradientEndColor = it), true) },
            allowNone = true,
            onSelectNone = { onUpdateTitle(selectedTitle.copy(gradientEndColor = null), true) }
        )
        ColorSwatchRow("Outline Color", selectedTitle.strokeColor, {
            onUpdateTitle(selectedTitle.copy(strokeColor = it), true)
        })

        StudioSliderRow(
            label = "Arc Curve",
            value = selectedTitle.curveAmount,
            valueRange = -1f..1f,
            displayValue = "${(selectedTitle.curveAmount * 100).roundToInt()}%",
            onValueChange = { onUpdateTitle(selectedTitle.copy(curveAmount = it), false) },
            onValueChangeFinished = { onUpdateTitle(selectedTitle, true) }
        )
        StudioSliderRow(
            label = "Outline Width",
            value = selectedTitle.strokeWidth,
            valueRange = 0f..16f,
            displayValue = "${selectedTitle.strokeWidth.roundToInt()}",
            onValueChange = { onUpdateTitle(selectedTitle.copy(strokeWidth = it), false) },
            onValueChangeFinished = { onUpdateTitle(selectedTitle, true) }
        )
    }
}
