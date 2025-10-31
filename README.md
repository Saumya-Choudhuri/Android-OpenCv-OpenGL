# Android OpenCV + OpenGL Edge Viewer

Real-time edge detection viewer that combines:

- Android camera capture (Camera2 + `TextureView`-style `SurfaceTexture`).
- JNI + C++ OpenCV pipeline (Canny / grayscale processing).
- OpenGL ES 2.0 renderer for displaying processed frames.
- TypeScript web dashboard to preview a sample processed frame and show frame stats.

## Repo structure

- `app/` – Android app entry point (UI, camera, JNI bridge, pipeline coordination).
- `gl/` – OpenGL ES renderer packaged as an Android library module.
- `jni/` – Native CMake project with OpenCV-powered frame processing.
- `web/` – Minimal TypeScript web viewer that simulates receiving processed frames.

## Android build instructions

1. Install the Android SDK (API 34), NDK r26c (`26.3.11579264`), and CMake 3.22.1 via Android Studio.
2. Download the OpenCV Android SDK and point the `OpenCV_DIR` environment variable (or CMake cache) at its `sdk/native/jni` directory before syncing the project. Example:

	```bash
	export OpenCV_DIR=$HOME/Android/OpenCV-android-sdk/sdk/native/jni
	```

3. Sync and build the project with Gradle:

	```bash
	./gradlew assembleDebug
	```

4. Deploy to a device running Android 8.0 (API 26) or later. The app requests camera permission on first launch. Use the toggle buttons to switch between raw and edge-processed rendering.

## Web viewer instructions

1. Install dependencies and compile the TypeScript source:

	```bash
	cd web
	npm install
	npm run build
	```

2. Optional: launch a lightweight dev server (uses lite-server) to preview the static frame UI.

	```bash
	npm run dev
	```

	The page displays a sample processed frame (Base64 PNG) and simulates FPS updates. Replace the dummy data in `src/viewer.ts` with live data sourcing logic (REST/WebSocket) for integration.

## Architecture overview

1. **Camera capture** – `CameraController` streams frames via `ImageReader` in the YUV_420_888 format while dropping excess frames to maintain throughput.
2. **Native processing** – `EdgePipeline` converts each frame to NV21, offloads to `NativeFrameProcessor` (JNI) where OpenCV performs Canny edge detection (or passthrough for raw mode).
3. **Rendering** – Processed RGBA frames are uploaded to an OpenGL texture inside `EdgeRenderer`, drawn onto a fullscreen quad, and displayed in `EdgeSurfaceView`.
4. **Stats reporting** – `FrameStatsTracker` smooths FPS measurements, reporting them back to the UI overlay. The web viewer mirrors this concept with static sample data.

## Testing & validation

- Run the Android app on a physical device to verify camera permission flow, mode toggle, and FPS overlay.
- Use `adb logcat` with tag `EdgeProcessorNative` for JNI processing diagnostics.
- Run `npm test` (not configured) – add custom tests if extending the TypeScript portion.

## Next steps / enhancements

- Stream frames to the web viewer through a lightweight HTTP or WebSocket bridge.
- Add shader-based effects (grayscale, invert) directly inside the OpenGL pipeline.
- Extend native processing for additional OpenCV filters (e.g., Sobel, blur).