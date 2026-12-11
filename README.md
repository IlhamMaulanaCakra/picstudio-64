# PicStudio 64

**PicStudio 64** is a clean-room, 64-bit-native Android photo and comic editor built from scratch with **Kotlin**, **Jetpack Compose**, and a modern **Material 3** dark studio interface.

Designed for modern 64-bit Android devices (`arm64-v8a` / `x86_64`), PicStudio 64 delivers a fast, responsive editing workflow with all tools unlocked and zero 32-bit native library dependencies.

---

## Features

- **Home Studio**
  - Open photos from Gallery or capture directly from Camera
  - Create a Blank Canvas (Square, Portrait, Story, HD Wide) with White, Studio Dark, Transparent, or Neon Gradient backgrounds
  - **Resume Last Project:** Automatic draft saving with thumbnail preview
- **Adjustments**
  - Brightness, Contrast, Saturation, Warmth, Highlights, Shadows, Sharpen, Vignette
  - **Advanced** toggle for Tint, Hue, Red/Green/Blue channel gains
  - B&W, Invert, Auto-Enhance, and Reset
- **22+ Effects & Selective Brush Mask**
  - *Presets:* Vintage, Pop Color, Cross Process, Lomo, Duotone (custom colors), Noir, Cyberpunk, Warm Film, Cool Cinema
  - *Artistic:* Pixelate, Posterize, Solarize, Emboss, Pencil Sketch, Comic Halftone
  - *Stylize:* Soft Blur, Tilt-Shift, RGB Glitch, Kaleidoscope, Spotlight, Color Splash
  - **Brush Mask:** Paint any effect onto specific areas of your photo, with Invert Mask support
- **Retouch & Offline AI Smart Eraser**
  - **AI Erase (Offline Smart Eraser):** Brush over unwanted objects and reconstruct the background locally via multi-scale inward diffusion + patch texture synthesis
  - **Spot Heal:** Quick blemish & dust removal
  - **Red-Eye Fix:** Restore natural dark pupils
  - **Clone Stamp:** Pick a source crosshair and clone textures anywhere
- **Mosaic & Censor Tool**
  - Dedicated **Pixelate**, **Privacy Blur**, and **Black Bar** brushes with adjustable brush size and block/blur strength
- **Word Balloons & Stylized Titles**
  - 6 Balloon styles (Speech, Thought, Shout, Box, Caption, Whisper) with a **draggable tail handle** directly on the canvas
  - Stylized Titles with vertical color gradients, outlines, drop shadows, and curved arc text
- **Stickers, Emojis & Insert Picture**
  - 21 original vector stickers across *Comic & Pop*, *Shapes & Frames*, and *Fun & Props* with live previews
  - 18 Emoji stickers
  - **Insert Picture** with blend modes (Normal, Multiply, Screen, Overlay, Darken, Lighten, Add), opacity, and a **Mask Eraser**
- **Paint & Distort Warp**
  - *Paint:* Pen, Airbrush, Neon Glow, Marker, Mosaic, and Eraser brushes
  - *Warp:* Interactive mesh deformation (Push, Bloat, Pinch, Swirl)
- **Crop, Transform, Layers & Export**
  - Aspect-ratio presets, interactive crop handles, Rotate 90°, Flip, Straighten, and Resize
  - **Per-Feature `Cancel` / `Done` Sessions** to prevent accidental multi-tool edits
  - **Two-Finger Pan & Zoom** while drawing, painting, retouching, or warping
  - Layer Manager (visibility, reorder, duplicate, delete), multi-step Undo/Redo, Hold-to-Compare Original
  - Export to **PNG**, **JPEG**, or **WebP** with quality and resolution scaling, or Share directly

---

## Tech Stack & Requirements

- **Language:** 100% Kotlin (Pure Android `Bitmap`, `Canvas`, `ColorMatrix`, `drawBitmapMesh`)
- **UI:** Jetpack Compose + Material 3
- **Compatibility:**
  - `minSdk`: 26 (Android 8.0)
  - `targetSdk`: 35 (Android 15)
  - `compileSdk`: 36 (Android 16)
  - Native ABIs: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` (no 32-bit-only `.so` blockers)

---

## Building from Source

1. Open `PicStudio64` in **Android Studio**, or build via PowerShell/Terminal:
   ```powershell
   ./gradlew assembleDebug
   ```
2. Run unit tests:
   ```powershell
   ./gradlew testDebugUnitTest
   ```
3. The debug APK will be generated at:
   `app/build/outputs/apk/debug/app-debug.apk`

---

## Credits & Inspiration

- Inspired by **PicSay Pro** by **Shinycore** — huge thanks and credit to the original developer for pioneering the fast, fun, comic-friendly mobile photo editing workflow (word balloons, stylized titles, stickers, and creative effects) that inspired this project.

---

## Disclaimer

This is an independent, non-commercial **fun & learning project** created with the clear purpose of enjoying a PicSay-style photo editing workflow natively on modern 64-bit Android devices.

- PicStudio 64 is **not affiliated with, endorsed by, or connected to Shinycore or PicSay Pro**.
- This repository was written completely from scratch (clean-room) and contains **zero source code, binaries, or assets** from PicSay Pro.
