# FaceNavi UI 重新設計指南

## 目標
將目前雜亂的 UI 簡化為清晰的兩層架構：
1. **主畫面 (HomeScreen)** - 只有開關 + 校正功能
2. **設定畫面 (SettingsScreen)** - 所有其他功能整合

## 設計決策
- **主題**: 支援淺色/深色兩種模式，根據系統設定自動切換
- **權限**: 保持獨立的 PermissionScreen
- **校正**: 合併為一個校正區塊，點擊展開顯示校準選項

---

## 新 UI 架構

### 導航流程
```
App Launch
    ↓
[Permission Check]
    ├─ 未完成 → PermissionScreen
    │                ↓
    │           完成授權
    │                ↓
    └─────────→ HomeScreen ←──────┐
                    │              │
                    ├─ 設定 ─────→ SettingsScreen
                    │                  │
                    │                  ├─ 手勢映射
                    │                  ├─ 手勢測試
                    │                  ├─ 組合動作
                    │                  ├─ 游標控制設定
                    │                  ├─ 回應曲線設定
                    │                  ├─ 目標吸附設定
                    │                  ├─ 停留點擊設定
                    │                  ├─ MediaPipe 設定
                    │                  ├─ 校準設定
                    │                  └─ 關於
                    │
                    └─ 校正 ─────→ CalibrationScreen / ExpressionCalibrationScreen
```

---

## HomeScreen 設計

### 視覺佈局
```
┌────────────────────────────────────┐
│ ┌──────────────────────────────┐  │ ← Header
│ │  FaceNavi           [⚙️]    │  │
│ └──────────────────────────────┘  │
│                                    │
│ ┌──────────────────────────────┐  │ ← 主狀態卡片
│ │         😊                   │  │
│ │                              │  │
│ │    游標控制：開啟            │  │
│ │                              │  │
│ │        [====◉===]           │  │   (iOS Switch)
│ │                              │  │
│ └──────────────────────────────┘  │
│                                    │
│ ┌──────────────────────────────┐  │ ← 校正區塊
│ │  📐  校正功能                │  │
│ │  ───────────────────────────│  │
│ │  [🎯 重設中心點]            │  │   (快速重設)
│ │  ───────────────────────────│  │
│ │  [📏 頭部校準]     →        │  │   (完整校準)
│ │  ───────────────────────────│  │
│ │  [😀 表情校正]     →        │  │   (表情閾值)
│ └──────────────────────────────┘  │
│                                    │
│  💡 提示：保持頭部姿勢自然...      │ ← 提示文字
│                                    │
└────────────────────────────────────┘
```

---

## SettingsScreen 分組架構 (iOS 風格)

```
設定 (SettingsScreen) - 使用 LazyColumn
│
├─ 手勢功能 - 白色卡片群組
│   ├─ 手勢映射 → (導航列)
│   ├─ 手勢測試 → (導航列)
│   └─ 組合動作 → (導航列)
│
├─ 游標控制 - 白色卡片群組
│   ├─ 控制模式 (選擇器)
│   ├─ 水平靈敏度 (滑桿)
│   ├─ 垂直靈敏度 (滑桿)
│   ├─ 平滑度 (滑桿)
│   └─ 回應曲線設定 → (導航列)
│   └─ 速度控制設定 → (導航列)
│   └─ 方向靈敏度 → (展開式)
│   └─ 位置偏移 → (展開式)
│
├─ 輔助功能 - 白色卡片群組
│   ├─ 停留點擊 (開關 + 展開設定)
│   ├─ 目標吸附 → (導航列)
│   └─ 離散導航 → (導航列)
│
├─ 效能設定 - 白色卡片群組
│   ├─ 相機 FPS (選擇器)
│   ├─ MediaPipe 預設 (選擇器)
│   └─ GPU 加速 (開關)
│
├─ 校準設定 - 白色卡片群組
│   ├─ 移動舒適度 (預設按鈕)
│   ├─ 頭部校準 → (導航列)
│   └─ 表情校正 → (導航列)
│
├─ 設定檔 - 白色卡片群組
│   ├─ 儲存設定 (按鈕)
│   ├─ 載入設定 (按鈕)
│   └─ 重置為預設 (按鈕)
│
└─ 關於 - 白色卡片群組
    ├─ 版本號 (顯示)
    └─ 檢查權限 → (導航列)
```

