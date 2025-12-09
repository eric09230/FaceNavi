# FaceNavi 手勢映射系統 - 詳細實作計畫

## 目標
建立一個靈活、強大的手勢映射系統，讓使用者可以：
1. 自由配對「表情 → 操作」
2. 支援組合動作（一個表情觸發多個操作）
3. 自動偵測情境模式（影片、社群、一般）

---

## 架構設計

### 資料模型

```
┌─────────────────────────────────────────────────────────────┐
│                    GestureMapping                           │
├─────────────────────────────────────────────────────────────┤
│  id: UUID                                                   │
│  gesture: FaceGesture (表情)                                │
│  actions: List<SystemAction> (操作列表，支援組合)           │
│  mode: ContextMode? (適用模式，null=全域)                   │
│  enabled: Boolean                                           │
│  priority: Int (同模式下的優先順序)                         │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│                    ContextMode                              │
├─────────────────────────────────────────────────────────────┤
│  GENERAL      - 一般模式 (預設)                             │
│  VIDEO        - 影片模式 (YouTube, Netflix 等)              │
│  SOCIAL       - 社群模式 (IG, FB, TikTok 等)                │
│  BROWSER      - 瀏覽器模式                                  │
│  READING      - 閱讀模式 (電子書、文章)                     │
│  CUSTOM_1~3   - 使用者自訂模式                              │
└─────────────────────────────────────────────────────────────┘
```

---

## 第一階段：擴展表情偵測系統

### 1.1 擴展 FaceGesture 枚舉

**檔案：** `domain/model/FaceGesture.kt`

```kotlin
enum class FaceGesture(
    val displayName: String,      // 顯示名稱
    val description: String,      // 描述
    val iconResId: Int?,          // 圖示
    val requiredBlendshapes: List<String>  // 需要的 blendshapes
) {
    // 眼睛相關
    BLINK_LEFT("左眼眨眼", "只眨左眼", ...),
    BLINK_RIGHT("右眼眨眼", "只眨右眼", ...),
    BLINK_BOTH("雙眼眨眼", "同時眨雙眼", ...),
    EYE_WIDE("睜大眼睛", "雙眼睜大", ...),
    EYE_SQUINT("瞇眼", "雙眼瞇起", ...),

    // 眉毛相關
    EYEBROW_RAISE("挑眉", "眉毛上揚", ...),
    EYEBROW_FROWN("皺眉", "眉毛下壓", ...),

    // 嘴巴相關
    MOUTH_OPEN("張嘴", "嘴巴張開", ...),
    MOUTH_SMILE("微笑", "嘴角上揚", ...),
    MOUTH_FROWN("皺嘴", "嘴角下垂", ...),
    MOUTH_PUCKER("嘟嘴", "嘴巴嘟起", ...),
    MOUTH_LEFT("嘴巴往左", "嘴巴移向左邊", ...),
    MOUTH_RIGHT("嘴巴往右", "嘴巴移向右邊", ...),

    // 臉頰相關
    CHEEK_PUFF("鼓腮", "臉頰鼓起", ...),

    // 鼻子相關
    NOSE_SNEER("皺鼻", "鼻子皺起", ...),

    // 組合手勢
    WINK_LEFT("左眼眨+微笑", "眨左眼同時微笑", ...),
    WINK_RIGHT("右眼眨+微笑", "眨右眼同時微笑", ...),

    // 特殊
    DWELL("停留", "游標停留觸發", ...),
    NONE("無", "無手勢", ...)
}
```

### 1.2 重構 GestureProcessor

**檔案：** `core/gesture/GestureProcessor.kt`

```kotlin
@Singleton
class GestureProcessor @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    // 可配置的閾值
    data class GestureThresholds(
        val blinkThreshold: Float = 0.5f,
        val mouthOpenThreshold: Float = 0.5f,
        val smileThreshold: Float = 0.6f,
        val eyebrowThreshold: Float = 0.4f,
        val cheekPuffThreshold: Float = 0.5f,
        val mouthSideThreshold: Float = 0.4f
    )

    // 防抖動：避免同一手勢連續觸發
    private val gestureCooldowns = mutableMapOf<FaceGesture, Long>()
    private val cooldownDuration = 500L // 500ms 冷卻時間

    fun processGesture(faceData: FaceData): List<FaceGesture> {
        // 返回所有偵測到的手勢（可能同時有多個）
    }
}
```

---

## 第二階段：擴展系統操作

### 2.1 擴展 SystemAction 枚舉

**檔案：** `domain/model/SystemAction.kt`

