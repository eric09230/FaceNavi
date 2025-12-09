# 專案名稱：FaceNavi - 技術架構設計書 (v2.0)

**版本：** 2.0
**目標：** 構建一個高解耦、安全且可擴充的 Android 臉部游標控制系統。
**核心原則：** 安全優先 (Safety First)、邏輯解耦 (Decoupling)、響應迅速 (Low Latency)。

------



## 1. 技術棧選型 (Tech Stack)



















| 類別         | 技術/工具                    | 選擇理由                                                     |
| ------------ | ---------------------------- | ------------------------------------------------------------ |
| **程式語言** | Kotlin                       | Android 首選，利用 **Coroutines & Flow** 處理高頻影像流與非同步任務。 |
| **視覺核心** | Google MediaPipe (Face Mesh) | 輕量、精準，支援 468 點特徵 + 52 種 Blendshapes (表情係數)。 |
| **系統權限** | AccessibilityService API     | 實現全域點擊 (Touch Injection) 與手勢模擬的唯一官方途徑。    |
| **UI 繪製**  | WindowManager                | 用於繪製全域懸浮游標 (Overlay) 與回饋動畫。                  |
| **數據儲存** | **Jetpack DataStore**        | 取代 SharedPrefs，提供類型安全且非同步的配置讀寫 (適合靈敏度等高頻讀取)。 |
| **架構模式** | MVVM + Clean Architecture    | 邏輯與 UI 分離，方便單元測試。                               |
| **依賴注入** | Hilt (Optional)              | 管理單例 (如 CameraSource, ConfigRepo)，降低模組間耦合。     |

------



## 2. 系統架構圖 (System Architecture)

引入 **狀態機 (State Machine)** 以管理服務生命週期與錯誤狀態。

codeMermaid



```
graph TD
    %% 輸入層
    Cam[Camera Input (CameraX)] -->|ImageProxy| Vision[Face Detection Engine]
    Hardware[Volume Keys / Sensors] -->|Safety Signal| StateManager
    
    %% 邏輯層 (Core Logic)
    subgraph Core Logic
        Vision -->|Raw Landmarks| StateManager{State Machine}
        
        StateManager -->|Active State| Processor[Gesture & Cursor Processor]
        StateManager -->|Paused/Error| Idle[Idle Handler]
        
        Processor -->|Cursor X,Y| Smooth[Smoothing Filter]
        Processor -->|Gesture Type| Action[Action Resolver]
    end
    
    %% 輸出層 (Actuation & UI)
    subgraph Output Layer
        Smooth -->|Draw| Overlay[Overlay Service (UI)]
        Action -->|Events| Overlay
        Action -->|Dispatch| Access[AccessibilityService]
    end
```

------



## 3. 核心模組詳細設計

### 3.1. 視覺感知模組 (Vision Module)

- 
- **輸入：** CameraX ImageAnalysis (解析度建議鎖定 640x480 以平衡效能與發熱)。
- **職責：** 純粹的數據提取，不含業務邏輯。
- **輸出 (FaceData)：**
  - 
  - landmarks: 臉部特徵點列表。
  - transformMatrix: 臉部旋轉矩陣 (Pitch, Yaw, Roll)。
  - blendshapes: 表情係數 Map (e.g., eye_blink_left: 0.8).

### 3.2. 游標控制模組 (Cursor Controller) [修訂重點]

負責處理最複雜的「座標轉換」問題。

#### 3.2.1. 座標系統映射與校正

相機座標是標準化的 (0.0 - 1.0)，且受手機旋轉影響，必須經過轉換：

1. 

2. **旋轉補償：** 根據 Display.rotation (0°, 90°, 270°) 旋轉相機的 X/Y 軸，確保使用者頭往上抬時，游標是往螢幕上方移動。

3. **長寬比適配 (Aspect Ratio Fit)：** 相機通常是 4:3，螢幕是 20:9。需實作 Crop-Mapping，裁切掉相機影像邊緣無效區域，避免 X 軸與 Y 軸移動速度體感不一致。

