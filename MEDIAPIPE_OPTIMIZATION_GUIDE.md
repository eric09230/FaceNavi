# MediaPipe Face Landmarker 優化指南

> **版本**: 1.0
> **最後更新**: 2024-12-07
> **目標**: 提升 FaceNavi 臉部辨識精準度與穩定性

---

## 目錄

1. [研究摘要](#1-研究摘要)
2. [MediaPipe 配置參數](#2-mediapipe-配置參數)
3. [模型版本差異](#3-模型版本差異)
4. [硬體加速](#4-硬體加速)
5. [解析度與 FPS 最佳化](#5-解析度與-fps-最佳化)
6. [抖動問題與解決方案](#6-抖動問題與解決方案)
7. [Blendshapes 完整列表](#7-blendshapes-完整列表)
8. [環境因素影響](#8-環境因素影響)
9. [二次開發參考](#9-二次開發參考)
10. [參考資源](#10-參考資源)

---

## 1. 研究摘要

### 1.1 當前實作狀態

| 項目 | 目前配置 | 建議配置 |
|------|----------|----------|
| 模型 | `face_landmarker.task` | `face_landmarker.task` (V2) |
| 信心閾值 | 預設 0.5 | 0.7 ~ 0.9 |
| GPU 加速 | 未啟用 | 啟用 `Delegate.GPU` |
| 相機解析度 | 640×480 | 640×480 或 720p |
| FPS | 30 | 25-30 |
| Blendshapes 平滑 | 未實作 | 建議實作 OneEuroFilter |

### 1.2 關鍵發現

1. **信心閾值提高至 0.7-0.9 可減少假陽性**
2. **GPU Delegate 可提升 1.5x 效能** (需注意執行緒限制)
3. **FaceMeshV2 比 V1 精準度更高** (輸入解析度從 192×192 提升至 256×256)
4. **Blendshapes 抖動需要後處理平滑**，MediaPipe 內部無平滑選項
5. **numFaces=1 會自動啟用追蹤平滑**

---

## 2. MediaPipe 配置參數

### 2.1 FaceLandmarkerOptions 完整參數

| 參數 | 型別 | 預設值 | 範圍 | 說明 |
|------|------|--------|------|------|
| `runningMode` | Enum | IMAGE | IMAGE, VIDEO, LIVE_STREAM | 執行模式 |
| `numFaces` | Int | 1 | > 0 | 最大偵測臉數，設為 1 啟用平滑 |
| `minFaceDetectionConfidence` | Float | 0.5 | 0.0 ~ 1.0 | 臉部偵測信心閾值 |
| `minFacePresenceConfidence` | Float | 0.5 | 0.0 ~ 1.0 | 臉部存在信心閾值 |
| `minTrackingConfidence` | Float | 0.5 | 0.0 ~ 1.0 | 追蹤信心閾值 |
| `outputFaceBlendshapes` | Boolean | false | - | 輸出 52 種表情係數 |
| `outputFacialTransformationMatrixes` | Boolean | false | - | 輸出 4×4 變換矩陣 |

### 2.2 信心閾值調整策略

```
閾值越高 → 過濾越嚴格 → 假陽性越少 → 但可能漏偵測
閾值越低 → 偵測越敏感 → 覆蓋率高 → 但雜訊也多
```

**推薦配置**:
- 一般使用: 0.7
- 高精準需求: 0.8 ~ 0.9
- 低光環境: 0.5 ~ 0.6 (允許較低品質輸入)

### 2.3 Kotlin 完整配置範例

```kotlin
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker

val baseOptions = BaseOptions.builder()
    .setModelAssetPath("face_landmarker.task")
    .setDelegate(Delegate.GPU)  // GPU 加速
    .build()

val options = FaceLandmarker.FaceLandmarkerOptions.builder()
    .setBaseOptions(baseOptions)
    .setRunningMode(RunningMode.LIVE_STREAM)
    .setNumFaces(1)                              // 單臉啟用平滑
    .setMinFaceDetectionConfidence(0.7f)         // 偵測信心
    .setMinFacePresenceConfidence(0.7f)          // 存在信心
    .setMinTrackingConfidence(0.7f)              // 追蹤信心
    .setOutputFaceBlendshapes(true)              // 啟用表情係數
    .setOutputFacialTransformationMatrixes(true) // 啟用變換矩陣
    .setResultListener { result, inputImage ->
        // 處理結果
    }
    .setErrorListener { error ->
        // 處理錯誤
    }
    .build()

val faceLandmarker = FaceLandmarker.createFromOptions(context, options)
```

---

## 3. 模型版本差異

### 3.1 FaceMesh V1 vs V2 比較

| 特性 | FaceMeshV1 | FaceMeshV2 |
|------|------------|------------|
| 發布時間 | 原始版本 | 2023-03-24 (v0.9.2.1) |
| 輸入解析度 | 192×192×3 | 256×256×3 |
| 關鍵點數量 | 468 | 478 |
| 虹膜偵測 | 無 | 有 (LEFT_IRIS, RIGHT_IRIS) |
| Blendshapes | 無 | 52 種表情係數 |
| 精準度 | 基準 | 更高 |

### 3.2 模型下載

```bash
# V2 模型 (推薦，含 Blendshapes)
curl -O https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/latest/face_landmarker.task

# 放置位置
mv face_landmarker.task app/src/main/assets/
```

### 3.3 模型檔案說明

| 檔案 | 大小 | 說明 |
|------|------|------|
| `face_landmarker.task` | ~25MB | 完整模型，含偵測+關鍵點+Blendshapes |

---

## 4. 硬體加速

### 4.1 Delegate 選項

| Delegate | 說明 | 適用情境 |
|----------|------|----------|
| `Delegate.CPU` | 預設，使用 CPU | 相容性最高 |
| `Delegate.GPU` | 使用 GPU 加速 | 效能優先 |

### 4.2 GPU Delegate 注意事項

1. **執行緒限制**: GPU Delegate 必須在建立 FaceLandmarker 的同一執行緒使用
2. **初始化時間**: 首次載入較慢 (~30秒)，之後運行更快
3. **CPU↔GPU 傳輸**: 若影像在 CPU 讀取後傳到 GPU 處理，會有額外開銷
4. **相容性**: 部分舊裝置可能不支援

### 4.3 啟用 GPU 加速程式碼

```kotlin
val baseOptions = BaseOptions.builder()
    .setModelAssetPath("face_landmarker.task")
    .setDelegate(Delegate.GPU)
    .build()
```

### 4.4 效能比較 (參考值)

| 配置 | 處理時間/幀 | FPS |
|------|-------------|-----|
| CPU (預設) | ~106ms | ~9 |
| GPU | ~40-70ms | ~15-25 |

> 實際效能因裝置而異

---

## 5. 解析度與 FPS 最佳化

### 5.1 解析度建議

| 解析度 | 效能影響 | 精準度 | 建議情境 |
|--------|----------|--------|----------|
| 480×360 | 低負載 | 基本 | 省電模式 |
| 640×480 | 平衡 | 良好 | **推薦預設** |
| 720p (1280×720) | 較高負載 | 優秀 | 高精準需求 |
| 1080p | 高負載 | 最佳 | 非即時分析 |

### 5.2 FPS 建議

| FPS | CPU 負載 | 追蹤穩定性 | 建議情境 |
|-----|----------|------------|----------|
| 15 | 低 | 一般 | 省電 |
| 25-30 | 中 | 良好 | **推薦** |
| 60 | 高 | 最佳 | 高階裝置 |

### 5.3 臉部佔比建議

```
建議臉部佔畫面 20% ~ 50%
距離相機約 30 ~ 60 cm
```

### 5.4 CameraX 解析度設定

```kotlin
val imageAnalysis = ImageAnalysis.Builder()
    .setTargetResolution(Size(640, 480))  // 推薦
    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
    .build()
```

---

## 6. 抖動問題與解決方案

### 6.1 抖動來源

1. **模型輕量化**: 公開模型比 Google 內部版本更輕量
2. **Z 軸最不穩定**: 深度估計抖動最明顯
3. **靜態畫面也會抖**: 即使臉部不動，輸出仍有微幅變化

### 6.2 解決方案比較

| 方法 | 優點 | 缺點 | 推薦度 |
|------|------|------|--------|
| **One Euro Filter** | 自適應、低延遲 | 需調參 | ⭐⭐⭐⭐⭐ |
| Kalman Filter | 數學嚴謹 | 較複雜 | ⭐⭐⭐⭐ |
| 滑動視窗平均 | 簡單 | 有延遲 | ⭐⭐⭐ |
| 距離閾值過濾 | 簡單直接 | 可能丟失細節 | ⭐⭐⭐ |

### 6.3 One Euro Filter 參數說明

```kotlin
class OneEuroFilter(
    val minCutoff: Double = 1.0,  // 最小截止頻率，越低越平滑
    val beta: Double = 0.5,        // 速度係數，越高快速移動時越靈敏
    val dCutoff: Double = 1.0      // 導數截止頻率
)
```

**調參建議**:
- `minCutoff` 降低 → 更平滑，但延遲增加
- `beta` 提高 → 快速移動時更靈敏
- 一般使用: `minCutoff=1.0, beta=0.5`
- 高平滑需求: `minCutoff=0.5, beta=0.3`

### 6.4 Blendshapes 平滑實作

```kotlin
class BlendshapeFilter {
    private val filters = mutableMapOf<String, OneEuroFilter>()

    fun smooth(blendshapes: Map<String, Float>, timestamp: Double): Map<String, Float> {
        return blendshapes.mapValues { (name, value) ->
            val filter = filters.getOrPut(name) {
                OneEuroFilter(minCutoff = 1.0, beta = 0.5, dCutoff = 1.0)
            }
            filter.filter(value.toDouble(), timestamp).toFloat()
        }
    }

    fun reset() {
        filters.clear()
    }
}
```

### 6.5 變換矩陣平滑 (進階)

對 HeadPose 的 4×4 變換矩陣做平滑，比對 468 個關鍵點更高效：

```kotlin
class TransformationMatrixFilter {
    private val filters = Array(16) { OneEuroFilter(minCutoff = 1.0, beta = 0.5) }

    fun smooth(matrix: FloatArray, timestamp: Double): FloatArray {
        return FloatArray(16) { i ->
            filters[i].filter(matrix[i].toDouble(), timestamp).toFloat()
        }
    }
}
```

---

## 7. Blendshapes 完整列表

### 7.1 眼睛相關 (14 個)

| 名稱 | 說明 | 常用閾值 |
|------|------|----------|
| `eyeBlinkLeft` | 左眼眨眼 | 0.5 |
| `eyeBlinkRight` | 右眼眨眼 | 0.5 |
| `eyeLookDownLeft` | 左眼向下看 | 0.4 |
| `eyeLookDownRight` | 右眼向下看 | 0.4 |
| `eyeLookInLeft` | 左眼向內看 | 0.4 |
| `eyeLookInRight` | 右眼向內看 | 0.4 |
| `eyeLookOutLeft` | 左眼向外看 | 0.4 |
| `eyeLookOutRight` | 右眼向外看 | 0.4 |
| `eyeLookUpLeft` | 左眼向上看 | 0.4 |
| `eyeLookUpRight` | 右眼向上看 | 0.4 |
| `eyeSquintLeft` | 左眼瞇眼 | 0.5 |
| `eyeSquintRight` | 右眼瞇眼 | 0.5 |
| `eyeWideLeft` | 左眼睜大 | 0.5 |
| `eyeWideRight` | 右眼睜大 | 0.5 |

### 7.2 眉毛相關 (5 個)

| 名稱 | 說明 | 常用閾值 |
|------|------|----------|
| `browDownLeft` | 左眉下壓 | 0.4 |
| `browDownRight` | 右眉下壓 | 0.4 |
| `browInnerUp` | 眉心上揚 | 0.4 |
| `browOuterUpLeft` | 左眉外側上揚 | 0.4 |
| `browOuterUpRight` | 右眉外側上揚 | 0.4 |

### 7.3 嘴巴相關 (24 個)

| 名稱 | 說明 | 常用閾值 |
|------|------|----------|
| `jawForward` | 下巴前推 | 0.4 |
| `jawLeft` | 下巴左移 | 0.4 |
| `jawOpen` | 張嘴 | 0.5 |
| `jawRight` | 下巴右移 | 0.4 |
| `mouthClose` | 閉嘴 | 0.5 |
| `mouthDimpleLeft` | 左酒窩 | 0.4 |
| `mouthDimpleRight` | 右酒窩 | 0.4 |
| `mouthFrownLeft` | 左嘴角下垂 | 0.4 |
| `mouthFrownRight` | 右嘴角下垂 | 0.4 |
| `mouthFunnel` | 嘴巴漏斗狀 | 0.5 |
| `mouthLeft` | 嘴巴左移 | 0.4 |
| `mouthLowerDownLeft` | 左下唇下拉 | 0.4 |
| `mouthLowerDownRight` | 右下唇下拉 | 0.4 |
| `mouthPressLeft` | 左嘴角內壓 | 0.4 |
| `mouthPressRight` | 右嘴角內壓 | 0.4 |
| `mouthPucker` | 嘟嘴 | 0.5 |
| `mouthRight` | 嘴巴右移 | 0.4 |
| `mouthRollLower` | 下唇內捲 | 0.4 |
| `mouthRollUpper` | 上唇內捲 | 0.4 |
| `mouthShrugLower` | 下唇聳起 | 0.4 |
| `mouthShrugUpper` | 上唇聳起 | 0.4 |
| `mouthSmileLeft` | 左嘴角上揚 | 0.6 |
| `mouthSmileRight` | 右嘴角上揚 | 0.6 |
| `mouthStretchLeft` | 左嘴角拉伸 | 0.4 |
| `mouthStretchRight` | 右嘴角拉伸 | 0.4 |
| `mouthUpperUpLeft` | 左上唇上揚 | 0.4 |
| `mouthUpperUpRight` | 右上唇上揚 | 0.4 |

### 7.4 其他 (9 個)

| 名稱 | 說明 | 常用閾值 |
|------|------|----------|
| `cheekPuff` | 鼓腮 | 0.5 |
| `cheekSquintLeft` | 左臉頰擠壓 | 0.4 |
| `cheekSquintRight` | 右臉頰擠壓 | 0.4 |
| `noseSneerLeft` | 左鼻翼上揚 | 0.4 |
| `noseSneerRight` | 右鼻翼上揚 | 0.4 |
| `tongueOut` | 吐舌頭 | 0.5 |

---

## 8. 環境因素影響

### 8.1 光線條件

| 光線條件 | 影響 | 建議 |
|----------|------|------|
| 良好均勻光線 | 最佳精準度 | ✅ 推薦 |
| 背光 | 臉部偏暗，精準度下降 | ⚠️ 避免 |
| 側光 | 產生陰影，部分關鍵點不準 | ⚠️ 注意 |
| 低光/夜間 | 雜訊增加，閾值需調低 | ⚠️ 需調整參數 |

### 8.2 頭部姿態

| 姿態 | 影響 | 說明 |
|------|------|------|
| 正面 | 最佳 | 所有關鍵點可見 |
| 側轉 < 45° | 良好 | 大部分關鍵點可追蹤 |
| 側轉 > 60° | 較差 | 部分關鍵點被遮擋 |
| 極端俯仰 | 較差 | Blendshapes 精準度下降 |

### 8.3 遮擋物

| 遮擋物 | 影響 |
|--------|------|
| 眼鏡 | 輕微影響眼睛相關 Blendshapes |
| 太陽眼鏡 | 嚴重影響，可能偵測失敗 |
| 口罩 | 嚴重影響嘴巴相關 Blendshapes |
| 瀏海 | 可能影響眉毛偵測 |

---

## 9. 二次開發參考

### 9.1 新增偵測參數時

1. **在 `FaceLandmarkerOptions` 中加入新參數**
2. **在 Settings UI 加入調整介面**
3. **在 DataStore 中持久化儲存**

### 9.2 新增 Blendshape 手勢時

1. **在 `FaceGesture.kt` 加入新枚舉值**
2. **在 `GestureProcessor.kt` 加入偵測邏輯**
3. **使用對應的 Blendshape 名稱 (見上方列表)**

### 9.3 調整平滑參數時

修改 `OneEuroFilter` 的參數：
- 游標平滑: `core/cursor/OneEuroFilter.kt`
- Blendshape 平滑: (待新增)

### 9.4 關鍵檔案

| 檔案 | 職責 |
|------|------|
| `core/vision/MediaPipeFaceDetector.kt` | MediaPipe 配置與臉部偵測 |
| `core/cursor/OneEuroFilter.kt` | 平滑過濾器 |
| `core/gesture/GestureProcessor.kt` | Blendshape 手勢偵測 |
| `data/source/camera/CameraSourceImpl.kt` | 相機解析度與 FPS 控制 |

---

## 10. 參考資源

### 官方文檔

- [Face Landmarker Guide](https://ai.google.dev/edge/mediapipe/solutions/vision/face_landmarker)
- [Android Implementation Guide](https://ai.google.dev/edge/mediapipe/solutions/vision/face_landmarker/android)
- [MediaPipe Setup for Android](https://developers.google.com/mediapipe/solutions/setup_android)

### GitHub Issues (問題與解決方案)

- [#825 - How to reduce jittering of face landmarks](https://github.com/google/mediapipe/issues/825)
- [#4927 - How to smooth landmarks](https://github.com/google/mediapipe/issues/4927)
- [#3495 - More temporally stable face landmarks](https://github.com/google/mediapipe/issues/3495)
- [#5872 - Face Landmarker slow on Android](https://github.com/google-ai-edge/mediapipe/issues/5872)

### 技術文章

- [FaceMeshV2: Detecting Key Points with Blendshapes](https://medium.com/axinc-ai/facemeshv2-detecting-key-points-on-faces-in-real-time-with-blendshapes-6381dbf78756)
- [MediaPipe Blendshapes Recording and Filtering](https://medium.com/@samiratra95/mediapipe-blendshapes-recording-and-filtering-29bd6243924e)

### 濾波器實作

- [One Euro Filter (Python)](https://github.com/jaantollander/OneEuroFilter)
- [KalidoKit (Blendshape Solver)](https://github.com/yeemachine/kalidokit)

---

## 版本歷史

| 版本 | 日期 | 說明 |
|------|------|------|
| 1.0 | 2024-12-07 | 初版 |

---

**文件維護者**: FaceNavi Team
**最後更新**: 2024-12-07