```kotlin
enum class SystemAction(
    val displayName: String,
    val description: String,
    val category: ActionCategory
) {
    // 基本操作
    CLICK("單擊", "在游標位置點擊", ActionCategory.BASIC),
    DOUBLE_CLICK("雙擊", "在游標位置雙擊", ActionCategory.BASIC),
    LONG_PRESS("長按", "在游標位置長按", ActionCategory.BASIC),

    // 滾動操作
    SCROLL_UP("向上滾動", "頁面向上滾動", ActionCategory.SCROLL),
    SCROLL_DOWN("向下滾動", "頁面向下滾動", ActionCategory.SCROLL),
    SCROLL_LEFT("向左滾動", "頁面向左滾動", ActionCategory.SCROLL),
    SCROLL_RIGHT("向右滾動", "頁面向右滾動", ActionCategory.SCROLL),
    PAGE_UP("上一頁", "快速向上翻頁", ActionCategory.SCROLL),
    PAGE_DOWN("下一頁", "快速向下翻頁", ActionCategory.SCROLL),

    // 導航操作
    HOME("主畫面", "返回主畫面", ActionCategory.NAVIGATION),
    BACK("返回", "返回上一頁", ActionCategory.NAVIGATION),
    RECENTS("最近應用", "開啟最近應用", ActionCategory.NAVIGATION),
    NOTIFICATIONS("通知面板", "下拉通知面板", ActionCategory.NAVIGATION),
    QUICK_SETTINGS("快速設定", "開啟快速設定", ActionCategory.NAVIGATION),

    // 媒體控制
    MEDIA_PLAY_PAUSE("播放/暫停", "切換播放狀態", ActionCategory.MEDIA),
    MEDIA_NEXT("下一首/下一個", "下一首歌或下一個影片", ActionCategory.MEDIA),
    MEDIA_PREVIOUS("上一首/上一個", "上一首歌或上一個影片", ActionCategory.MEDIA),
    MEDIA_FAST_FORWARD("快進", "快進 10 秒", ActionCategory.MEDIA),
    MEDIA_REWIND("快退", "快退 10 秒", ActionCategory.MEDIA),
    VOLUME_UP("音量增加", "增加音量", ActionCategory.MEDIA),
    VOLUME_DOWN("音量減少", "減少音量", ActionCategory.MEDIA),
    MUTE("靜音", "切換靜音", ActionCategory.MEDIA),

    // 游標控制
    PAUSE_CURSOR("暫停游標", "暫時停止游標追蹤", ActionCategory.CURSOR),
    RESET_CENTER("重置中心", "重新校正中心點", ActionCategory.CURSOR),
    TOGGLE_CURSOR("切換游標", "顯示/隱藏游標", ActionCategory.CURSOR),

    // 系統操作
    SCREENSHOT("螢幕截圖", "擷取螢幕畫面", ActionCategory.SYSTEM),
    LOCK_SCREEN("鎖定螢幕", "鎖定裝置", ActionCategory.SYSTEM),
    POWER_DIALOG("電源選單", "開啟電源選單", ActionCategory.SYSTEM),

    // 無操作
    NONE("無動作", "不執行任何操作", ActionCategory.NONE)
}

enum class ActionCategory(val displayName: String) {
    BASIC("基本操作"),
    SCROLL("滾動操作"),
    NAVIGATION("導航操作"),
    MEDIA("媒體控制"),
    CURSOR("游標控制"),
    SYSTEM("系統操作"),
    NONE("無")
}
```

### 2.2 擴展 AccessibilityService

**檔案：** `service/FaceNaviAccessibilityService.kt`

