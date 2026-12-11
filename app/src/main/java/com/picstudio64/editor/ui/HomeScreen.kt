package com.picstudio64.editor.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picstudio64.editor.model.BlankCanvasBg
import com.picstudio64.editor.ui.theme.StudioAccent
import com.picstudio64.editor.ui.theme.StudioBg
import com.picstudio64.editor.ui.theme.StudioBorder
import com.picstudio64.editor.ui.theme.StudioCard
import com.picstudio64.editor.ui.theme.StudioCyan
import com.picstudio64.editor.ui.theme.StudioPanel
import com.picstudio64.editor.ui.theme.StudioTextMuted
import com.picstudio64.editor.ui.theme.StudioTextPrimary

@Composable
fun HomeScreen(
    hasSavedDraft: Boolean,
    draftThumbnail: Bitmap?,
    onResumeDraft: () -> Unit,
    onDiscardDraft: () -> Unit,
    onPickPhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    onCreateBlank: (Int, Int, BlankCanvasBg) -> Unit
) {
    var showBlankDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF131722), StudioBg, Color(0xFF0A0C10))
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(StudioAccent, StudioCyan))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        "PicStudio 64",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StudioTextPrimary
                    )
                    Text(
                        "64-bit Photo & Comic Studio • All Features Unlocked",
                        fontSize = 12.sp,
                        color = StudioCyan
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            if (hasSavedDraft) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(StudioPanel)
                        .border(1.dp, StudioCyan.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .clickable { onResumeDraft() }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (draftThumbnail != null) {
                        Image(
                            bitmap = draftThumbnail.asImageBitmap(),
                            contentDescription = "Draft",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Resume Last Project", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = StudioCyan)
                        Text("Tap to continue your saved edit", fontSize = 11.sp, color = StudioTextMuted)
                    }
                    IconButton(onClick = onDiscardDraft) {
                        Icon(Icons.Rounded.Close, contentDescription = "Discard Draft", tint = StudioTextMuted)
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            // Primary Actions
            Button(
                onClick = onPickPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("Open Photo from Gallery", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onTakePhoto,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = StudioCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Camera", color = StudioTextPrimary, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = { showBlankDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder)
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = StudioCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Blank Canvas", color = StudioTextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                "STUDIO TOOLKIT",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = StudioTextMuted,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(12.dp))

            val features = listOf(
                Triple(Icons.Rounded.Tune, "Pro Adjustments", "Exposure, Curves, RGB, Sharpen, Vignette"),
                Triple(Icons.Rounded.AutoAwesome, "22+ Effects", "Vintage, Pop Color, Glitch, Tilt-Shift, Sketch"),
                Triple(Icons.Rounded.ChatBubbleOutline, "Word Balloons & Titles", "Draggable tails, curved text, gradients"),
                Triple(Icons.Rounded.Style, "Stickers & Cutouts", "21+ vector stickers, insert photo, mask erase"),
                Triple(Icons.Rounded.Brush, "Paint & Distort Warp", "Neon, airbrush, mosaic censor & mesh warp"),
                Triple(Icons.Rounded.Crop, "Crop, Straighten & Export", "Multi-step Undo/Redo, PNG/JPEG/WebP export")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                features.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (icon, title, sub) ->
                            FeatureCard(icon, title, sub, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Text(
            "Pure 64-bit Kotlin Engine • Ready for Android 8–16",
            fontSize = 11.sp,
            color = StudioTextMuted,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }

    if (showBlankDialog) {
        BlankCanvasDialog(
            onDismiss = { showBlankDialog = false },
            onCreate = { w, h, bg ->
                showBlankDialog = false
                onCreateBlank(w, h, bg)
            }
        )
    }
}

@Composable
private fun FeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(StudioPanel)
            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(6.dp))
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = StudioTextPrimary)
        Text(subtitle, fontSize = 11.sp, color = StudioTextMuted, lineHeight = 14.sp)
    }
}

@Composable
private fun BlankCanvasDialog(
    onDismiss: () -> Unit,
    onCreate: (Int, Int, BlankCanvasBg) -> Unit
) {
    val sizes = listOf(
        "Square (1080×1080)" to (1080 to 1080),
        "Portrait (1080×1350)" to (1080 to 1350),
        "Story (1080×1920)" to (1080 to 1920),
        "HD Wide (1920×1080)" to (1920 to 1080)
    )
    var selectedSizeIdx by remember { mutableIntStateOf(0) }
    var selectedBg by remember { mutableStateOf(BlankCanvasBg.WHITE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioPanel,
        title = { Text("New Blank Canvas", color = StudioTextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Canvas Size", fontSize = 12.sp, color = StudioTextMuted)
                sizes.forEachIndexed { idx, (label, _) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (idx == selectedSizeIdx) StudioAccent.copy(alpha = 0.25f) else StudioCard)
                            .clickable { selectedSizeIdx = idx }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            label,
                            color = if (idx == selectedSizeIdx) StudioCyan else StudioTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Text("Background", fontSize = 12.sp, color = StudioTextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BlankCanvasBg.entries.forEach { bg ->
                        FilterChip(
                            selected = selectedBg == bg,
                            onClick = { selectedBg = bg },
                            label = { Text(bg.label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val (w, h) = sizes[selectedSizeIdx].second
                    onCreate(w, h, selectedBg)
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = StudioTextMuted) }
        }
    )
}