4. **增益公式 (Gain Function)：**

   ```
   ScreenX=(HeadYaw×SensitivityX×ScreenWidth)+OffsetXScreenX=(HeadYaw×SensitivityX×ScreenWidth)+OffsetX
   ```

   

#### 3.2.2. 平滑演算法

- 
- 採用 **One Euro Filter**。它在低速移動時提供高過濾 (抗抖動)，高速移動時降低過濾 (低延遲)。

### 3.3. 手勢與互動模組 (Interaction Processor) [修訂重點]

新增 **「停留點擊 (Dwell Click)」** 邏輯，這是無障礙操作的標配。

- 
- **觸發器 (Triggers)：**
  1. 
  2. **瞬時表情：** 眨眼、張嘴 (透過閾值判斷)。
  3. **停留計時 (Dwell Timer)：**
     - 
     - 邏輯：若游標在 Range(r) 範圍內停留超過 Time(t) 毫秒。
     - 狀態流：MOVING -> HOVERING (開始倒數) -> CLICKED。
     - 防抖：若在倒數期間移動超過 r，重置計時器。

### 3.4. 執行與無障礙服務 (Action Service)

- 
- 繼承 AccessibilityService。
- **關鍵方法：** dispatchGesture() 用於模擬點擊、滑動。
- **手勢構建：** 使用 Path 繪製滑動路徑，對於長按需設定 StrokeDescription 的 duration。

### 3.5. 安全防護與緊急機制 (Safety & Failsafe) [新增章節]

**這是確保 App 不會變成「流氓軟體」的關鍵。**

1. 
2. **物理按鍵逃生 (Physical Kill Switch)：**
   - 
   - 監聽硬體音量鍵 (Volume Up + Down 長按 3 秒)。
   - 動作：強制停止游標更新，並關閉 Overlay，釋放相機。
3. **電話與鎖屏攔截：**
   - 
   - 監聽 TelephonyManager 狀態與 Intent.ACTION_SCREEN_OFF。
   - 動作：當電話響起或螢幕關閉，自動進入 PAUSED 狀態，避免誤觸掛斷或亂撥號。
4. **相機資源搶佔 (Preemption)：**
   - 
   - 使用 CameraX 的 CameraState 觀察者。若相機被其他 App (如系統相機) 搶走，自動暫停服務並顯示通知，而非崩潰。

### 3.6. 服務生命週期與保活

- 
- **前台服務 (Foreground Service)：** 必須綁定 Notification，防止系統殺後台。
- **通知欄控制：** 通知欄需包含 [暫停/恢復] 與 [關閉] 按鈕，提供系統外的控制手段。

------



## 4. 數據接口定義

### A. 動作定義 (Action Enum)

codeKotlin



```
enum class SystemAction {
    CLICK,           // 單擊
    LONG_PRESS,      // 長按
    SCROLL_DOWN, SCROLL_UP,
    HOME, BACK, RECENTS,
    PAUSE_CURSOR,    // 暫停跟隨
    RESET_CENTER,    // 重置中心點
    NONE
}
```

### B. 設定檔模型 (Profile) - 使用 DataStore

codeKotlin



```
data class UserProfile(
    val sensitivity: SensitivityConfig,
    val gestures: Map<FaceGesture, SystemAction>,
    val dwellConfig: DwellConfig // 新增停留設定
)

data class DwellConfig(
    val enabled: Boolean = true,
    val timeMillis: Long = 1000L, // 停留多久觸發
    val radiusDp: Int = 20        // 容許移動半徑
)
```

### C. 狀態監聽接口 (State Listener)

codeKotlin



```
interface SystemStateListener {
    fun onStateChanged(state: NavState) // RUNNING, PAUSED, CALIBRATING, ERROR
    fun onSafetyTriggered(reason: String) // 緊急停止觸發時
}
```

------



