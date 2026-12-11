package com.picstudio64.editor.ui.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.OverlayLayer
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioBorder
import com.picstudio64.editor.ui.theme.StudioCard
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioPanel
import com.picstudio64.editor.ui.theme.StudioPink
import com.picstudio64.editor.ui.theme.StudioTextMuted
import com.picstudio64.editor.ui.theme.StudioTextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayersSheet(
    layers: List<OverlayLayer>,
    selectedLayerId: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onToggleVisible: (OverlayLayer) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = StudioPanel
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                "Layers (${layers.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = StudioTextPrimary
            )
            Spacer(Modifier.height(10.dp))

            if (layers.isEmpty()) {
                Text(
                    "No overlay layers yet. Add a Word Balloon, Title, Sticker, or Insert Photo.",
                    fontSize = 13.sp,
                    color = StudioTextMuted,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    items(layers.reversed(), key = { it.id }) { layer ->
                        val isSel = layer.id == selectedLayerId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSel) StudioAccent.copy(alpha = 0.22f) else StudioCard)
                                .border(
                                    1.dp,
                                    if (isSel) StudioCyan else StudioBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onSelect(layer.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleVisible(layer) }) {
                                Icon(
                                    if (layer.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = "Toggle Visibility",
                                    tint = if (layer.visible) StudioCyan else StudioTextMuted
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    layer.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StudioTextPrimary
                                )
                                Text(
                                    "${layer.blendMode.label} • ${(layer.opacity * 100).toInt()}%",
                                    fontSize = 11.sp,
                                    color = StudioTextMuted
                                )
                            }
                            IconButton(onClick = { onMoveUp(layer.id) }) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = StudioTextMuted)
                            }
                            IconButton(onClick = { onMoveDown(layer.id) }) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = StudioTextMuted)
                            }
                            IconButton(onClick = { onDuplicate(layer.id) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = StudioTextMuted)
                            }
                            IconButton(onClick = { onDelete(layer.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StudioPink)
                            }
                        }
                    }
                }
            }
        }
    }
}
