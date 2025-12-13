# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

FaceNavi is an Android accessibility app that enables hands-free phone control through facial movements. It uses MediaPipe for face detection and Android's AccessibilityService for system-wide interactions.

**Target Users**: People with motor disabilities who cannot use touchscreens.

## Build & Development Commands

```bash
# Set JAVA_HOME (Windows - required before building)
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"

# Build the project
./gradlew build

# Install and launch on connected device
./gradlew installDebug
adb shell am start -n com.example.facenavi/.MainActivity

# View logs
adb logcat | grep -E "FaceNavi|MediaPipe|Exception"

# Screen mirroring for testing
scrcpy
```

### Required Setup

Before building, download the MediaPipe model (~25MB):
```bash
curl -O https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/latest/face_landmarker.task
mkdir -p app/src/main/assets
mv face_landmarker.task app/src/main/assets/
```

## Architecture

```
Camera (CameraX ImageProxy)
    ↓
MediaPipeFaceDetector → FaceData (landmarks, headPose, blendshapes)
    ├──→ CursorController
    │        ↓
    │    CursorControlStrategy (switchable)
    │        ├── HeadPoseOptimizedStrategy (Mode A - recommended)
    │        ├── LandmarkDirectStrategy (Mode B)
    │        └── TDDDFAStrategy (Mode D - future)
    │        ↓
    │    NormalizedCursorInput (-1 to +1)
    │        ↓
    │    ResponseCurve → OneEuroFilter → CursorPosition → OverlayService
    │
    └──→ GestureProcessor → FaceGesture → AccessibilityService (executes clicks)
```

### Key Layers

| Layer | Purpose | Key Files |
|-------|---------|-----------|
| **Vision** | Face detection via MediaPipe | `core/vision/MediaPipeFaceDetector.kt`, `FaceLandmarkerConfig` |
| **Cursor Strategy** | Switchable tracking algorithms | `core/cursor/strategy/CursorControlStrategy.kt`, `HeadPoseOptimizedStrategy.kt`, `LandmarkDirectStrategy.kt` |
| **Cursor** | Strategy → screen coordinates with smoothing | `core/cursor/CursorController.kt`, `OneEuroFilter.kt`, `ResponseCurve.kt` |
| **Snapping** | Auto-snap cursor to clickable UI elements | `core/cursor/TargetSnapper.kt`, `domain/model/SnappingConfig.kt` |
| **Gesture** | Blink/mouth detection → system actions | `core/gesture/GestureProcessor.kt`, `BlendshapeFilter.kt` |
| **Dwell** | Hover-to-click functionality | `core/dwell/DwellDetector.kt` |
| **Service** | Overlay rendering + system actions | `service/OverlayService.kt`, `FaceNaviAccessibilityService.kt` |
| **UI** | Jetpack Compose screens | `ui/permission/`, `ui/home/`, `ui/settings/`, `ui/calibration/` |

### Data Flow

1. **CameraX** captures frames → **MediaPipeFaceDetector** extracts landmarks
2. **CursorControlStrategy** processes FaceData → normalized cursor input (-1 to +1)
   - **HeadPoseOptimizedStrategy**: Uses MediaPipe Head Pose with multi-frame averaging and outlier filtering
   - **LandmarkDirectStrategy**: Directly tracks nose tip position relative to face center
   - **TDDDFAStrategy**: (Future) High-precision 3D face reconstruction model
3. **ResponseCurve** applies 3-zone curve (dead zone → precision → fast) for FPS-style control
4. **OneEuroFilter** smooths cursor movement (adaptive low-pass filter)
5. **TargetSnapper** applies target snapping (hard snap or magnet mode)
6. **BlendshapeFilter** smooths blendshape values (One Euro Filter for gesture stability)
7. **GestureProcessor** detects blink (CLICK) and mouth open (BACK)
8. **DwellDetector** triggers click when cursor hovers in place
9. **AccessibilityService** dispatches gestures to system

### Cursor Control Modes

The cursor control system uses a **Strategy Pattern** allowing users to switch between different tracking algorithms. Each strategy converts FaceData into a `NormalizedCursorInput` (-1 to +1 range) that feeds into the ResponseCurve and OneEuroFilter pipeline.

**Available Modes** (`domain/model/CursorControlMode.kt`):

| Mode | Strategy | Description | Best For |
|------|----------|-------------|----------|
| **HEAD_POSE_OPTIMIZED** | `HeadPoseOptimizedStrategy` | Uses MediaPipe Head Pose (yaw/pitch) with multi-frame averaging and 3σ outlier filtering | General use (recommended) |
| **LANDMARK_DIRECT** | `LandmarkDirectStrategy` | Tracks nose tip position relative to glabella (眉心), normalized by face bounds | Users preferring smaller head movements |
| **TDDDFA_V2** | `TDDDFAStrategy` | Placeholder for future 3DDFA_V2 model integration | High-precision 3D tracking (coming soon) |

