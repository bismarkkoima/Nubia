# Nubia

A photo editor for Android 10 and later, by bismarkkoima. It has the tool set of a serious mobile editor and the look of a 1995 desktop.

## What it does

- **Colour pop:** keeps the colours you choose and turns the rest grey. Choose from eight named colours, or tap one on the
  photo. It can also recolour, boost or swap the selection, show its mask, and be corrected with a brush.
- **Colour:** an eight-colour mixer, three-way colour grading, and 3D .cube LUT import
- **Refine:** tune image, details, dehaze, denoise, tonal contrast, curves, white balance, lens blur, vignette
- **Curves:** four channels over a live histogram, 24 presets shown on your own photo, and a brush to choose where the curve shows
- **Fix:** selective, brush, healing, erase, expand, head pose, portrait, crop, rotate, perspective
- **Flash camera:** the look of a small digital camera with its flash on, in six styles. Drag the flash onto a face.
- **Style:** HDR, drama, glow, bloom, halation, chromatic aberration, film, vintage, retro, grunge, black & white, noir
- **Retro 95:** 16 colours, 1-bit, handheld, pixels, JPEG crush, tube screen, glitch, desktop-window and postage-stamp frames
- **Stickers:** 311 original stickers in 23 packs, in the styles of 1975 to 2010. Most are rendered in 3D with real light and
  materials: glam, dolls, gadgets, glossy aero, scrapbook, toys, rhinestones, chrome and foil balloons. Others are flat prints: matatu
  slogans, neon, prism foil, pixels and letters. Star the ones you like to find them again.
- **Add:** text, emoji, retro stamps, photo layers with eight blend modes, patterns, double exposure, frames
- **Background:** finds people on the phone, then blurs, recolours, replaces or cuts out what is behind them. A brush
  corrects the edges, and also works for things that are not people.
- **Looks:** save an edit as a look, share it as a file or QR code, and put it on up to 50 photos at once
- **Collage and sizes:** 11 layouts and ready sizes for WhatsApp, Instagram and TikTok
- Every step can be changed or removed later. The last edit is kept when the app closes.

## Layout

- `core` is the image engine in plain Kotlin, with no Android code. Each edit is an `EditOp` in `Ops.kt`, drawn by `Renderer`.
- `app` is the Android app, in Jetpack Compose.

To add a tool, add an `EditOp`, give it a title and sliders in `Ops.kt`, draw it in `Renderer`, and list it in `EditorScreen.kt`.
The compiler points to each `when` that needs the new step.

## Build

Open this folder in Android Studio, or with the Android SDK installed:

    ./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
    ./gradlew test                      # all tests
    ./gradlew -PcoreOnly :core:test     # engine tests only, with no Android SDK

## Fonts

Source Serif 4 for the interface and VT323 for retro stamps, both under the SIL Open Font License. The licences are in `app/src/main/assets`.

## Stickers

`tools/stickers3d` models and renders the 3D stickers with Blender's Python package, and `tools/stickers` draws the flat ones. Both
work from code, with no picture, scan or model used as a source, and both update the index that the app reads. The characters, names
and brands on the stickers are invented. The lettering uses fonts under the SIL Open Font License.

## Home screen picture

`tools/wallpaper.py` draws it from maths alone, with no source photo.

## Limits

- Exports are at most 4096 pixels on the long side, before frames or padding.
- Erase and Expand copy from the rest of the photo. They do not invent new things, so they work best on sky, walls, sand and plants.
- Head pose bends the photo and suits small turns only.
- Automatic subject finding works on people only.
- Google's ML Kit, which finds people, runs on the phone but may send usage statistics to Google.
