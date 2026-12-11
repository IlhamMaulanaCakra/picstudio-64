package com.picstudio64.editor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.EditorTool
import com.picstudio64.editor.model.ExportFormat
import com.picstudio64.editor.model.TitleLayer
import com.picstudio64.editor.model.WordBalloonLayer
import com.picstudio64.editor.ui.panels.AdjustPanel
import com.picstudio64.editor.ui.panels.BalloonPanel
import com.picstudio64.editor.ui.panels.CropPanel
import com.picstudio64.editor.ui.panels.EffectsPanel
import com.picstudio64.editor.ui.panels.ExportDialog
import com.picstudio64.editor.ui.panels.LayersSheet
import com.picstudio64.editor.ui.panels.MosaicPanel
import com.picstudio64.editor.ui.panels.PaintPanel
import com.picstudio64.editor.ui.panels.RetouchPanel
import com.picstudio64.editor.ui.panels.StickerPanel
import com.picstudio64.editor.ui.panels.TitlePanel
import com.picstudio64.editor.ui.panels.WarpPanel
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioBg
import com.picstudio64.editor.ui.theme.StudioBorder
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioPanel
import com.picstudio64.editor.ui.theme.StudioSurface
import com.picstudio64.editor.ui.theme.StudioTextMuted
import com.picstudio64.editor.ui.theme.StudioTextPrimary
import com.picstudio64.editor.viewmodel.EditorViewModel