**HeadPoseOptimizedStrategy Parameters** (`core/cursor/strategy/HeadPoseOptimizedStrategy.kt`):

| Parameter | Default | Range | Description |
|-----------|---------|-------|-------------|
| `maxEffectiveAngle` | 15° | 5~30° | Head angle that maps to screen edge |
| `averageFrameCount` | 3 | 1~10 | Frames for moving average (higher = smoother, more lag) |
| `outlierSigma` | 3.0 | - | Standard deviations for outlier rejection |

**LandmarkDirectStrategy Parameters** (`core/cursor/strategy/LandmarkDirectStrategy.kt`):

| Parameter | Default | Range | Description |
|-----------|---------|-------|-------------|
| `sensitivityX` | 2.5 | 0.5~5.0 | Horizontal movement multiplier |
| `sensitivityY` | 2.5 | 0.5~5.0 | Vertical movement multiplier |
| `averageFrameCount` | 3 | 1~10 | Frames for moving average |

Key landmarks used:
- `NOSE_TIP` (index 1): Primary tracking point
- `GLABELLA` (index 168): Reference center point (between eyebrows)
- Face bounding box: For normalization

**Adding a New Strategy**:
1. Create class implementing `CursorControlStrategy` in `core/cursor/strategy/`
2. Add enum value to `CursorControlMode`
3. Instantiate in `CursorController` and add to `setControlMode()` switch
4. Add UI settings in `CursorControlModeSection.kt` if needed

### Cursor Mapping Features

**Asymmetric Mapping** (`CalibrationData.kt`):
Human head movement range is asymmetric (up ~25-30°, down ~45-50°). The system uses non-symmetric mapping with independent sensitivity for each direction.

| Parameter | Default | Description |
|-----------|---------|-------------|
| `sensitivityUp` | 1.4x | Higher default because upward head tilt range is limited |
| `sensitivityDown` | 1.0x | Normal |
| `sensitivityLeft` | 1.0x | Normal |
| `sensitivityRight` | 1.0x | Normal |
| `offsetX` | 0 | Horizontal offset correction (-0.3 to +0.3) |
| `offsetY` | 0 | Vertical offset correction (-0.3 to +0.3) |

**Dead Zone** (`CursorController.kt`):
Filters out micro-jitter from MediaPipe. Head movements smaller than ~0.46° are ignored to prevent cursor shaking.

**Response Curve** (`ResponseCurve.kt`, `ResponseCurveConfig.kt`):
FPS game-style 3-zone control system inspired by Xbox/PlayStation controller curves:

| Zone | Input Range | Behavior |
|------|-------------|----------|
| **Dead Zone** | 0 ~ deadZone | No output (filters jitter) |
| **Precision Zone** | deadZone ~ precisionThreshold | Low sensitivity for fine control |
| **Fast Zone** | precisionThreshold ~ 1.0 | Accelerated for quick repositioning |

Key parameters in `ResponseCurveConfig`:
| Parameter | Default | Range | Description |
|-----------|---------|-------|-------------|
| `deadZone` | 0.05 | 0~0.15 | Input threshold for no movement |
| `precisionThreshold` | 0.35 | 0.1~0.8 | End of precision zone |
| `precisionSensitivity` | 0.4 | 0.1~1.0 | Multiplier in precision zone |
| `fastMaxSensitivity` | 2.0 | 1.0~4.0 | Max multiplier in fast zone |
| `curveType` | SMOOTH | LINEAR/SMOOTH/DYNAMIC/EXPONENTIAL | Curve shape |

Presets available:
- **DEFAULT** (平衡): Balanced for general use
- **PRECISION** (精準): Larger precision zone, lower sensitivity
- **FAST** (快速): Smaller precision zone, higher max sensitivity
- **CUSTOM** (自訂): User-defined parameters

The curve uses polar coordinate (2D) processing via `apply2D()` to avoid diagonal distortion, applying the curve to the input magnitude while preserving direction.

**Target Snapping** (`core/cursor/TargetSnapper.kt`, `domain/model/SnappingConfig.kt`):
Assists users in clicking buttons by automatically snapping or attracting the cursor to nearby clickable UI elements. AccessibilityService scans the screen for clickable nodes and provides their bounds to TargetSnapper.