## 5. UI/UX 互動層設計

### 5.1. 懸浮游標 (Overlay)

- 
- **視覺狀態：**
  - 
  - **移動中：** 半透明白色圓點。
  - **停留倒數 (Hovering)：** 圓點周圍出現 **圓形進度條 (Circular Progress)**，顏色從白漸變至綠。
  - **點擊觸發：** 圓點瞬間縮小並擴散波紋 (Ripple Effect)。
  - **暫停/鎖定：** 紅色禁止符號或灰色。

### 5.2. 校正引導 (Wizard)

1. 
2. **坐姿檢測：** 顯示相機預覽，框出臉部位置，確保光線充足且臉部居中。
3. **死區 (Resting Zone) 設定：** 讓使用者保持不動 3 秒，系統計算其頭部自然的微幅抖動範圍，自動設定 Anti-Jitter Threshold。

------



## 6. 測試與模擬策略 (Testing Strategy) [新增章節]

由於依賴相機，單元測試極難進行，建議採用 **Fake Component** 策略：

1. 
2. **抽象化相機來源 (ICameraSource)：**
   - 
   - RealCameraSource: 封裝 CameraX。
   - FakeCameraSource: 讀取本地 JSON 檔案或預錄的影片流。
3. **模擬數據流 (Mock Data Stream)：**
   - 
   - 錄製一段「點頭、眨眼」的數據序列 (List of FaceData)。
   - 在 Unit Test 中注入此序列，驗證 CursorController 輸出的座標是否符合預期，以及 GestureProcessor 是否正確觸發 CLICK 事件。
4. **邊界測試 (Edge Case)：**
   - 
   - 測試輸入座標為 NaN 或 Infinity 時系統是否崩潰。
   - 測試游標移動到螢幕座標 (-100, -100) 時，AccessibilityService 是否能處理異常。

------



## 7. 效能與優化 (Optimization)

1. 
2. **熱節流 (Thermal Throttling) 管理：** 持續開啟相機與 ML 推論會導致手機發熱。
   - 
   - **策略：** 監測電池溫度，過熱時自動降低 FPS (30 -> 15) 或提示休息。
3. **非同步管線：**
   - 
   - CameraX -> Analysis (Worker Thread) -> Coordinate Calc (Computation Thread) -> UI Update (Main Thread)。
   - 使用 Kotlin Channel 或 SharedFlow 處理背壓 (Backpressure)，若 UI 繪製來不及，直接丟棄舊的影像幀 (Drop frames)。

------



## 8. 開發路線圖 (Roadmap)

1. 
2. **Phase 1 (MVP):** 完成 CameraX 接入、MediaPipe 臉部偵測、Overlay 繪製、Accessibility 點擊。
3. **Phase 2 (Control):** 實作平滑演算法、座標校正、停留點擊 (Dwell Click)。
4. **Phase 3 (Robustness):** 加入安全逃生機制、服務保活、DataStore 設定儲存。
5. **Phase 4 (UX):** 校正引導頁面、手勢自定義 UI。

------



## 9. 測試與部署指南 (Testing & Deployment)

### 9.1. 開發環境設定

#### 必要工具
- **Android Studio**: Hedgehog (2023.1.1) 或更新版本
- **JDK**: 11+ (建議使用 Android Studio 內建 JBR)
- **Gradle**: 8.13+
- **測試裝置**: Android 8.0 (API 26)+ 實體裝置

#### 專案初始化
```bash
# 1. 克隆專案
git clone <repository-url>
cd FaceNavi

# 2. 下載 MediaPipe 模型
curl -O https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/latest/face_landmarker.task
mv face_landmarker.task app/src/main/assets/

# 3. 設定 JAVA_HOME (Windows)
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"

# 4. 編譯專案
./gradlew build
```

### 9.2. 單元測試策略

由於高度依賴硬體 (相機)，建議採用 **Fake Component** 模式：

