package com.picstudio64.editor.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.picstudio64.editor.engine.BitmapIO
import com.picstudio64.editor.engine.DraftManager
import com.picstudio64.editor.engine.ImageProcessor
import com.picstudio64.editor.engine.InpaintEngine
import com.picstudio64.editor.engine.OverlayRenderer
import com.picstudio64.editor.model.AdjustmentState
import com.picstudio64.editor.model.BlankCanvasBg
import com.picstudio64.editor.model.BrushType
import com.picstudio64.editor.model.EditorSnapshot
import com.picstudio64.editor.model.EditorTool
import com.picstudio64.editor.model.EffectConfig
import com.picstudio64.editor.model.EffectType
import com.picstudio64.editor.model.EraseStroke
import com.picstudio64.editor.model.ExportFormat
import com.picstudio64.editor.model.ImageOverlayLayer
import com.picstudio64.editor.model.MosaicStroke
import com.picstudio64.editor.model.MosaicStyle
import com.picstudio64.editor.model.NormalizedPoint
import com.picstudio64.editor.model.OverlayLayer
import com.picstudio64.editor.model.PaintStroke
import com.picstudio64.editor.model.RetouchMode
import com.picstudio64.editor.model.StickerLayer
import com.picstudio64.editor.model.StickerSpec
import com.picstudio64.editor.model.TitleLayer
import com.picstudio64.editor.model.TransformState
import com.picstudio64.editor.model.WarpMesh
import com.picstudio64.editor.model.WarpMode
import com.picstudio64.editor.model.WordBalloonLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class EditorViewModel(app: Application) : AndroidViewModel(app) {

    var hasImage by mutableStateOf(false)
        private set

    var sourceFullBitmap by mutableStateOf<Bitmap?>(null)
        private set

    var previewSourceBitmap by mutableStateOf<Bitmap?>(null)
        private set

    var renderedBaseBitmap by mutableStateOf<Bitmap?>(null)
        private set

    var currentState by mutableStateOf(EditorSnapshot())
        private set

    var activeTool by mutableStateOf<EditorTool?>(null)
    var pendingCameraUri: Uri? = null
    private var toolSessionStartSnapshot: EditorSnapshot? = null
    private var toolSessionUndoBaseSize: Int = 0
    var selectedLayerId by mutableStateOf<String?>(null)
    var isComparingOriginal by mutableStateOf(false)
    var isBusy by mutableStateOf(false)
    var statusMessage by mutableStateOf<String?>(null)

    // Paint tool live state
    var paintBrushType by mutableStateOf(BrushType.NORMAL)
    var paintColor by mutableIntStateOf(Color.parseColor("#00D4FF"))
    var paintSize by mutableFloatStateOf(0.024f)
    var paintOpacity by mutableFloatStateOf(1f)
    var activePaintStroke by mutableStateOf<PaintStroke?>(null)

    // Image layer mask eraser mode
    var isErasingImageLayer by mutableStateOf(false)
    var activeEraseStroke by mutableStateOf<EraseStroke?>(null)

    // Warp tool live state
    var warpMode by mutableStateOf(WarpMode.PUSH)
    var warpRadius by mutableFloatStateOf(0.20f)
    var warpStrength by mutableFloatStateOf(0.55f)
    var liveWarpMesh by mutableStateOf<WarpMesh?>(null)

    // Retouch (AI Smart Eraser, Spot Heal, Red-Eye, Clone Stamp)
    var retouchMode by mutableStateOf(RetouchMode.SMART_ERASE)
    var retouchBrushSize by mutableFloatStateOf(0.055f)
    var pendingEraseMasks by mutableStateOf<List<EraseStroke>>(emptyList())
    var activeRetouchStroke by mutableStateOf<EraseStroke?>(null)
    var cloneSourcePoint by mutableStateOf<NormalizedPoint?>(null)
    var isSettingCloneSource by mutableStateOf(false)

    // Mosaic / Censor tool
    var mosaicStyle by mutableStateOf(MosaicStyle.PIXELATE)
    var mosaicBrushSize by mutableFloatStateOf(0.055f)
    var mosaicBlockSize by mutableFloatStateOf(0.5f)
    var activeMosaicStroke by mutableStateOf<MosaicStroke?>(null)

    // Effect Brush Mask
    var isMaskingEffect by mutableStateOf(false)
    var effectMaskBrushSize by mutableFloatStateOf(0.06f)
    var activeEffectMaskStroke by mutableStateOf<EraseStroke?>(null)

    // Draft Auto-Save
    var hasSavedDraft by mutableStateOf(false)
        private set
    var draftThumbnail by mutableStateOf<Bitmap?>(null)
        private set

    init {
        refreshDraftInfo()
    }

    // Undo / Redo stacks
    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    private var renderJob: Job? = null

    fun openImageUri(uri: Uri) {
        viewModelScope.launch {
            isBusy = true
            val full = withContext(Dispatchers.IO) {
                BitmapIO.loadBitmapFromUri(getApplication(), uri, maxEdge = 2560)
            }
            if (full == null) {
                statusMessage = "Could not load image"
                isBusy = false
                return@launch
            }
            initializeWithBitmap(full)
            isBusy = false
        }
    }

    fun openBlankCanvas(width: Int, height: Int, bg: BlankCanvasBg) {
        viewModelScope.launch {
            isBusy = true
            val bmp = withContext(Dispatchers.Default) {
                BitmapIO.createBlankCanvas(width, height, bg)
            }
            initializeWithBitmap(bmp)
            isBusy = false
        }
    }

    fun closeToHome() {
        renderJob?.cancel()
        hasImage = false
        sourceFullBitmap = null
        previewSourceBitmap = null
        renderedBaseBitmap = null
        currentState = EditorSnapshot()
        undoStack.clear()
        redoStack.clear()
        selectedLayerId = null
        activeTool = null
        toolSessionStartSnapshot = null
        liveWarpMesh = null
        activePaintStroke = null
        pendingEraseMasks = emptyList()
        activeRetouchStroke = null
        activeMosaicStroke = null
        activeEffectMaskStroke = null
        isMaskingEffect = false
        refreshDraftInfo()
    }

    private fun initializeWithBitmap(full: Bitmap) {
        sourceFullBitmap = full
        previewSourceBitmap = BitmapIO.downscaleIfNeeded(full, 1440)
        currentState = EditorSnapshot()
        undoStack.clear()
        redoStack.clear()
        selectedLayerId = null
        activeTool = null
        toolSessionStartSnapshot = null
        liveWarpMesh = null
        hasImage = true
        scheduleRender(immediate = true)
    }

    fun enterTool(tool: EditorTool) {
        isErasingImageLayer = false
        isMaskingEffect = false
        pendingEraseMasks = emptyList()
        activeRetouchStroke = null
        activeMosaicStroke = null
        activeEffectMaskStroke = null
        toolSessionStartSnapshot = currentState
        toolSessionUndoBaseSize = undoStack.size
        activeTool = tool
    }

    fun commitToolSession() {
        commitWarp()
        commitPaintStroke()
        commitMosaicStroke()
        commitEffectMaskStroke()
        isErasingImageLayer = false
        isMaskingEffect = false
        pendingEraseMasks = emptyList()
        activeRetouchStroke = null
        toolSessionStartSnapshot = null
        activeTool = null
        saveDraftAsync()
    }

    fun cancelToolSession() {
        liveWarpMesh = null
        activePaintStroke = null
        activeMosaicStroke = null
        activeRetouchStroke = null
        activeEffectMaskStroke = null
        pendingEraseMasks = emptyList()
        isErasingImageLayer = false
        isMaskingEffect = false
        val startSnap = toolSessionStartSnapshot
        if (startSnap != null) {
            while (undoStack.size > toolSessionUndoBaseSize) {
                undoStack.removeLast()
            }
            currentState = startSnap
            if (selectedLayerId != null && currentState.layers.none { it.id == selectedLayerId }) {
                selectedLayerId = null
            }
            scheduleRender(immediate = true)
        }
        toolSessionStartSnapshot = null
        activeTool = null
    }

    fun pushState(newState: EditorSnapshot, recordUndo: Boolean = true, reRenderBase: Boolean = true) {
        if (recordUndo && newState != currentState) {
            undoStack.addLast(currentState)
            if (undoStack.size > 25) undoStack.removeFirst()
            redoStack.clear()
        }
        currentState = newState
        if (reRenderBase) {
            scheduleRender(immediate = false)
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(currentState)
        currentState = undoStack.removeLast()
        if (selectedLayerId != null && currentState.layers.none { it.id == selectedLayerId }) {
            selectedLayerId = null
        }
        scheduleRender(immediate = true)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(currentState)
        currentState = redoStack.removeLast()
        scheduleRender(immediate = true)
    }

    fun scheduleRender(immediate: Boolean = false) {
        val src = previewSourceBitmap ?: return
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            if (!immediate) delay(45)
            val snap = currentState
            val mesh = liveWarpMesh ?: snap.warpMesh
            val effectiveSrc = snap.retouchedBitmap?.let { BitmapIO.downscaleIfNeeded(it, 1440) } ?: src
            val bmp = withContext(Dispatchers.Default) {
                ImageProcessor.renderBasePipeline(
                    source = effectiveSrc,
                    transform = snap.transform,
                    warpMesh = mesh,
                    adjustments = snap.adjustments,
                    effect = snap.effect
                )
            }
            renderedBaseBitmap = bmp
        }
    }

    // --- Adjustments ---
    fun updateAdjustments(adj: AdjustmentState, recordUndo: Boolean = false) {
        pushState(currentState.copy(adjustments = adj), recordUndo = recordUndo, reRenderBase = true)
    }

    fun commitAdjustments(previous: AdjustmentState, updated: AdjustmentState) {
        if (previous == updated) return
        undoStack.addLast(currentState.copy(adjustments = previous))
        if (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
        currentState = currentState.copy(adjustments = updated)
        scheduleRender(immediate = true)
    }

    fun applyAutoEnhance() {
        val auto = currentState.adjustments.copy(
            contrast = 1.15f,
            saturation = 1.18f,
            highlights = -0.10f,
            shadows = 0.16f,
            sharpen = 0.22f
        )
        pushState(currentState.copy(adjustments = auto), recordUndo = true, reRenderBase = true)
    }

    fun resetAdjustments() {
        pushState(currentState.copy(adjustments = AdjustmentState()), recordUndo = true, reRenderBase = true)
    }

    // --- Effects ---
    fun selectEffect(type: EffectType) {
        val next = currentState.effect.copy(
            type = type,
            intensity = if (type == EffectType.NONE) 1f else currentState.effect.intensity
        )
        pushState(currentState.copy(effect = next), recordUndo = true, reRenderBase = true)
    }

    fun updateEffectConfig(config: EffectConfig, recordUndo: Boolean = false) {
        pushState(currentState.copy(effect = config), recordUndo = recordUndo, reRenderBase = true)
    }

    // --- Crop & Transform ---
    fun rotateLeft() {
        val rot = (currentState.transform.rotation90 + 270) % 360
        pushState(currentState.copy(transform = currentState.transform.copy(rotation90 = rot)))
    }

    fun rotateRight() {
        val rot = (currentState.transform.rotation90 + 90) % 360
        pushState(currentState.copy(transform = currentState.transform.copy(rotation90 = rot)))
    }

    fun toggleFlipH() {
        pushState(currentState.copy(transform = currentState.transform.copy(flipH = !currentState.transform.flipH)))
    }

    fun toggleFlipV() {
        pushState(currentState.copy(transform = currentState.transform.copy(flipV = !currentState.transform.flipV)))
    }

    fun updateTransform(t: TransformState, recordUndo: Boolean = true) {
        pushState(currentState.copy(transform = t), recordUndo = recordUndo, reRenderBase = true)
    }

    fun resetTransform() {
        pushState(currentState.copy(transform = TransformState()), recordUndo = true, reRenderBase = true)
    }

    fun resizeCanvas(newWidth: Int, newHeight: Int) {
        val src = sourceFullBitmap ?: return
        viewModelScope.launch {
            isBusy = true
            val resized = withContext(Dispatchers.Default) {
                Bitmap.createScaledBitmap(src, newWidth.coerceIn(64, 4096), newHeight.coerceIn(64, 4096), true)
            }
            sourceFullBitmap = resized
            previewSourceBitmap = BitmapIO.downscaleIfNeeded(resized, 1440)
            scheduleRender(immediate = true)
            statusMessage = "Resized to ${resized.width}×${resized.height}"
            isBusy = false
        }
    }

    // --- Warp ---
    fun stepWarp(cx: Float, cy: Float, prevX: Float, prevY: Float) {
        val baseMesh = liveWarpMesh ?: currentState.warpMesh
        liveWarpMesh = ImageProcessor.deformWarpMesh(
            mesh = baseMesh,
            mode = warpMode,
            cx = cx,
            cy = cy,
            prevX = prevX,
            prevY = prevY,
            radius = warpRadius,
            strength = warpStrength
        )
        scheduleRender(immediate = true)
    }

    fun commitWarp() {
        val mesh = liveWarpMesh ?: return
        liveWarpMesh = null
        pushState(currentState.copy(warpMesh = mesh), recordUndo = true, reRenderBase = true)
    }

    fun resetWarp() {
        liveWarpMesh = null
        pushState(currentState.copy(warpMesh = WarpMesh()), recordUndo = true, reRenderBase = true)
    }

    // --- Paint ---
    fun startPaintStroke(pt: NormalizedPoint) {
        activePaintStroke = PaintStroke(
            points = listOf(pt),
            brushType = paintBrushType,
            color = paintColor,
            strokeWidth = paintSize,
            opacity = paintOpacity
        )
    }

    fun appendPaintPoint(pt: NormalizedPoint) {
        val cur = activePaintStroke ?: return
        activePaintStroke = cur.copy(points = cur.points + pt)
    }

    fun commitPaintStroke() {
        val stroke = activePaintStroke ?: return
        activePaintStroke = null
        pushState(
            currentState.copy(paintStrokes = currentState.paintStrokes + stroke),
            recordUndo = true,
            reRenderBase = false
        )
    }

    fun clearPaintStrokes() {
        if (currentState.paintStrokes.isEmpty()) return
        pushState(currentState.copy(paintStrokes = emptyList()), recordUndo = true, reRenderBase = false)
    }

    // --- Overlays / Layers ---
    fun addWordBalloon() {
        val layer = WordBalloonLayer()
        pushState(
            currentState.copy(layers = currentState.layers + layer),
            recordUndo = true,
            reRenderBase = false
        )
        selectedLayerId = layer.id
    }

    fun addTitle() {
        val layer = TitleLayer()
        pushState(
            currentState.copy(layers = currentState.layers + layer),
            recordUndo = true,
            reRenderBase = false
        )
        selectedLayerId = layer.id
    }

    fun addSticker(spec: StickerSpec) {
        val layer = StickerLayer(
            name = spec.label,
            stickerId = spec.id,
            tintColor = spec.defaultPrimary,
            secondaryColor = spec.defaultSecondary
        )
        pushState(
            currentState.copy(layers = currentState.layers + layer),
            recordUndo = true,
            reRenderBase = false
        )
        selectedLayerId = layer.id
    }

    fun insertImageOverlay(uri: Uri) {
        viewModelScope.launch {
            isBusy = true
            val bmp = withContext(Dispatchers.IO) {
                BitmapIO.loadBitmapFromUri(getApplication(), uri, maxEdge = 1280)
            }
            if (bmp != null) {
                val layer = ImageOverlayLayer(bitmap = bmp)
                pushState(
                    currentState.copy(layers = currentState.layers + layer),
                    recordUndo = true,
                    reRenderBase = false
                )
                selectedLayerId = layer.id
                activeTool = EditorTool.STICKERS
            } else {
                statusMessage = "Failed to insert image"
            }
            isBusy = false
        }
    }

    fun selectedLayer(): OverlayLayer? =
        currentState.layers.firstOrNull { it.id == selectedLayerId }

    fun updateLayer(updated: OverlayLayer, recordUndo: Boolean = true) {
        val list = currentState.layers.map { if (it.id == updated.id) updated else it }
        pushState(currentState.copy(layers = list), recordUndo = recordUndo, reRenderBase = false)
    }

    fun deleteLayer(id: String) {
        val list = currentState.layers.filterNot { it.id == id }
        if (selectedLayerId == id) selectedLayerId = null
        pushState(currentState.copy(layers = list), recordUndo = true, reRenderBase = false)
    }

    fun duplicateLayer(id: String) {
        val target = currentState.layers.firstOrNull { it.id == id } ?: return
        val copy = target.duplicateWithNewId()
        pushState(currentState.copy(layers = currentState.layers + copy), recordUndo = true, reRenderBase = false)
        selectedLayerId = copy.id
    }

    fun moveLayerUp(id: String) {
        val idx = currentState.layers.indexOfFirst { it.id == id }
        if (idx < 0 || idx >= currentState.layers.lastIndex) return
        val mutable = currentState.layers.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(idx + 1, item)
        pushState(currentState.copy(layers = mutable), recordUndo = true, reRenderBase = false)
    }

    fun moveLayerDown(id: String) {
        val idx = currentState.layers.indexOfFirst { it.id == id }
        if (idx <= 0) return
        val mutable = currentState.layers.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(idx - 1, item)
        pushState(currentState.copy(layers = mutable), recordUndo = true, reRenderBase = false)
    }

    // --- Export & Share ---
    fun exportToGallery(format: ExportFormat, quality: Int, scaleFactor: Float, onDone: (Boolean, String) -> Unit) {
        val full = sourceFullBitmap ?: return
        viewModelScope.launch {
            isBusy = true
            val snap = currentState
            val ok = withContext(Dispatchers.Default) {
                val composed = OverlayRenderer.composeFullExport(full, snap, scaleFactor)
                val uri = BitmapIO.saveBitmapToGallery(getApplication(), composed, format, quality)
                composed.recycle()
                uri != null
            }
            isBusy = false
            onDone(ok, if (ok) "Saved to Pictures/PicStudio64" else "Export failed")
        }
    }

    fun prepareShareUri(format: ExportFormat, quality: Int, scaleFactor: Float, onReady: (Uri?) -> Unit) {
        val full = sourceFullBitmap ?: return
        viewModelScope.launch {
            isBusy = true
            val snap = currentState
            val uri = withContext(Dispatchers.Default) {
                val composed = OverlayRenderer.composeFullExport(full, snap, scaleFactor)
                val u = BitmapIO.saveTempShareUri(getApplication(), composed, format, quality)
                composed.recycle()
                u
            }
            isBusy = false
            onReady(uri)
        }
    }

    // --- Retouch (AI Smart Eraser, Spot Heal, Red-Eye, Clone Stamp) ---
    fun startRetouchStroke(pt: NormalizedPoint) {
        if (retouchMode == RetouchMode.CLONE_STAMP && (isSettingCloneSource || cloneSourcePoint == null)) {
            cloneSourcePoint = pt
            isSettingCloneSource = false
            statusMessage = "Clone source set"
            return
        }
        activeRetouchStroke = EraseStroke(points = listOf(pt), radius = retouchBrushSize)
    }

    fun appendRetouchPoint(pt: NormalizedPoint) {
        val cur = activeRetouchStroke ?: return
        activeRetouchStroke = cur.copy(points = cur.points + pt)
    }

    fun commitRetouchStroke() {
        val stroke = activeRetouchStroke ?: return
        activeRetouchStroke = null
        if (retouchMode == RetouchMode.SMART_ERASE) {
            pendingEraseMasks = pendingEraseMasks + stroke
            return
        }
        val base = currentState.retouchedBitmap ?: sourceFullBitmap ?: return
        val mode = retouchMode
        val srcPt = cloneSourcePoint
        viewModelScope.launch {
            isBusy = true
            val result = withContext(Dispatchers.Default) {
                when (mode) {
                    RetouchMode.SPOT_HEAL -> InpaintEngine.spotHeal(base, stroke)
                    RetouchMode.RED_EYE -> InpaintEngine.fixRedEye(base, stroke)
                    RetouchMode.CLONE_STAMP -> if (srcPt != null) {
                        InpaintEngine.cloneStamp(base, stroke, srcPt.x, srcPt.y)
                    } else null
                    RetouchMode.SMART_ERASE -> null
                }
            }
            if (result != null) {
                pushState(currentState.copy(retouchedBitmap = result), recordUndo = true, reRenderBase = true)
            }
            isBusy = false
        }
    }

    fun applySmartErase() {
        if (pendingEraseMasks.isEmpty()) return
        val base = currentState.retouchedBitmap ?: sourceFullBitmap ?: return
        val masks = pendingEraseMasks
        viewModelScope.launch {
            isBusy = true
            val result = withContext(Dispatchers.Default) {
                InpaintEngine.smartErase(base, masks)
            }
            pendingEraseMasks = emptyList()
            pushState(currentState.copy(retouchedBitmap = result), recordUndo = true, reRenderBase = true)
            isBusy = false
        }
    }

    fun clearEraseMasks() {
        pendingEraseMasks = emptyList()
        activeRetouchStroke = null
    }

    // --- Mosaic / Censor ---
    fun startMosaicStroke(pt: NormalizedPoint) {
        activeMosaicStroke = MosaicStroke(
            points = listOf(pt),
            style = mosaicStyle,
            brushSize = mosaicBrushSize,
            blockSize = mosaicBlockSize
        )
    }

    fun appendMosaicPoint(pt: NormalizedPoint) {
        val cur = activeMosaicStroke ?: return
        activeMosaicStroke = cur.copy(points = cur.points + pt)
    }

    fun commitMosaicStroke() {
        val stroke = activeMosaicStroke ?: return
        activeMosaicStroke = null
        pushState(
            currentState.copy(mosaicStrokes = currentState.mosaicStrokes + stroke),
            recordUndo = true,
            reRenderBase = false
        )
    }

    fun clearMosaicStrokes() {
        if (currentState.mosaicStrokes.isEmpty()) return
        pushState(currentState.copy(mosaicStrokes = emptyList()), recordUndo = true, reRenderBase = false)
    }

    // --- Selective Effect Brush Mask ---
    fun startEffectMaskStroke(pt: NormalizedPoint) {
        activeEffectMaskStroke = EraseStroke(points = listOf(pt), radius = effectMaskBrushSize)
    }

    fun appendEffectMaskPoint(pt: NormalizedPoint) {
        val cur = activeEffectMaskStroke ?: return
        activeEffectMaskStroke = cur.copy(points = cur.points + pt)
    }

    fun commitEffectMaskStroke() {
        val stroke = activeEffectMaskStroke ?: return
        activeEffectMaskStroke = null
        val updated = currentState.effect.copy(
            maskStrokes = currentState.effect.maskStrokes + stroke
        )
        pushState(currentState.copy(effect = updated), recordUndo = true, reRenderBase = true)
    }

    fun toggleInvertEffectMask() {
        val updated = currentState.effect.copy(invertMask = !currentState.effect.invertMask)
        pushState(currentState.copy(effect = updated), recordUndo = true, reRenderBase = true)
    }

    fun clearEffectMask() {
        if (currentState.effect.maskStrokes.isEmpty()) return
        val updated = currentState.effect.copy(maskStrokes = emptyList(), invertMask = false)
        pushState(currentState.copy(effect = updated), recordUndo = true, reRenderBase = true)
    }

    // --- Draft Auto-Save ---
    fun refreshDraftInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            val exists = DraftManager.hasDraft(getApplication())
            val thumb = if (exists) DraftManager.loadDraftThumbnail(getApplication()) else null
            withContext(Dispatchers.Main) {
                hasSavedDraft = exists
                draftThumbnail = thumb
            }
        }
    }

    fun saveDraftAsync() {
        val full = sourceFullBitmap ?: return
        val snap = currentState
        viewModelScope.launch(Dispatchers.IO) {
            DraftManager.saveDraft(getApplication(), full, snap)
            withContext(Dispatchers.Main) {
                hasSavedDraft = true
            }
        }
    }

    fun resumeDraft() {
        viewModelScope.launch {
            isBusy = true
            val loaded = withContext(Dispatchers.IO) {
                DraftManager.loadDraft(getApplication())
            }
            if (loaded != null) {
                val (bmp, snap) = loaded
                sourceFullBitmap = bmp
                previewSourceBitmap = BitmapIO.downscaleIfNeeded(bmp, 1440)
                currentState = snap
                undoStack.clear()
                redoStack.clear()
                selectedLayerId = null
                activeTool = null
                hasImage = true
                scheduleRender(immediate = true)
            } else {
                statusMessage = "Could not load draft"
            }
            isBusy = false
        }
    }

    fun discardDraft() {
        viewModelScope.launch(Dispatchers.IO) {
            DraftManager.clearDraft(getApplication())
            withContext(Dispatchers.Main) {
                hasSavedDraft = false
                draftThumbnail = null
            }
        }
    }

    fun clearStatus() {
        statusMessage = null
    }
}