需要實作新的系統操作：
- 媒體控制鍵 (透過 MediaSession API)
- 音量控制 (透過 AudioManager)
- 通知面板 (透過 AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
- 螢幕截圖 (透過 AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)

---

## 第三階段：情境模式自動偵測

### 3.1 ContextDetector 類別

**檔案：** `core/context/ContextDetector.kt`

```kotlin
@Singleton
class ContextDetector @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _currentMode = MutableStateFlow(ContextMode.GENERAL)
    val currentMode: StateFlow<ContextMode> = _currentMode

    // 應用程式包名對應模式
    private val appModeMapping = mapOf(
        // 影片模式
        "com.google.android.youtube" to ContextMode.VIDEO,
        "com.netflix.mediaclient" to ContextMode.VIDEO,
        "tv.danmaku.bili" to ContextMode.VIDEO,
        "com.disney.disneyplus" to ContextMode.VIDEO,

        // 社群模式
        "com.instagram.android" to ContextMode.SOCIAL,
        "com.facebook.katana" to ContextMode.SOCIAL,
        "com.zhiliaoapp.musically" to ContextMode.SOCIAL, // TikTok
        "com.twitter.android" to ContextMode.SOCIAL,

        // 瀏覽器模式
        "com.android.chrome" to ContextMode.BROWSER,
        "org.mozilla.firefox" to ContextMode.BROWSER,

        // 閱讀模式
        "com.amazon.kindle" to ContextMode.READING,
        "com.google.android.apps.books" to ContextMode.READING
    )

    // 透過 AccessibilityService 監聽當前 app
    fun onAppChanged(packageName: String) {
        val mode = appModeMapping[packageName] ?: ContextMode.GENERAL
        _currentMode.value = mode
    }

    // 允許使用者自訂 app 對應
    suspend fun setAppMode(packageName: String, mode: ContextMode)
}
```

### 3.2 在 AccessibilityService 中監聽 App 切換

```kotlin
override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    when (event?.eventType) {
        AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
            event.packageName?.toString()?.let { pkg ->
                contextDetector.onAppChanged(pkg)
            }
        }
    }
}
```

---

## 第四階段：手勢映射資料持久化

### 4.1 資料模型

**檔案：** `domain/model/GestureMapping.kt`

```kotlin
@Entity(tableName = "gesture_mappings")
data class GestureMapping(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val gesture: FaceGesture,
    val actions: List<SystemAction>,  // 支援組合動作
    val mode: ContextMode?,           // null = 全域適用
    val enabled: Boolean = true,
    val priority: Int = 0,            // 同模式下的優先順序
    val delayBetweenActions: Long = 100L  // 組合動作間的延遲 (ms)
)
```

### 4.2 Repository

**檔案：** `data/repository/GestureMappingRepository.kt`

```kotlin
@Singleton
class GestureMappingRepository @Inject constructor(
    private val gestureMappingDao: GestureMappingDao,
    private val dataStore: DataStore<Preferences>
) {
    // 取得特定模式的映射
    fun getMappingsForMode(mode: ContextMode): Flow<List<GestureMapping>>

    // 取得全域映射
    fun getGlobalMappings(): Flow<List<GestureMapping>>

    // 新增/更新映射
    suspend fun saveMapping(mapping: GestureMapping)

    // 刪除映射
    suspend fun deleteMapping(id: String)

    // 重置為預設
    suspend fun resetToDefaults()

    // 匯出/匯入設定
    suspend fun exportMappings(): String  // JSON
    suspend fun importMappings(json: String)
}
```

### 4.3 預設映射

```kotlin
object DefaultMappings {
    val GENERAL = listOf(
        GestureMapping(gesture = BLINK_BOTH, actions = listOf(CLICK), mode = null),
        GestureMapping(gesture = BLINK_LEFT, actions = listOf(BACK), mode = null),
        GestureMapping(gesture = MOUTH_OPEN, actions = listOf(LONG_PRESS), mode = null),
        GestureMapping(gesture = EYEBROW_RAISE, actions = listOf(HOME), mode = null)
    )

    val VIDEO = listOf(
        GestureMapping(gesture = CHEEK_PUFF, actions = listOf(MEDIA_PLAY_PAUSE), mode = VIDEO),
        GestureMapping(gesture = MOUTH_LEFT, actions = listOf(MEDIA_REWIND), mode = VIDEO),
        GestureMapping(gesture = MOUTH_RIGHT, actions = listOf(MEDIA_FAST_FORWARD), mode = VIDEO),
        GestureMapping(gesture = BLINK_BOTH, actions = listOf(CLICK), mode = VIDEO)
    )

    val SOCIAL = listOf(
        GestureMapping(gesture = BLINK_RIGHT, actions = listOf(SCROLL_RIGHT), mode = SOCIAL), // 下一則
        GestureMapping(gesture = BLINK_LEFT, actions = listOf(SCROLL_LEFT), mode = SOCIAL),   // 上一則
        GestureMapping(gesture = MOUTH_SMILE, actions = listOf(DOUBLE_CLICK), mode = SOCIAL), // 按讚
        GestureMapping(gesture = BLINK_BOTH, actions = listOf(CLICK), mode = SOCIAL)
    )
}
```

---

## 第五階段：設定 UI

### 5.1 手勢映射設定畫面

**檔案：** `ui/settings/GestureMappingScreen.kt`

```
┌─────────────────────────────────────────────────────────────┐
│  ← 手勢映射設定                                    [重置]   │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  目前模式: [🎬 影片模式] (自動偵測)                         │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ 📱 一般模式                                    [▼]  │   │
│  ├─────────────────────────────────────────────────────┤   │
│  │                                                     │   │
│  │  👁️ 雙眼眨眼    ──────►    單擊           [✓] [🗑] │   │
│  │                                                     │   │
│  │  👁️ 左眼眨眼    ──────►    返回           [✓] [🗑] │   │
│  │                                                     │   │
│  │  👄 張嘴        ──────►    長按           [✓] [🗑] │   │
│  │                                                     │   │
│  │                    [+ 新增映射]                     │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ 🎬 影片模式                                    [▼]  │   │
│  ├─────────────────────────────────────────────────────┤   │
│  │                                                     │   │
│  │  🫤 鼓腮        ──────►    播放/暫停       [✓] [🗑] │   │
│  │                                                     │   │
│  │  👄 嘴巴往左    ──────►    快退           [✓] [🗑] │   │
│  │                                                     │   │
│  │  👄 嘴巴往右    ──────►    快進           [✓] [🗑] │   │
│  │                                                     │   │
│  │                    [+ 新增映射]                     │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ 📱 社群模式                                    [▼]  │   │
│  ├─────────────────────────────────────────────────────┤   │
│  │  ...                                                │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

### 5.2 新增/編輯映射 Dialog

```
┌─────────────────────────────────────────────────────────────┐
│  新增手勢映射                                               │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  選擇表情:                                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  👁️ 雙眼眨眼                                    ▼   │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  觸發動作:                                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  1. 單擊                                    [🗑]    │   │
│  │  2. 等待 100ms                              [🗑]    │   │
│  │  3. 向下滾動                                [🗑]    │   │
│  │                                                     │   │
│  │  [+ 新增動作]                                       │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  適用模式:                                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  ○ 全域 (所有模式)                                  │   │
│  │  ● 特定模式: [影片模式 ▼]                           │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ┌─────────────────┐  ┌─────────────────┐                  │
│  │     取消        │  │     儲存        │                  │
│  └─────────────────┘  └─────────────────┘                  │
└─────────────────────────────────────────────────────────────┘
```

### 5.3 情境模式設定畫面

**檔案：** `ui/settings/ContextModeScreen.kt`

```
┌─────────────────────────────────────────────────────────────┐
│  ← 情境模式設定                                             │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  🔄 自動偵測模式                              [開啟 ●───]   │
│                                                             │
│  目前模式: 🎬 影片模式                                      │
│  目前應用: YouTube                                          │
│                                                             │
│  ─────────────────────────────────────────────────────────  │
│                                                             │
│  應用程式對應:                                              │
│                                                             │
│  🎬 影片模式                                                │
│  ├── YouTube                                                │
│  ├── Netflix                                                │
│  ├── Disney+                                                │
│  └── [+ 新增應用]                                           │
│                                                             │
│  📱 社群模式                                                │
│  ├── Instagram                                              │
│  ├── Facebook                                               │
│  ├── TikTok                                                 │
│  └── [+ 新增應用]                                           │
│                                                             │
│  🌐 瀏覽器模式                                              │
│  ├── Chrome                                                 │
│  ├── Firefox                                                │
│  └── [+ 新增應用]                                           │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

---

## 第六階段：整合與優化

### 6.1 修改 GestureProcessor 整合

**檔案：** `service/OverlayService.kt`

```kotlin
// 監聽手勢並根據當前模式執行對應動作
serviceScope.launch {
    combine(
        gestureProcessor.gestureFlow,
        contextDetector.currentMode,
        gestureMappingRepository.getAllMappings()
    ) { gesture, mode, mappings ->
        Triple(gesture, mode, mappings)
    }.collect { (gesture, mode, mappings) ->
        // 找出符合的映射 (優先找特定模式，其次全域)
        val mapping = mappings
            .filter { it.enabled && it.gesture == gesture }
            .sortedByDescending { if (it.mode == mode) 1 else 0 }
            .firstOrNull()

        mapping?.let { executeActions(it.actions, it.delayBetweenActions) }
    }
}

private suspend fun executeActions(actions: List<SystemAction>, delay: Long) {
    actions.forEachIndexed { index, action ->
        if (index > 0) delay(delay)
        FaceNaviAccessibilityService.actionFlow.emit(
            action to (cursorController.cursorPosition.value.let { it.x to it.y })
        )
    }
}
```

### 6.2 手勢測試功能

提供即時測試功能，讓使用者確認手勢偵測是否正常：

```
┌─────────────────────────────────────────────────────────────┐
│  手勢測試                                                   │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│                    ┌─────────────┐                          │
│                    │             │                          │
│                    │   👤 預覽   │                          │
│                    │             │                          │
│                    └─────────────┘                          │
│                                                             │
│  偵測到的表情:                                              │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  eyeBlinkLeft:   ████████░░  0.82                   │   │
│  │  eyeBlinkRight:  ████████░░  0.79                   │   │
│  │  jawOpen:        ██░░░░░░░░  0.21                   │   │
│  │  mouthSmile:     ███░░░░░░░  0.34                   │   │
│  │  cheekPuff:      █░░░░░░░░░  0.12                   │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  已觸發手勢: 👁️ 雙眼眨眼                                    │
│  對應動作: 單擊                                             │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

---

## 實作順序

### Phase 1: 基礎架構 (預估 2-3 小時)
1. [ ] 擴展 `FaceGesture` 枚舉 (新增所有表情)
2. [ ] 擴展 `SystemAction` 枚舉 (新增所有操作)
3. [ ] 建立 `ContextMode` 枚舉
4. [ ] 建立 `GestureMapping` 資料模型

### Phase 2: 手勢偵測增強 (預估 2 小時)
5. [ ] 重構 `GestureProcessor` 支援更多手勢
6. [ ] 實作手勢冷卻機制 (防抖動)
7. [ ] 實作可配置閾值

### Phase 3: 系統操作擴展 (預估 2 小時)
8. [ ] 在 `FaceNaviAccessibilityService` 實作新操作
9. [ ] 實作媒體控制 (MediaSession API)
10. [ ] 實作音量控制 (AudioManager)

### Phase 4: 情境偵測 (預估 1-2 小時)
11. [ ] 建立 `ContextDetector`
12. [ ] 在 AccessibilityService 監聽 App 切換
13. [ ] 實作 App-Mode 對應表

### Phase 5: 資料持久化 (預估 2 小時)
14. [ ] 建立 Room Database (或 DataStore)
15. [ ] 建立 `GestureMappingRepository`
16. [ ] 實作預設映射

### Phase 6: UI 實作 (預估 3-4 小時)
17. [ ] 建立手勢映射設定主畫面
18. [ ] 建立新增/編輯映射 Dialog
19. [ ] 建立情境模式設定畫面
20. [ ] 建立手勢測試畫面

### Phase 7: 整合與測試 (預估 2 小時)
21. [ ] 整合 OverlayService
22. [ ] 測試各種手勢組合
23. [ ] 測試情境自動切換
24. [ ] 效能優化

---

## 檔案結構

```
app/src/main/java/com/example/facenavi/
├── domain/model/
│   ├── FaceGesture.kt          (擴展)
│   ├── SystemAction.kt         (擴展)
│   ├── ContextMode.kt          (新增)
│   ├── GestureMapping.kt       (新增)
│   └── ActionCategory.kt       (新增)
│
├── core/
│   ├── gesture/
│   │   ├── GestureProcessor.kt (重構)
│   │   └── GestureThresholds.kt (新增)
│   └── context/
│       └── ContextDetector.kt  (新增)
│
├── data/
│   ├── repository/
│   │   └── GestureMappingRepository.kt (新增)
│   └── local/
│       ├── GestureMappingDao.kt (新增)
│       └── AppDatabase.kt      (修改)
│
├── service/
│   ├── FaceNaviAccessibilityService.kt (擴展)
│   └── OverlayService.kt       (修改)
│
└── ui/settings/
    ├── GestureMappingScreen.kt (新增)
    ├── GestureMappingViewModel.kt (新增)
    ├── ContextModeScreen.kt    (新增)
    ├── GestureTestScreen.kt    (新增)
    └── components/
        ├── GestureMappingItem.kt (新增)
        ├── GestureDropdown.kt   (新增)
        ├── ActionDropdown.kt    (新增)
        └── MappingDialog.kt     (新增)
```

---

## 注意事項

1. **效能考量**：手勢偵測需要在每一幀執行，確保邏輯高效
2. **使用者體驗**：提供清晰的視覺回饋，讓使用者知道手勢已被識別
3. **無障礙考量**：確保設定介面本身也能用手勢操作
4. **備份機制**：提供匯出/匯入設定功能，避免使用者設定遺失
5. **漸進式學習**：可考慮新增「教學模式」，引導使用者學習手勢

---

## 待確認事項

1. 是否需要支援「組合手勢」？（例如：眨眼+微笑 = 特殊動作）
2. 是否需要「手勢序列」？（例如：眨眼兩次 = 雙擊）
3. 是否需要支援「長按手勢」？（維持表情超過 1 秒 = 長按）
4. 預設映射是否需要針對不同使用場景提供多套範本？
