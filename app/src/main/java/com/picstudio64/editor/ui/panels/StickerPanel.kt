package com.picstudio64.editor.ui.panels

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.engine.StickerCatalog
import com.picstudio64.editor.model.ImageOverlayLayer
import com.picstudio64.editor.model.LayerBlendMode
import com.picstudio64.editor.model.OverlayLayer
import com.picstudio64.editor.model.StickerCategory
import com.picstudio64.editor.model.StickerLayer
import com.picstudio64.editor.model.StickerSpec
import com.picstudio64.editor.ui.components.ColorSwatchRow
import com.picstudio64.editor.ui.components.StudioSliderRow
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioBorder
import com.picstudio64.editor.ui.theme.StudioCard
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioPink
import com.picstudio64.editor.ui.theme.StudioTextPrimary
import kotlin.math.roundToInt

@Composable
fun StickerPanel(
    selectedLayer: OverlayLayer?,
    isErasingImage: Boolean,
    onToggleEraseImage: () -> Unit,
    onAddSticker: (StickerSpec) -> Unit,
    onInsertPhoto: () -> Unit,
    onUpdateLayer: (OverlayLayer, Boolean) -> Unit,
    onDeleteLayer: (String) -> Unit
) {
    var category by remember { mutableStateOf(StickerCategory.COMIC) }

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
                onClick = onInsertPhoto,
                colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Text("  Insert Picture", fontSize = 12.sp)
            }
            if (selectedLayer is ImageOverlayLayer) {
                OutlinedButton(onClick = onToggleEraseImage) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = StudioCyan)
                    Text(
                        if (isErasingImage) " Done Erasing" else " Mask Eraser",
                        fontSize = 11.sp,
                        color = if (isErasingImage) StudioCyan else StudioTextPrimary
                    )
                }
            }
            if (selectedLayer is StickerLayer || selectedLayer is ImageOverlayLayer) {
                IconButton(onClick = { onDeleteLayer(selectedLayer.id) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StudioPink)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StickerCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.label, fontSize = 11.sp) }
                )
            }
        }

        val items = StickerCatalog.allStickers.filter { it.category == category }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { spec ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioCard)
                        .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                        .clickable { onAddSticker(spec) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Canvas(modifier = Modifier.size(44.dp)) {
                        drawIntoCanvas { c ->
                            val nc = c.nativeCanvas
                            nc.save()
                            nc.translate(size.width / 2f, size.height / 2f)
                            StickerCatalog.drawSticker(
                                canvas = nc,
                                stickerId = spec.id,
                                size = size.minDimension * 0.88f,
                                primaryColor = spec.defaultPrimary,
                                secondaryColor = spec.defaultSecondary
                            )
                            nc.restore()
                        }
                    }
                    if (!spec.id.startsWith("emoji:")) {
                        Text(
                            text = spec.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = StudioTextPrimary
                        )
                    }
                }
            }
        }

        if (selectedLayer is StickerLayer) {
            ColorSwatchRow("Primary Color", selectedLayer.tintColor, {
                onUpdateLayer(selectedLayer.copy(tintColor = it), true)
            })
        } else if (selectedLayer is ImageOverlayLayer) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LayerBlendMode.entries.forEach { bm ->
                    FilterChip(
                        selected = selectedLayer.blendMode == bm,
                        onClick = { onUpdateLayer(selectedLayer.copy(blendMode = bm), true) },
                        label = { Text(bm.label, fontSize = 11.sp) }
                    )
                }
            }
            StudioSliderRow(
                label = "Opacity",
                value = selectedLayer.opacity,
                valueRange = 0.05f..1f,
                displayValue = "${(selectedLayer.opacity * 100).roundToInt()}%",
                onValueChange = { onUpdateLayer(selectedLayer.copy(opacity = it), false) },
                onValueChangeFinished = { onUpdateLayer(selectedLayer, true) }
            )
        }
        Spacer(Modifier.height(2.dp))
    }
}
