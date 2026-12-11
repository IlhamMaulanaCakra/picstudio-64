package com.picstudio64.editor

import com.picstudio64.editor.model.AdjustmentState
import com.picstudio64.editor.model.EditorSnapshot
import com.picstudio64.editor.model.EffectConfig
import com.picstudio64.editor.model.EraseStroke
import com.picstudio64.editor.model.MosaicStroke
import com.picstudio64.editor.model.MosaicStyle
import com.picstudio64.editor.model.NormalizedPoint
import com.picstudio64.editor.model.RetouchMode
import com.picstudio64.editor.model.StickerLayer
import com.picstudio64.editor.model.TransformState
import com.picstudio64.editor.model.WarpMesh
import com.picstudio64.editor.model.WordBalloonLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorModelsTest {

    @Test
    fun adjustmentIdentityAndChange() {
        val adj = AdjustmentState()
        assertTrue(adj.isIdentity)
        val modified = adj.copy(brightness = 0.25f)
        assertFalse(modified.isIdentity)
    }

    @Test
    fun transformIdentityAndChange() {
        val t = TransformState()
        assertTrue(t.isIdentity)
        assertFalse(t.copy(rotation90 = 90).isIdentity)
        assertFalse(t.copy(cropLeft = 0.1f).isIdentity)
    }

    @Test
    fun warpMeshIdentityAndDeformation() {
        val mesh = WarpMesh(cols = 8, rows = 8, verts = WarpMesh.createIdentityMesh(8, 8))
        assertTrue(mesh.isIdentity)
        assertEquals(9 * 9 * 2, mesh.verts.size)

        val copy = mesh.copyMesh()
        copy.verts[20] += 0.05f
        assertFalse(copy.isIdentity)
        assertTrue(mesh.isIdentity)
    }

    @Test
    fun overlayDuplicationGeneratesNewId() {
        val balloon = WordBalloonLayer(text = "Test")
        val dup = balloon.duplicateWithNewId() as WordBalloonLayer
        assertNotEquals(balloon.id, dup.id)
        assertEquals("Test", dup.text)

        val sticker = StickerLayer(
            stickerId = "pow",
            tintColor = 0xFFFFD600.toInt(),
            secondaryColor = 0xFFFF3D57.toInt()
        )
        val snap = EditorSnapshot(
            effect = EffectConfig(color1 = 0xFF1D1B4B.toInt(), color2 = 0xFFFF6B9D.toInt()),
            layers = listOf(balloon, sticker)
        )
        assertEquals(2, snap.layers.size)
    }

    @Test
    fun mosaicAndEffectMaskModels() {
        val pts = listOf(NormalizedPoint(0.2f, 0.2f), NormalizedPoint(0.5f, 0.5f))
        val mosaic = MosaicStroke(points = pts, style = MosaicStyle.BLUR, brushSize = 0.06f, blockSize = 0.7f)
        assertEquals(MosaicStyle.BLUR, mosaic.style)
        assertEquals(2, mosaic.points.size)

        val mask = EraseStroke(points = pts, radius = 0.05f)
        val eff = EffectConfig(
            color1 = 0xFF1D1B4B.toInt(),
            color2 = 0xFFFF6B9D.toInt(),
            maskStrokes = listOf(mask),
            invertMask = true
        )
        assertTrue(eff.invertMask)
        assertEquals(1, eff.maskStrokes.size)
        assertEquals(4, RetouchMode.entries.size)
    }
}