Two snapping modes:
| Mode | Behavior |
|------|----------|
| **Hard Snap** | Cursor jumps directly to target center when within snap radius |
| **Magnet Mode** | Cursor is gradually attracted to target (closer = stronger pull) |

Key parameters in `SnappingConfig`:
| Parameter | Default | Range | Description |
|-----------|---------|-------|-------------|
| `enabled` | true | - | Enable/disable snapping |
| `mode` | HARD | HARD/MAGNET | Snapping behavior mode |
| `snapRadiusDp` | 80 | 40~160 | Detection radius for nearby targets |
| `exitRadiusMultiplier` | 1.5 | 1.0~3.0 | Stickiness - must move beyond `snapRadius × multiplier` to break free |
| `magnetStrength` | 0.3 | 0~1.0 | Attraction force in magnet mode |
| `magnetSnapThresholdDp` | 15 | - | Distance to snap to center in magnet mode |
| `hideCursorWhenSnapped` | true | - | Hide cursor circle when snapped (avoids obscuring button content) |

Stickiness explained: When snapped to a target, the cursor stays locked until it moves beyond `snapRadius × exitRadiusMultiplier`. Higher values prevent accidental "breaking free" from detection spikes.

**Recenter Button** (`DashboardScreen`):
Sets current head position as new center point AND resets filters. Useful after changing posture.

### Gesture Mappings

| Gesture | Action |
|---------|--------|
| Both eyes blink | Click |
| Mouth open | Back button |
| Head yaw (left/right) | Cursor X axis |
| Head pitch (up/down) | Cursor Y axis |
| Cursor hover (configurable time) | Dwell click |
| Nose wrinkle (皺鼻) | Toggle eye control mode |