@Composable
fun EditorScreen(
    vm: EditorViewModel,
    onInsertPhoto: () -> Unit,
    onSaveToGallery: (ExportFormat, Int, Float) -> Unit,
    onShare: (ExportFormat, Int, Float) -> Unit
) {
    var showLayersSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Studio Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioSurface)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.closeToHome() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = StudioTextPrimary)
                }
                IconButton(onClick = { vm.undo() }, enabled = vm.canUndo) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (vm.canUndo) StudioTextPrimary else StudioTextMuted.copy(alpha = 0.35f)
                    )
                }
                IconButton(onClick = { vm.redo() }, enabled = vm.canRedo) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (vm.canRedo) StudioTextPrimary else StudioTextMuted.copy(alpha = 0.35f)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Hold to compare original
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    vm.isComparingOriginal = true
                                    tryAwaitRelease()
                                    vm.isComparingOriginal = false
                                }
                            )
                        }
                        .padding(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Compare,
                        contentDescription = "Compare Original",
                        tint = if (vm.isComparingOriginal) StudioCyan else StudioTextPrimary
                    )
                }

                IconButton(onClick = { showLayersSheet = true }) {
                    BadgedBox(
                        badge = {
                            if (vm.currentState.layers.isNotEmpty()) {
                                Badge(containerColor = StudioAccent) {
                                    Text("${vm.currentState.layers.size}", fontSize = 10.sp)
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = "Layers", tint = StudioTextPrimary)
                    }
                }

                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = { showExportDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Export", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Canvas area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            EditorCanvas(
                baseBitmap = vm.renderedBaseBitmap,
                originalBitmap = vm.previewSourceBitmap,
                snapshot = vm.currentState,
                activeTool = vm.activeTool,
                selectedLayerId = vm.selectedLayerId,
                isComparingOriginal = vm.isComparingOriginal,
                activePaintStroke = vm.activePaintStroke,
                isErasingImageLayer = vm.isErasingImageLayer,
                pendingEraseMasks = vm.pendingEraseMasks,
                activeRetouchStroke = vm.activeRetouchStroke,
                cloneSourcePoint = vm.cloneSourcePoint,
                activeMosaicStroke = vm.activeMosaicStroke,
                isMaskingEffect = vm.isMaskingEffect,
                activeEffectMaskStroke = vm.activeEffectMaskStroke,
                onSelectLayer = { id ->
                    vm.selectedLayerId = id
                    if (vm.activeTool == null) {
                        val layer = vm.currentState.layers.firstOrNull { it.id == id }
                        when (layer) {
                            is WordBalloonLayer -> vm.enterTool(EditorTool.BALLOON)
                            is TitleLayer -> vm.enterTool(EditorTool.TITLE)
                            else -> Unit
                        }
                    }
                },
                onUpdateLayer = { layer, record -> vm.updateLayer(layer, record) },
                onStartPaint = { pt -> vm.startPaintStroke(pt) },
                onAppendPaint = { pt -> vm.appendPaintPoint(pt) },
                onCommitPaint = { vm.commitPaintStroke() },
                onStepWarp = { cx, cy, px, py -> vm.stepWarp(cx, cy, px, py) },
                onCommitWarp = { vm.commitWarp() },
                onStartRetouch = { pt -> vm.startRetouchStroke(pt) },
                onAppendRetouch = { pt -> vm.appendRetouchPoint(pt) },
                onCommitRetouch = { vm.commitRetouchStroke() },
                onStartMosaic = { pt -> vm.startMosaicStroke(pt) },
                onAppendMosaic = { pt -> vm.appendMosaicPoint(pt) },
                onCommitMosaic = { vm.commitMosaicStroke() },
                onStartEffectMask = { pt -> vm.startEffectMaskStroke(pt) },
                onAppendEffectMask = { pt -> vm.appendEffectMaskPoint(pt) },
                onCommitEffectMask = { vm.commitEffectMaskStroke() },
                onUpdateCrop = { l, t, r, b, record ->
                    vm.updateTransform(
                        vm.currentState.transform.copy(
                            cropLeft = l, cropTop = t, cropRight = r, cropBottom = b
                        ),
                        recordUndo = record
                    )
                }
            )

            if (vm.isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = StudioCyan)
                }
            }
        }

        HorizontalDivider(color = StudioBorder)

        val currentTool = vm.activeTool
        if (currentTool != null) {
            // Feature Action Bar (Cancel / Tool Name / Done)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { vm.cancelToolSession() }) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = StudioTextMuted, modifier = Modifier.size(18.dp))
                    Text(" Cancel", color = StudioTextMuted, fontSize = 13.sp)
                }
                Text(
                    currentTool.label.uppercase(),
                    color = StudioCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Button(
                    onClick = { vm.commitToolSession() },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Done", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = StudioBorder)

            // Active Context Tool Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioPanel)
            ) {
                when (currentTool) {
                    EditorTool.ADJUST -> AdjustPanel(
                        adjustments = vm.currentState.adjustments,
                        onLiveChange = { vm.updateAdjustments(it, recordUndo = false) },
                        onCommit = { prev, next -> vm.commitAdjustments(prev, next) },
                        onAutoEnhance = { vm.applyAutoEnhance() },
                        onReset = { vm.resetAdjustments() }
                    )
                    EditorTool.EFFECTS -> EffectsPanel(
                        effect = vm.currentState.effect,
                        isMaskingEffect = vm.isMaskingEffect,
                        onToggleMasking = { vm.isMaskingEffect = !vm.isMaskingEffect },
                        onToggleInvertMask = { vm.toggleInvertEffectMask() },
                        onClearMask = { vm.clearEffectMask() },
                        onSelectEffect = { vm.selectEffect(it) },
                        onUpdateConfig = { cfg, record -> vm.updateEffectConfig(cfg, record) }
                    )
                    EditorTool.RETOUCH -> RetouchPanel(
                        mode = vm.retouchMode,
                        brushSize = vm.retouchBrushSize,
                        hasPendingMasks = vm.pendingEraseMasks.isNotEmpty(),
                        cloneSourcePoint = vm.cloneSourcePoint,
                        isSettingCloneSource = vm.isSettingCloneSource,
                        onSelectMode = { vm.retouchMode = it },
                        onBrushSizeChange = { vm.retouchBrushSize = it },
                        onApplySmartErase = { vm.applySmartErase() },
                        onClearMasks = { vm.clearEraseMasks() },
                        onToggleSetCloneSource = { vm.isSettingCloneSource = !vm.isSettingCloneSource }
                    )
                    EditorTool.MOSAIC -> MosaicPanel(
                        style = vm.mosaicStyle,
                        brushSize = vm.mosaicBrushSize,
                        blockSize = vm.mosaicBlockSize,
                        onSelectStyle = { vm.mosaicStyle = it },
                        onBrushSizeChange = { vm.mosaicBrushSize = it },
                        onBlockSizeChange = { vm.mosaicBlockSize = it },
                        onClearAll = { vm.clearMosaicStrokes() }
                    )
                    EditorTool.BALLOON -> BalloonPanel(
                        selectedBalloon = vm.selectedLayer() as? WordBalloonLayer,
                        onAddBalloon = { vm.addWordBalloon() },
                        onUpdateBalloon = { b, record -> vm.updateLayer(b, record) },
                        onDeleteBalloon = { vm.deleteLayer(it) }
                    )
                    EditorTool.TITLE -> TitlePanel(
                        selectedTitle = vm.selectedLayer() as? TitleLayer,
                        onAddTitle = { vm.addTitle() },
                        onUpdateTitle = { t, record -> vm.updateLayer(t, record) },
                        onDeleteTitle = { vm.deleteLayer(it) }
                    )
                    EditorTool.STICKERS -> StickerPanel(
                        selectedLayer = vm.selectedLayer(),
                        isErasingImage = vm.isErasingImageLayer,
                        onToggleEraseImage = { vm.isErasingImageLayer = !vm.isErasingImageLayer },
                        onAddSticker = { vm.addSticker(it) },
                        onInsertPhoto = onInsertPhoto,
                        onUpdateLayer = { l, record -> vm.updateLayer(l, record) },
                        onDeleteLayer = { vm.deleteLayer(it) }
                    )
                    EditorTool.PAINT -> PaintPanel(
                        brushType = vm.paintBrushType,
                        color = vm.paintColor,
                        size = vm.paintSize,
                        opacity = vm.paintOpacity,
                        onSelectBrush = { vm.paintBrushType = it },
                        onSelectColor = { vm.paintColor = it },
                        onSizeChange = { vm.paintSize = it },
                        onOpacityChange = { vm.paintOpacity = it },
                        onClearAll = { vm.clearPaintStrokes() }
                    )
                    EditorTool.WARP -> WarpPanel(
                        mode = vm.warpMode,
                        radius = vm.warpRadius,
                        strength = vm.warpStrength,
                        onSelectMode = { vm.warpMode = it },
                        onRadiusChange = { vm.warpRadius = it },
                        onStrengthChange = { vm.warpStrength = it },
                        onResetWarp = { vm.resetWarp() }
                    )
                    EditorTool.CROP -> CropPanel(
                        transform = vm.currentState.transform,
                        currentWidth = vm.sourceFullBitmap?.width ?: 1080,
                        currentHeight = vm.sourceFullBitmap?.height ?: 1080,
                        onRotateLeft = { vm.rotateLeft() },
                        onRotateRight = { vm.rotateRight() },
                        onFlipH = { vm.toggleFlipH() },
                        onFlipV = { vm.toggleFlipV() },
                        onUpdateTransform = { t, record -> vm.updateTransform(t, record) },
                        onReset = { vm.resetTransform() },
                        onResize = { w, h -> vm.resizeCanvas(w, h) }
                    )
                    EditorTool.LAYERS -> Unit
                }
            }
        } else {
            // Bottom Tool Dock (shown only when no tool session is active)
            val dockTools = listOf(
                EditorTool.ADJUST to Icons.Rounded.Tune,
                EditorTool.EFFECTS to Icons.Rounded.AutoAwesome,
                EditorTool.RETOUCH to Icons.Rounded.AutoFixHigh,
                EditorTool.MOSAIC to Icons.Rounded.BlurOn,
                EditorTool.BALLOON to Icons.Rounded.ChatBubbleOutline,
                EditorTool.TITLE to Icons.Rounded.Title,
                EditorTool.STICKERS to Icons.Rounded.Style,
                EditorTool.PAINT to Icons.Rounded.Brush,
                EditorTool.WARP to Icons.Rounded.Gesture,
                EditorTool.CROP to Icons.Rounded.Crop
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                dockTools.forEach { (tool, icon) ->
                    DockToolItem(
                        label = tool.label,
                        icon = icon,
                        selected = false,
                        onClick = { vm.enterTool(tool) }
                    )
                }
            }
        }
    }

    if (showLayersSheet) {
        LayersSheet(
            layers = vm.currentState.layers,
            selectedLayerId = vm.selectedLayerId,
            onDismiss = { showLayersSheet = false },
            onSelect = { id -> vm.selectedLayerId = id },
            onToggleVisible = { layer -> vm.updateLayer(layer.withCommon(visible = !layer.visible), true) },
            onMoveUp = { vm.moveLayerUp(it) },
            onMoveDown = { vm.moveLayerDown(it) },
            onDuplicate = { vm.duplicateLayer(it) },
            onDelete = { vm.deleteLayer(it) }
        )
    }

    if (showExportDialog) {
        ExportDialog(
            onDismiss = { showExportDialog = false },
            onSaveToGallery = { fmt, q, s ->
                showExportDialog = false
                onSaveToGallery(fmt, q, s)
            },
            onShare = { fmt, q, s ->
                showExportDialog = false
                onShare(fmt, q, s)
            }
        )
    }
}

@Composable
private fun DockToolItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) StudioAccent.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) StudioAccent else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) StudioCyan else StudioTextMuted,
            modifier = Modifier.size(20.dp)
        )
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) StudioTextPrimary else StudioTextMuted
        )
    }
}