#### 測試架構
```
[Unit Tests]
    ↓
[Fake Camera Source] → 預錄的 FaceData JSON
    ↓
[Real Business Logic] → CursorController, GestureProcessor
    ↓
[Assertions] → 驗證輸出座標與手勢
```

#### 範例測試案例

```kotlin
class CursorControllerTest {
    private lateinit var fakeDataSource: FakeFaceDataSource
    private lateinit var cursorController: CursorController

    @Before
    fun setup() {
        fakeDataSource = FakeFaceDataSource("test_data.json")
        cursorController = CursorController(context)
    }

    @Test
    fun `test head yaw maps to X axis correctly`() {
        // Given: 頭部向右轉 30 度
        val faceData = FaceData(
            headPose = HeadPose(pitch = 0f, yaw = 0.5f, roll = 0f),
            landmarks = emptyList(),
            blendshapes = emptyMap()
        )

        // When: 處理數據
        cursorController.processFaceData(faceData)
        val position = cursorController.cursorPosition.value

        // Then: X 座標應增加
        assertTrue(position.x > screenWidth / 2)
    }

    @Test
    fun `test blink gesture triggers click`() {
        // Given: 眨眼 blendshape 超過閾值
        val faceData = FaceData(
            blendshapes = mapOf(
                "eyeBlinkLeft" to 0.9f,
                "eyeBlinkRight" to 0.9f
            )
        )

        // When: 處理手勢
        gestureProcessor.processGesture(faceData)

        // Then: 應觸發點擊事件
        assertEquals(FaceGesture.BLINK_BOTH, gestureProcessor.gestureFlow.value)
    }
}
```

### 9.3. 整合測試

#### 使用 Espresso 測試 UI 流程

```kotlin
@Test
fun testPermissionFlow() {
    // 1. 啟動 App
    activityRule.launchActivity(null)

    // 2. 點擊相機權限授權
    onView(withText("授權")).perform(click())

    // 3. 授予權限 (需要 UiAutomator)
    val allowButton = device.findObject(UiSelector().text("允許"))
    allowButton.click()

    // 4. 驗證權限卡片變綠
    onView(withText("相機權限"))
        .check(matches(hasBackgroundColor(Color.Green)))
}
```

### 9.4. 效能測試

#### FPS 監控
```kotlin
class PerformanceMonitor {
    private var frameCount = 0
    private var lastTimestamp = 0L

    fun onFrameProcessed() {
        frameCount++
        val now = System.currentTimeMillis()
        if (now - lastTimestamp >= 1000) {
            Log.d("FPS", "Current FPS: $frameCount")
            frameCount = 0
            lastTimestamp = now
        }
    }
}
```

#### 記憶體洩漏檢測
使用 LeakCanary：
```gradle
debugImplementation 'com.squareup.leakcanary:leakcanary-android:2.12'
```

### 9.5. 部署檢查清單

#### 發布前必做檢查
- [ ] 所有單元測試通過
- [ ] 手動測試所有手勢 (眨眼、張嘴)
- [ ] 測試權限授予/撤銷流程
- [ ] 測試前後台切換 (相機資源釋放)
- [ ] 測試電話來電時的暫停機制
- [ ] 檢查 Logcat 無 Exception 或 ANR
- [ ] 驗證 APK 簽名正確

#### 混淆規則 (ProGuard/R8)

```proguard
# MediaPipe
-keep class com.google.mediapipe.** { *; }

# Hilt
-keep class dagger.hilt.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
```

#### 發布版本配置

```kotlin
// build.gradle.kts
android {
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

### 9.6. 持續整合 (CI/CD)

#### GitHub Actions 範例

```yaml
name: Android CI

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3

      - name: Set up JDK 11
        uses: actions/setup-java@v3
        with:
          java-version: '11'

      - name: Download MediaPipe Model
        run: |
          curl -O https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/latest/face_landmarker.task
          mkdir -p app/src/main/assets
          mv face_landmarker.task app/src/main/assets/

      - name: Build with Gradle
        run: ./gradlew build

      - name: Run Tests
        run: ./gradlew test

      - name: Upload APK
        uses: actions/upload-artifact@v3
        with:
          name: app-debug
          path: app/build/outputs/apk/debug/app-debug.apk