> **Note**: `tongueOut` is NOT supported by MediaPipe (see [Issue #4403](https://github.com/google/mediapipe/issues/4403)). Use `noseSneerLeft/Right` instead.

## Tech Stack

- **Language**: Kotlin 1.9 (kapt requires <2.0 for Hilt)
- **UI**: Jetpack Compose + Material 3
- **DI**: Hilt
- **Vision**: MediaPipe Face Landmarker
- **Camera**: CameraX
- **Storage**: Jetpack DataStore (for settings persistence)
- **Min SDK**: 26 (Android 8.0)

## UI Theme

iOS-style dark theme with glassmorphism. Colors defined in `ui/theme/Color.kt`:
- Background: `#0F0F13`
- Cards: `#1C1C1E`
- Accent Blue: `#0A84FF`
- Accent Green: `#30D158`
- Accent Orange: `#FF9F0A` (experimental features)
- Accent Red: `#FF453A` (pause/error states)

## Required Permissions

1. **Camera** - Face detection
2. **Overlay (SYSTEM_ALERT_WINDOW)** - Floating cursor
3. **AccessibilityService** - System-wide click injection

## Safety Features

- **Emergency Stop**: Volume down long-press (3 sec) stops all services
- **Phone Call Pause**: Auto-pauses during calls (`PhoneStateReceiver`)
- **Screen Off Pause**: Auto-pauses when screen locks (`ScreenStateReceiver`)

## Navigation Flow

`PermissionScreen` → `HomeScreen` → `SettingsScreen`
                                 → `CalibrationScreen` (manual 5-point or auto 20-sec)
                                 → `ExpressionCalibrationScreen`

## Control Modes (HomeScreen)

HomeScreen provides two independent toggles for flexible control:

| Toggle | Controls | Description |
|--------|----------|-------------|
| **臉部追蹤** (Face Tracking) | `OverlayService` start/stop | Starts camera, face detection, and gesture processing |
| **游標顯示** (Cursor Display) | `cursorEnabledFlow` | Shows/hides cursor without stopping gesture detection |

**Operating Modes:**

| Face Tracking | Cursor Display | Effect |
|---------------|----------------|--------|
| OFF | - | Fully stopped |
| ON | ON | Full functionality (cursor + gestures) |
| ON | OFF | **Gesture-only mode** - gestures work but cursor is hidden |

This allows users to use gesture controls (e.g., media playback, navigation) without displaying the cursor on screen.

**Key Files:**
- `service/OverlayService.kt`: `cursorEnabledFlow` static flow controls cursor visibility
- `ui/home/HomeScreen.kt`: Two-toggle UI
- `ui/home/HomeViewModel.kt`: `toggleCursor()` method

## MediaPipe Configuration

**See [MEDIAPIPE_OPTIMIZATION_GUIDE.md](./MEDIAPIPE_OPTIMIZATION_GUIDE.md) for comprehensive optimization documentation.**

### FaceLandmarkerConfig (`core/vision/MediaPipeFaceDetector.kt`)

Configuration class for MediaPipe Face Landmarker accuracy and performance tuning:

| Parameter | Default | Range | Description |
|-----------|---------|-------|-------------|
| `minDetectionConfidence` | 0.7 | 0.0~1.0 | Detection threshold (higher = stricter) |
| `minPresenceConfidence` | 0.7 | 0.0~1.0 | Face presence threshold |
| `minTrackingConfidence` | 0.7 | 0.0~1.0 | Tracking threshold |
| `useGpuDelegate` | false | - | Enable GPU acceleration |

Presets: `DEFAULT`, `HIGH_ACCURACY`, `LOW_LIGHT`

### MediaPipePreset (`domain/model/UserSettings.kt`)

User-selectable presets for MediaPipe configuration in settings UI:

| Preset | Detection | Presence | Tracking | Use Case |
|--------|-----------|----------|----------|----------|
| **DEFAULT** (預設) | 0.7 | 0.7 | 0.7 | Balanced for general use |
| **HIGH_ACCURACY** (高精準) | 0.8 | 0.8 | 0.8 | Reduce false positives |
| **LOW_LIGHT** (低光環境) | 0.5 | 0.5 | 0.5 | Accommodate poor lighting |
| **CUSTOM** (自訂) | User-defined | User-defined | User-defined | Manual tuning |

### AdaptiveThresholdManager (`core/vision/AdaptiveThresholdManager.kt`)

Automatically adjusts MediaPipe thresholds based on ambient lighting:

| Lighting Level | Brightness | Threshold Adjustment |
|----------------|------------|---------------------|
| **LOW** | < 60 | Thresholds × 0.75 (more permissive) |
| **NORMAL** | 60~180 | No adjustment |
| **HIGH** | > 180 | Thresholds × 1.10 (stricter) |

Key features:
- Samples image brightness every 30 frames
- Uses ITU-R BT.601 luminance formula
- Smooth transitions between lighting levels
- Only reinitializes MediaPipe when lighting level changes significantly

### BlendshapeFilterConfig (`core/gesture/BlendshapeFilter.kt`)

One Euro Filter for smoothing blendshape values to reduce jitter:

| Parameter | Default | Range | Description |
|-----------|---------|-------|-------------|
| `enabled` | true | - | Enable/disable smoothing |
| `minCutoff` | 1.0 | 0.5~2.0 | Lower = smoother but more lag |
| `beta` | 0.5 | 0.0~1.0 | Higher = more responsive to fast changes |
| `dCutoff` | 1.0 | - | Derivative cutoff frequency |

Presets: `DEFAULT`, `HIGH_SMOOTH`, `LOW_LATENCY`, `DISABLED`

## Key Files for Common Tasks

| Task | Files to Modify |
|------|-----------------|
| Change cursor appearance | `ui/overlay/CursorOverlay.kt` |
| Add new gesture | `core/gesture/GestureProcessor.kt`, `domain/model/FaceGesture.kt` |
| Modify sensitivity logic | `core/cursor/CursorController.kt` |
| Add new setting | `domain/model/UserSettings.kt`, `data/repository/SettingsRepository.kt` |
| Update calibration | `ui/calibration/CalibrationViewModel.kt` |
| Adjust directional sensitivity | `domain/model/CalibrationData.kt`, `ui/settings/SettingsScreen.kt` |
| Modify cursor offset | `domain/model/CalibrationData.kt`, `SettingsRepository.kt` |
| Modify response curve | `core/cursor/ResponseCurve.kt`, `domain/model/ResponseCurveConfig.kt` |
| Adjust response curve UI | `ui/settings/ResponseCurveSettingsSection.kt`, `SettingsViewModel.kt` |
| Modify target snapping | `core/cursor/TargetSnapper.kt`, `domain/model/SnappingConfig.kt` |
| Adjust snapping UI | `ui/settings/SnappingSettingsSection.kt`, `SettingsViewModel.kt` |
| Tune MediaPipe accuracy | `core/vision/MediaPipeFaceDetector.kt`, `FaceLandmarkerConfig` |
| Adjust blendshape smoothing | `core/gesture/BlendshapeFilter.kt`, `BlendshapeFilterConfig` |
| MediaPipe settings UI | `ui/settings/MediaPipeSettingsSection.kt`, `SettingsViewModel.kt` |
| Adaptive threshold tuning | `core/vision/AdaptiveThresholdManager.kt` |
| Add cursor control strategy | `core/cursor/strategy/`, `domain/model/CursorControlMode.kt`, `CursorController.kt` |
| Cursor control mode UI | `ui/settings/CursorControlModeSection.kt`, `SettingsViewModel.kt` |
