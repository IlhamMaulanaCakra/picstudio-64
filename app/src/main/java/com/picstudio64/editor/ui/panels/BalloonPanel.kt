package com.picstudio64.editor.ui.panels

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Delete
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
import com.picstudio64.editor.model.BalloonStyle
import com.picstudio64.editor.model.EditorFontStyle
import com.picstudio64.editor.model.WordBalloonLayer
import com.picstudio64.editor.ui.components.ColorSwatchRow
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioPink
import com.picstudio64.editor.ui.theme.StudioTextMuted
import kotlin.math.roundToInt

@Composable
fun BalloonPanel(
    selectedBalloon: WordBalloonLayer?,
    onAddBalloon: () -> Unit,
    onUpdateBalloon: (WordBalloonLayer, Boolean) -> Unit,
    onDeleteBalloon: (String) -> Unit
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
                onClick = onAddBalloon,
                colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)
            ) {
                Icon(Icons.Rounded.AddComment, contentDescription = null)
                Text("  Add Word Balloon", fontSize = 12.sp)
            }
            if (selectedBalloon != null) {
                Text("Drag cyan dot for tail", fontSize = 11.sp, color = StudioCyan)
                IconButton(onClick = { onDeleteBalloon(selectedBalloon.id) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StudioPink)
                }
            }
        }

        if (selectedBalloon == null) {
            Text(
                "Tap a balloon on the canvas to edit it, or tap Add Word Balloon.",
                fontSize = 12.sp,
                color = StudioTextMuted
            )
            return
        }

        OutlinedTextField(
            value = selectedBalloon.text,
            onValueChange = { onUpdateBalloon(selectedBalloon.copy(text = it), false) },
            label = { Text("Balloon Text", fontSize = 11.sp) },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BalloonStyle.entries.forEach { st ->
                FilterChip(
                    selected = selectedBalloon.style == st,
                    onClick = { onUpdateBalloon(selectedBalloon.copy(style = st), true) },
                    label = { Text(st.label, fontSize = 11.sp) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditorFontStyle.entries.forEach { fs ->
                FilterChip(
                    selected = selectedBalloon.fontStyle == fs,
                    onClick = { onUpdateBalloon(selectedBalloon.copy(fontStyle = fs), true) },
                    label = { Text(fs.label, fontSize = 11.sp) }
                )
            }
        }

        ColorSwatchRow("Fill Color", selectedBalloon.fillColor, {
            onUpdateBalloon(selectedBalloon.copy(fillColor = it), true)
        })
        ColorSwatchRow("Text Color", selectedBalloon.textColor, {
            onUpdateBalloon(selectedBalloon.copy(textColor = it), true)
        })

        StudioSliderRow(
            label = "Text Size",
            value = selectedBalloon.textSize,
            valueRange = 14f..52f,
            displayValue = "${selectedBalloon.textSize.roundToInt()}",
            onValueChange = { onUpdateBalloon(selectedBalloon.copy(textSize = it), false) },
            onValueChangeFinished = { onUpdateBalloon(selectedBalloon, true) }
        )
        Spacer(Modifier.height(2.dp))
    }
}