```

### 9.7. 使用者測試指南

#### Beta 測試計畫
1. **招募對象**:
   - 肢體障礙使用者 (主要受眾)
   - 科技愛好者 (早期採用者)

2. **測試重點**:
   - 校正流程是否直覺
   - 靈敏度預設值是否合理
   - 手勢識別準確率
   - 長時間使用疲勞度

3. **回饋收集**:
   - Google Form 問卷
   - In-App 回饋按鈕
   - 使用 Firebase Crashlytics 追蹤崩潰

------

## 10. 已實作功能總結 (Implementation Status)

### ✓ Phase 1 MVP - 已完成
- 完整的權限管理 UI (相機、懸浮視窗、無障礙)
- MediaPipe 臉部偵測整合
- 頭部姿態 → 游標座標映射
- One Euro Filter 平滑演算法
- 眨眼/張嘴手勢識別
- 全域點擊 (AccessibilityService)
- 懸浮游標繪製 (OverlayService)
- Hilt 依賴注入架構

### ✓ Phase 2 Control - 已完成
- **停留點擊 (Dwell Click)** - 游標停留觸發點擊
- **校正精靈 (Calibration Wizard)** - 手動 5 點校準 + 自動 20 秒校準
- **設定持久化 (DataStore)** - 儲存所有參數

### ✓ 游標控制優化 (2024-12 新增)

#### 非對稱映射 (Asymmetric Mapping)
人類頭部活動範圍不對稱（抬頭 ~25-30°，低頭 ~45-50°），系統採用非對稱映射處理。

#### 方向獨立靈敏度 (Directional Sensitivity)
| 參數 | 預設值 | 說明 |
|------|--------|------|
| `sensitivityUp` | 1.4x | 往上靈敏度（較高，因抬頭範圍有限）|
| `sensitivityDown` | 1.0x | 往下靈敏度 |
| `sensitivityLeft` | 1.0x | 往左靈敏度 |
| `sensitivityRight` | 1.0x | 往右靈敏度 |

#### 偏移補正 (Offset Correction)
| 參數 | 範圍 | 說明 |
|------|------|------|
| `offsetX` | -30% ~ +30% | 水平偏移（正值 = 游標往右移）|
| `offsetY` | -30% ~ +30% | 垂直偏移（正值 = 游標往下移）|

#### 死區過濾 (Dead Zone)
過濾 MediaPipe 的微小抖動噪音，頭部移動量小於 ~0.46° 時視為靜止，游標不會跟著抖動。

#### 校準時隱藏游標
進入校準畫面時自動隱藏游標，避免使用者本能地想移動游標對準校準點。離開校準畫面後自動恢復。

#### 重新定位按鈕
將當前頭部位置設為新的中心點，同時重置濾波器。適用於：
- 換了坐姿後游標中心跑掉
- 游標因某些原因卡住或延遲

#### 校準完成自動重置
校準資料更新時，系統自動偵測中心點是否改變，若改變則自動重置濾波器，避免游標卡住。

### ⚠️ 已知問題
- 權限 UI 更新延遲 (已修復 2024-12-04)
- MediaPipe API 相容性問題 (已修復 2024-12-04)
- 校準完成後游標卡住 (已修復 2024-12-06)

### 🔜 待實作
- **熱管理 (Thermal Throttling)** - 防止長時間使用過熱

------

**補充說明：**
這份文檔現在涵蓋了從底層數據流到上層使用者安全的各個面向。開發時請務必優先實作 **3.5 安全機制**，這是在開發無障礙服務時最容易造成「手機無法操作」風險的環節。

**文檔版本**: v2.2 (新增游標控制優化功能)
**最後更新**: 2024-12-06