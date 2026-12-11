package com.picstudio64.editor

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.picstudio64.editor.engine.BitmapIO
import com.picstudio64.editor.ui.EditorScreen
import com.picstudio64.editor.ui.HomeScreen
import com.picstudio64.editor.ui.theme.PicStudio64Theme
import com.picstudio64.editor.viewmodel.EditorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PicStudio64Theme {
                val vm: EditorViewModel = viewModel()

                val pickPhotoLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.GetContent()
                ) { uri ->
                    if (uri != null) vm.openImageUri(uri)
                }

                val insertPhotoLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.GetContent()
                ) { uri ->
                    if (uri != null) vm.insertImageOverlay(uri)
                }

                val takePhotoLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.TakePicture()
                ) { success ->
                    val uri = vm.pendingCameraUri
                    if (success && uri != null) {
                        vm.openImageUri(uri)
                    }
                    vm.pendingCameraUri = null
                }

                LaunchedEffect(vm.statusMessage) {
                    val msg = vm.statusMessage
                    if (msg != null) {
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                        vm.clearStatus()
                    }
                }

                if (!vm.hasImage) {
                    HomeScreen(
                        hasSavedDraft = vm.hasSavedDraft,
                        draftThumbnail = vm.draftThumbnail,
                        onResumeDraft = { vm.resumeDraft() },
                        onDiscardDraft = { vm.discardDraft() },
                        onPickPhoto = {
                            try {
                                pickPhotoLauncher.launch("image/*")
                            } catch (_: Exception) {
                                Toast.makeText(this@MainActivity, "No image picker available", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onTakePhoto = {
                            try {
                                val uri = BitmapIO.createCameraCaptureUri(this@MainActivity)
                                vm.pendingCameraUri = uri
                                takePhotoLauncher.launch(uri)
                            } catch (_: Exception) {
                                vm.pendingCameraUri = null
                                Toast.makeText(this@MainActivity, "No camera app available", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onCreateBlank = { w, h, bg ->
                            vm.openBlankCanvas(w, h, bg)
                        }
                    )
                } else {
                    EditorScreen(
                        vm = vm,
                        onInsertPhoto = {
                            try {
                                insertPhotoLauncher.launch("image/*")
                            } catch (_: Exception) {
                                Toast.makeText(this@MainActivity, "No image picker available", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onSaveToGallery = { fmt, quality, scale ->
                            vm.exportToGallery(fmt, quality, scale) { _, message ->
                                Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                            }
                        },
                        onShare = { fmt, quality, scale ->
                            vm.prepareShareUri(fmt, quality, scale) { shareUri ->
                                if (shareUri != null) {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = fmt.mimeType
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    startActivity(Intent.createChooser(shareIntent, "Share Image"))
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