---

## 色彩系統 (Light/Dark)

### 淺色主題
```kotlin
val IOSLightBackground = Color(0xFFF2F2F7)
val IOSLightSurface = Color(0xFFFFFFFF)
val IOSLightSurfaceVariant = Color(0xFFE5E5EA)
val IOSLightOnSurface = Color(0xFF1C1C1E)
val IOSLightOnSurfaceVariant = Color(0xFF8E8E93)
```

### 深色主題 (現有)
```kotlin
val Background = Color(0xFF0F0F13)
val SurfaceCard = Color(0xFF1C1C1E)
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFF8E8E93)
```

### 共用色彩
```kotlin
val IOSBlue = Color(0xFF007AFF)
val IOSGreen = Color(0xFF34C759)
val IOSRed = Color(0xFFFF3B30)
val IOSOrange = Color(0xFFFF9F0A)
```

---

## 檔案變更清單

### 新增檔案 (8 個)
```
app/src/main/java/com/example/facenavi/
├── ui/home/
│   ├── HomeScreen.kt           # 新主畫面
│   └── HomeViewModel.kt        # 主畫面狀態管理
└── ui/components/ios/
    ├── SettingsSectionTitle.kt # 區塊標題
    ├── SettingsGroup.kt        # 卡片群組容器
    ├── SettingsSwitchRow.kt    # 開關列
    ├── SettingsSliderRow.kt    # 滑桿列
    └── SettingsNavigationRow.kt # 導航列
```

### 修改檔案 (6 個)
| 檔案 | 變更程度 |
|-----|---------|
| `ui/theme/Color.kt` | 中 - 新增淺色主題色彩 |
| `ui/theme/Theme.kt` | 中 - 加入 Light/Dark 切換 |
| `ui/navigation/Screen.kt` | 小 - 新增 Home route |
| `ui/navigation/FaceNaviNavGraph.kt` | 中 - 加入 HomeScreen |
| `ui/settings/SettingsScreen.kt` | 大 - 完全重寫 |
| `MainActivity.kt` | 中 - 更新導航邏輯 |

### 刪除檔案 (2 個)
- `ui/dashboard/DashboardScreen.kt`
- `ui/dashboard/DashboardViewModel.kt`

---

## 功能分配對照表

### 從 DashboardScreen 移動
| 原功能 | 移動到 |
|-------|--------|
| 游標開關 (Switch) | HomeScreen - 主狀態卡片 |
| 重新定位按鈕 | HomeScreen - 校正區塊 |
| 校準狀態 + 按鈕 | HomeScreen - 校正區塊 |
| 自訂靈敏度 (X/Y/平滑) | SettingsScreen - 游標控制 |
| 設定檔 (儲存/載入/重置) | SettingsScreen - 設定檔 |

### SettingsScreen 重新分組
| 原區塊 | 新分組 |
|--------|--------|
| 手勢映射/測試/組合/表情校正 | 手勢功能 |
| 停留點擊 | 輔助功能 |
| 游標控制模式 | 游標控制 |
| 目標吸附 | 輔助功能 |
| 離散導航 | 輔助功能 |
| 回應曲線 | 游標控制 (進階) |
| 速度控制 | 游標控制 (進階) |
| 相機 FPS | 效能設定 |
| MediaPipe 設定 | 效能設定 |
| 校準詳細設定 | 校準設定 |
| 游標位置微調 | 游標控制 |

---

## 實作進度

- [ ] Phase 1: 基礎架構 (Theme + Navigation)
- [ ] Phase 2: iOS 風格共用元件
- [ ] Phase 3: 新主畫面 (HomeScreen)
- [ ] Phase 4: 重整設定畫面 (SettingsScreen)
- [ ] Phase 5: 整合與清理
- [ ] Phase 6: 測試

---

*最後更新: 2025-12-09*
