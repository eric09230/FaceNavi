# FaceNavi 手勢映射系統 - 實作規格書 v2.0

> **版本**: 2.0
> **最後更新**: 2024-12-06
> **目標**: 實作 IFTTT 風格的手勢映射系統，支援 20 種手勢 + 27 種操作 + 眼睛控制模式

---

## 目錄

1. [概述](#1-概述)
2. [系統架構](#2-系統架構)
3. [手勢定義 (FaceGesture)](#3-手勢定義-facegesture)
4. [操作定義 (SystemAction)](#4-操作定義-systemaction)
5. [眼睛控制模式](#5-眼睛控制模式)
6. [資料模型與持久化](#6-資料模型與持久化)
7. [核心模組實作](#7-核心模組實作)
8. [UI 畫面設計](#8-ui-畫面設計)
9. [二次開發指南](#9-二次開發指南)
10. [API 接口參考](#10-api-接口參考)
11. [檔案清單](#11-檔案清單)
12. [測試要點](#12-測試要點)

---

## 1. 概述

### 1.1 功能範圍

| 功能 | 狀態 | 說明 |
|------|------|------|
| 20 種臉部手勢 | ✅ | 眼睛、嘴巴、眉毛、臉頰、舌頭 |
| 27 種系統操作 | ✅ | 基本、滾動、導航、媒體、系統、App 啟動 |
| 眼睛控制模式 | ✅ | 需啟動後才觸發眼睛方向手勢 |
| IFTTT 風格映射 | ✅ | 使用者可建立無限個規則 |
| 手勢測試畫面 | ✅ | 即時顯示 blendshapes 數值 |
| 全部繁體中文 | ✅ | UI 完全中文化 |

### 1.2 設計原則

```
1. 解耦設計：手勢偵測、映射查詢、操作執行完全分離
2. 擴展友善：新增手勢/操作只需修改 enum 和對應處理邏輯
3. 持久化：所有設定使用 DataStore 儲存
4. 防誤觸：眼睛方向類需先進入專用模式才會觸發
```

---

## 2. 系統架構

### 2.1 資料流程圖

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           FaceNavi 資料流程                              │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  ┌──────────────┐    ┌─────────────────────┐    ┌──────────────────┐   │
│  │ CameraSource │───→│ MediaPipeFaceDetector│───→│     FaceData     │   │
│  │  (CameraX)   │    │   (Face Landmarker)  │    │ (landmarks, etc) │   │
│  └──────────────┘    └─────────────────────┘    └────────┬─────────┘   │
│                                                          │              │
│                         ┌────────────────────────────────┴───────┐      │
│                         ↓                                        ↓      │
│           ┌─────────────────────────┐              ┌─────────────────┐  │
│           │    GestureProcessor     │              │ CursorController │  │
│           │  ┌───────────────────┐  │              │                 │  │
│           │  │ EyeControlMode    │  │              └────────┬────────┘  │
│           │  │ (眼睛控制模式)     │  │                       │          │
│           │  └───────────────────┘  │                       │          │
│           └───────────┬─────────────┘                       │          │
│                       ↓                                     │          │
│           ┌─────────────────────────┐                       │          │
│           │      FaceGesture        │                       │          │
│           │   (偵測到的手勢)         │                       │          │
│           └───────────┬─────────────┘                       │          │
│                       ↓                                     │          │
│           ┌─────────────────────────┐                       │          │
│           │ GestureMappingRepository│                       │          │
│           │   (查詢映射規則)         │                       │          │
│           └───────────┬─────────────┘                       │          │
│                       ↓                                     │          │
│           ┌─────────────────────────┐                       │          │
│           │     SystemAction        │←──────────────────────┘          │
│           │   (要執行的操作)         │                                  │
│           └───────────┬─────────────┘                                  │
│                       ↓                                                │
│           ┌─────────────────────────┐    ┌────────────────────────┐   │
│           │ FaceNaviAccessibility   │───→│     系統操作執行        │   │
│           │      Service            │    │ (點擊/滾動/媒體/App)    │   │
│           └─────────────────────────┘    └────────────────────────┘   │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 2.2 模組職責

| 模組 | 職責 | 關鍵檔案 |
|------|------|----------|
| **Vision** | 臉部偵測、特徵點擷取 | `MediaPipeFaceDetector.kt` |
| **Gesture** | 手勢識別、模式管理 | `GestureProcessor.kt`, `EyeControlModeManager.kt` |
| **Mapping** | 映射規則管理 | `GestureMappingRepository.kt` |
| **Action** | 操作執行 | `FaceNaviAccessibilityService.kt`, `ActionExecutor.kt` |
| **Cursor** | 游標控制 | `CursorController.kt`, `OverlayService.kt` |
| **UI** | 設定介面 | `GestureMappingScreen.kt`, `GestureTestScreen.kt` |

---

## 3. 手勢定義 (FaceGesture)

### 3.1 完整手勢列表 (20 個)

#### 3.1.1 眼睛眨眼類 (3 個) - 瞬間觸發

| 枚舉值 | 中文名稱 | Blendshapes | 預設閾值 |
|--------|----------|-------------|----------|
| `BLINK_LEFT` | 左眼眨眼 | `eyeBlinkLeft` | 0.5 |
| `BLINK_RIGHT` | 右眼眨眼 | `eyeBlinkRight` | 0.5 |
| `BLINK_BOTH` | 雙眼眨眼 | `eyeBlinkLeft`, `eyeBlinkRight` | 0.5 |

#### 3.1.2 眼睛方向類 (6 個) - 持續觸發，需啟動眼睛控制模式

| 枚舉值 | 中文名稱 | Blendshapes | 預設閾值 |
|--------|----------|-------------|----------|
| `LOOK_UP` | 眼睛看上 | `eyeLookUpLeft`, `eyeLookUpRight` | 0.4 |
| `LOOK_DOWN` | 眼睛看下 | `eyeLookDownLeft`, `eyeLookDownRight` | 0.4 |
| `LOOK_LEFT` | 眼睛看左 | `eyeLookOutLeft`, `eyeLookInRight` | 0.4 |
| `LOOK_RIGHT` | 眼睛看右 | `eyeLookInLeft`, `eyeLookOutRight` | 0.4 |
| `SQUINT` | 瞇眼 | `eyeSquintLeft`, `eyeSquintRight` | 0.5 |
| `WIDE_EYES` | 睜大眼 | `eyeWideLeft`, `eyeWideRight` | 0.5 |

#### 3.1.3 嘴巴類 (6 個) - 瞬間觸發

| 枚舉值 | 中文名稱 | Blendshapes | 預設閾值 |
|--------|----------|-------------|----------|
| `MOUTH_OPEN` | 張嘴 | `jawOpen` | 0.5 |
| `MOUTH_PUCKER` | 嘟嘴 | `mouthPucker` | 0.5 |
| `MOUTH_LEFT` | 嘴巴往左 | `mouthLeft` | 0.4 |
| `MOUTH_RIGHT` | 嘴巴往右 | `mouthRight` | 0.4 |
| `MOUTH_SMILE_LEFT` | 左嘴角上揚 | `mouthSmileLeft` | 0.6 |
| `MOUTH_SMILE_RIGHT` | 右嘴角上揚 | `mouthSmileRight` | 0.6 |

#### 3.1.4 眉毛類 (2 個) - 瞬間觸發

| 枚舉值 | 中文名稱 | Blendshapes | 預設閾值 |
|--------|----------|-------------|----------|
| `EYEBROW_LEFT` | 左眉上揚 | `browOuterUpLeft` | 0.4 |
| `EYEBROW_RIGHT` | 右眉上揚 | `browOuterUpRight` | 0.4 |

#### 3.1.5 其他類 (2 個) - 瞬間觸發

| 枚舉值 | 中文名稱 | Blendshapes | 預設閾值 |
|--------|----------|-------------|----------|
| `CHEEK_PUFF` | 鼓腮 | `cheekPuff` | 0.5 |
| `NOSE_WRINKLE` | 皺鼻 | `noseSneerLeft`, `noseSneerRight` | 0.4 |

> **注意**: `TONGUE_OUT` 已移除，因為 MediaPipe 實際上不輸出 `tongueOut` blendshape。
> 參考: [GitHub Issue #4403](https://github.com/google/mediapipe/issues/4403)

#### 3.1.6 特殊類 (1 個)

| 枚舉值 | 中文名稱 | 說明 |
|--------|----------|------|
| `DWELL` | 停留 | 游標停留觸發，非臉部偵測 |

### 3.2 FaceGesture.kt 完整程式碼

```kotlin
package com.example.facenavi.domain.model

/**
 * 臉部手勢枚舉
 *
 * 二次開發指南：
 * 1. 新增手勢：在對應類別區塊加入新枚舉值
 * 2. 設定 category：決定是否需要眼睛控制模式
 * 3. 設定 triggerType：瞬間或持續觸發
 * 4. 在 GestureProcessor 加入偵測邏輯
 */
enum class FaceGesture(
    val displayName: String,                    // 繁體中文顯示名稱
    val description: String,                    // 描述文字
    val category: GestureCategory,              // 手勢分類
    val triggerType: TriggerType,               // 觸發類型
    val requiredBlendshapes: List<String>,      // 需要的 blendshapes
    val defaultThreshold: Float = 0.5f          // 預設閾值
) {
    // ==================== 眼睛眨眼類 ====================
    BLINK_LEFT(
        displayName = "左眼眨眼",
        description = "只眨左眼",
        category = GestureCategory.EYE_BLINK,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("eyeBlinkLeft"),
        defaultThreshold = 0.5f
    ),
    BLINK_RIGHT(
        displayName = "右眼眨眼",
        description = "只眨右眼",
        category = GestureCategory.EYE_BLINK,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("eyeBlinkRight"),
        defaultThreshold = 0.5f
    ),
    BLINK_BOTH(
        displayName = "雙眼眨眼",
        description = "同時眨雙眼",
        category = GestureCategory.EYE_BLINK,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("eyeBlinkLeft", "eyeBlinkRight"),
        defaultThreshold = 0.5f
    ),

    // ==================== 眼睛方向類 (需啟動眼睛控制模式) ====================
    LOOK_UP(
        displayName = "眼睛看上",
        description = "雙眼向上看",
        category = GestureCategory.EYE_DIRECTION,
        triggerType = TriggerType.CONTINUOUS,
        requiredBlendshapes = listOf("eyeLookUpLeft", "eyeLookUpRight"),
        defaultThreshold = 0.4f
    ),
    LOOK_DOWN(
        displayName = "眼睛看下",
        description = "雙眼向下看",
        category = GestureCategory.EYE_DIRECTION,
        triggerType = TriggerType.CONTINUOUS,
        requiredBlendshapes = listOf("eyeLookDownLeft", "eyeLookDownRight"),
        defaultThreshold = 0.4f
    ),
    LOOK_LEFT(
        displayName = "眼睛看左",
        description = "雙眼向左看",
        category = GestureCategory.EYE_DIRECTION,
        triggerType = TriggerType.CONTINUOUS,
        requiredBlendshapes = listOf("eyeLookOutLeft", "eyeLookInRight"),
        defaultThreshold = 0.4f
    ),
    LOOK_RIGHT(
        displayName = "眼睛看右",
        description = "雙眼向右看",
        category = GestureCategory.EYE_DIRECTION,
        triggerType = TriggerType.CONTINUOUS,
        requiredBlendshapes = listOf("eyeLookInLeft", "eyeLookOutRight"),
        defaultThreshold = 0.4f
    ),
    SQUINT(
        displayName = "瞇眼",
        description = "雙眼瞇起來",
        category = GestureCategory.EYE_DIRECTION,
        triggerType = TriggerType.CONTINUOUS,
        requiredBlendshapes = listOf("eyeSquintLeft", "eyeSquintRight"),
        defaultThreshold = 0.5f
    ),
    WIDE_EYES(
        displayName = "睜大眼",
        description = "雙眼睜大",
        category = GestureCategory.EYE_DIRECTION,
        triggerType = TriggerType.CONTINUOUS,
        requiredBlendshapes = listOf("eyeWideLeft", "eyeWideRight"),
        defaultThreshold = 0.5f
    ),

    // ==================== 嘴巴類 ====================
    MOUTH_OPEN(
        displayName = "張嘴",
        description = "嘴巴張開",
        category = GestureCategory.MOUTH,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("jawOpen"),
        defaultThreshold = 0.5f
    ),
    MOUTH_PUCKER(
        displayName = "嘟嘴",
        description = "嘴巴嘟起",
        category = GestureCategory.MOUTH,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("mouthPucker"),
        defaultThreshold = 0.5f
    ),
    MOUTH_LEFT(
        displayName = "嘴巴往左",
        description = "嘴巴移向左邊",
        category = GestureCategory.MOUTH,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("mouthLeft"),
        defaultThreshold = 0.4f
    ),
    MOUTH_RIGHT(
        displayName = "嘴巴往右",
        description = "嘴巴移向右邊",
        category = GestureCategory.MOUTH,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("mouthRight"),
        defaultThreshold = 0.4f
    ),
    MOUTH_SMILE_LEFT(
        displayName = "左嘴角上揚",
        description = "左邊嘴角微笑",
        category = GestureCategory.MOUTH,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("mouthSmileLeft"),
        defaultThreshold = 0.6f
    ),
    MOUTH_SMILE_RIGHT(
        displayName = "右嘴角上揚",
        description = "右邊嘴角微笑",
        category = GestureCategory.MOUTH,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("mouthSmileRight"),
        defaultThreshold = 0.6f
    ),

    // ==================== 眉毛類 ====================
    EYEBROW_LEFT(
        displayName = "左眉上揚",
        description = "左邊眉毛上揚",
        category = GestureCategory.EYEBROW,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("browOuterUpLeft"),
        defaultThreshold = 0.4f
    ),
    EYEBROW_RIGHT(
        displayName = "右眉上揚",
        description = "右邊眉毛上揚",
        category = GestureCategory.EYEBROW,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("browOuterUpRight"),
        defaultThreshold = 0.4f
    ),

    // ==================== 其他類 ====================
    CHEEK_PUFF(
        displayName = "鼓腮",
        description = "臉頰鼓起",
        category = GestureCategory.OTHER,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("cheekPuff"),
        defaultThreshold = 0.5f
    ),
    NOSE_WRINKLE(
        displayName = "皺鼻",
        description = "皺起鼻子（雙側）",
        category = GestureCategory.OTHER,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("noseSneerLeft", "noseSneerRight"),
        defaultThreshold = 0.4f
    ),

    // ==================== 特殊類 ====================
    DWELL(
        displayName = "停留",
        description = "游標停留觸發",
        category = GestureCategory.SPECIAL,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = emptyList(),
        defaultThreshold = 0f
    ),
    NONE(
        displayName = "無",
        description = "無手勢",
        category = GestureCategory.SPECIAL,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = emptyList(),
        defaultThreshold = 0f
    );

    companion object {
        /** 取得所有可用於映射的手勢（排除 NONE） */
        fun getMappableGestures(): List<FaceGesture> =
            entries.filter { it != NONE }

        /** 取得需要眼睛控制模式的手勢 */
        fun getEyeDirectionGestures(): List<FaceGesture> =
            entries.filter { it.category == GestureCategory.EYE_DIRECTION }

        /** 依分類取得手勢 */
        fun getByCategory(category: GestureCategory): List<FaceGesture> =
            entries.filter { it.category == category && it != NONE }
    }
}

/**
 * 手勢分類
 */
enum class GestureCategory(val displayName: String) {
    EYE_BLINK("眼睛眨眼"),
    EYE_DIRECTION("眼睛方向"),      // 需要眼睛控制模式
    MOUTH("嘴巴"),
    EYEBROW("眉毛"),
    OTHER("其他"),
    SPECIAL("特殊")
}

/**
 * 觸發類型
 */
enum class TriggerType {
    INSTANT,        // 瞬間觸發（偵測到就觸發一次）
    CONTINUOUS      // 持續觸發（偵測期間持續執行）
}
```

---

## 4. 操作定義 (SystemAction)

### 4.1 完整操作列表 (27 個)

#### 4.1.1 基本操作 (3 個)

| 枚舉值 | 中文名稱 | 說明 | API 需求 |
|--------|----------|------|----------|
| `CLICK` | 單擊 | 在游標位置點擊 | 24+ |
| `DOUBLE_CLICK` | 雙擊 | 快速點擊兩次 | 24+ |
| `LONG_PRESS` | 長按 | 長按 500ms | 24+ |

#### 4.1.2 滾動操作 (4 個)

| 枚舉值 | 中文名稱 | 說明 | API 需求 |
|--------|----------|------|----------|
| `SCROLL_UP` | 向上滾動 | 頁面向上滾動 | 24+ |
| `SCROLL_DOWN` | 向下滾動 | 頁面向下滾動 | 24+ |
| `SCROLL_LEFT` | 向左滾動 | 頁面向左滾動 | 24+ |
| `SCROLL_RIGHT` | 向右滾動 | 頁面向右滾動 | 24+ |

#### 4.1.3 導航操作 (5 個)

| 枚舉值 | 中文名稱 | 說明 | API 需求 |
|--------|----------|------|----------|
| `HOME` | 主畫面 | 返回主畫面 | 16+ |
| `BACK` | 返回 | 返回上一頁 | 16+ |
| `RECENTS` | 最近應用 | 開啟最近應用 | 16+ |
| `NOTIFICATIONS` | 通知面板 | 下拉通知面板 | 16+ |
| `QUICK_SETTINGS` | 快速設定 | 開啟快速設定 | 17+ |

#### 4.1.4 媒體控制 (7 個)

| 枚舉值 | 中文名稱 | 說明 | API 需求 |
|--------|----------|------|----------|
| `MEDIA_PLAY_PAUSE` | 播放/暫停 | 切換播放狀態 | 19+ |
| `MEDIA_NEXT` | 下一首 | 下一曲/集 | 19+ |
| `MEDIA_PREVIOUS` | 上一首 | 上一曲/集 | 19+ |
| `MEDIA_FAST_FORWARD` | 快轉 | 快進 | 19+ |
| `MEDIA_REWIND` | 倒帶 | 快退 | 19+ |
| `VOLUME_UP` | 音量增加 | 增加音量 | 1+ |
| `VOLUME_DOWN` | 音量減少 | 減少音量 | 1+ |

#### 4.1.5 系統操作 (4 個)

| 枚舉值 | 中文名稱 | 說明 | API 需求 |
|--------|----------|------|----------|
| `TAKE_SCREENSHOT` | 截圖 | 擷取螢幕畫面 | **28+** |
| `LOCK_SCREEN` | 鎖定螢幕 | 鎖定裝置 | **28+** |
| `POWER_DIALOG` | 電源選單 | 開啟電源選單 | 21+ |
| `SPLIT_SCREEN` | 分割畫面 | 切換分割畫面 | 24+ |

#### 4.1.6 游標控制 (2 個)

| 枚舉值 | 中文名稱 | 說明 |
|--------|----------|------|
| `PAUSE_CURSOR` | 暫停游標 | 暫時停止游標追蹤 |
| `RESET_CENTER` | 重置中心 | 重新校正中心點 |

#### 4.1.7 模式控制 (1 個)

| 枚舉值 | 中文名稱 | 說明 |
|--------|----------|------|
| `TOGGLE_EYE_CONTROL_MODE` | 切換眼睛控制模式 | 啟動/關閉眼睛方向控制 |

#### 4.1.8 App 啟動 (1 個)

| 枚舉值 | 中文名稱 | 說明 |
|--------|----------|------|
| `LAUNCH_APP` | 啟動 App | 啟動使用者指定的 App |

### 4.2 SystemAction.kt 完整程式碼

```kotlin
package com.example.facenavi.domain.model

/**
 * 系統操作枚舉
 *
 * 二次開發指南：
 * 1. 新增操作：在對應類別區塊加入新枚舉值
 * 2. 設定 minApiLevel：確保相容性
 * 3. 設定 requiresParameter：是否需要額外參數（如 App 包名）
 * 4. 在 ActionExecutor 加入執行邏輯
 */
enum class SystemAction(
    val displayName: String,              // 繁體中文顯示名稱
    val description: String,              // 描述文字
    val category: ActionCategory,         // 操作分類
    val minApiLevel: Int = 26,            // 最低 API 需求
    val requiresParameter: Boolean = false // 是否需要額外參數
) {
    // ==================== 基本操作 ====================
    CLICK(
        displayName = "單擊",
        description = "在游標位置點擊",
        category = ActionCategory.BASIC,
        minApiLevel = 24
    ),
    DOUBLE_CLICK(
        displayName = "雙擊",
        description = "在游標位置雙擊",
        category = ActionCategory.BASIC,
        minApiLevel = 24
    ),
    LONG_PRESS(
        displayName = "長按",
        description = "在游標位置長按",
        category = ActionCategory.BASIC,
        minApiLevel = 24
    ),

    // ==================== 滾動操作 ====================
    SCROLL_UP(
        displayName = "向上滾動",
        description = "頁面向上滾動",
        category = ActionCategory.SCROLL,
        minApiLevel = 24
    ),
    SCROLL_DOWN(
        displayName = "向下滾動",
        description = "頁面向下滾動",
        category = ActionCategory.SCROLL,
        minApiLevel = 24
    ),
    SCROLL_LEFT(
        displayName = "向左滾動",
        description = "頁面向左滾動",
        category = ActionCategory.SCROLL,
        minApiLevel = 24
    ),
    SCROLL_RIGHT(
        displayName = "向右滾動",
        description = "頁面向右滾動",
        category = ActionCategory.SCROLL,
        minApiLevel = 24
    ),

    // ==================== 導航操作 ====================
    HOME(
        displayName = "主畫面",
        description = "返回主畫面",
        category = ActionCategory.NAVIGATION,
        minApiLevel = 16
    ),
    BACK(
        displayName = "返回",
        description = "返回上一頁",
        category = ActionCategory.NAVIGATION,
        minApiLevel = 16
    ),
    RECENTS(
        displayName = "最近應用",
        description = "開啟最近應用程式",
        category = ActionCategory.NAVIGATION,
        minApiLevel = 16
    ),
    NOTIFICATIONS(
        displayName = "通知面板",
        description = "下拉通知面板",
        category = ActionCategory.NAVIGATION,
        minApiLevel = 16
    ),
    QUICK_SETTINGS(
        displayName = "快速設定",
        description = "開啟快速設定面板",
        category = ActionCategory.NAVIGATION,
        minApiLevel = 17
    ),

    // ==================== 媒體控制 ====================
    MEDIA_PLAY_PAUSE(
        displayName = "播放/暫停",
        description = "切換播放狀態",
        category = ActionCategory.MEDIA,
        minApiLevel = 19
    ),
    MEDIA_NEXT(
        displayName = "下一首",
        description = "下一首/下一集",
        category = ActionCategory.MEDIA,
        minApiLevel = 19
    ),
    MEDIA_PREVIOUS(
        displayName = "上一首",
        description = "上一首/上一集",
        category = ActionCategory.MEDIA,
        minApiLevel = 19
    ),
    MEDIA_FAST_FORWARD(
        displayName = "快轉",
        description = "快進",
        category = ActionCategory.MEDIA,
        minApiLevel = 19
    ),
    MEDIA_REWIND(
        displayName = "倒帶",
        description = "快退",
        category = ActionCategory.MEDIA,
        minApiLevel = 19
    ),
    VOLUME_UP(
        displayName = "音量增加",
        description = "增加音量",
        category = ActionCategory.MEDIA,
        minApiLevel = 1
    ),
    VOLUME_DOWN(
        displayName = "音量減少",
        description = "減少音量",
        category = ActionCategory.MEDIA,
        minApiLevel = 1
    ),

    // ==================== 系統操作 ====================
    TAKE_SCREENSHOT(
        displayName = "截圖",
        description = "擷取螢幕畫面",
        category = ActionCategory.SYSTEM,
        minApiLevel = 28
    ),
    LOCK_SCREEN(
        displayName = "鎖定螢幕",
        description = "鎖定裝置",
        category = ActionCategory.SYSTEM,
        minApiLevel = 28
    ),
    POWER_DIALOG(
        displayName = "電源選單",
        description = "開啟電源選單",
        category = ActionCategory.SYSTEM,
        minApiLevel = 21
    ),
    SPLIT_SCREEN(
        displayName = "分割畫面",
        description = "切換分割畫面模式",
        category = ActionCategory.SYSTEM,
        minApiLevel = 24
    ),

    // ==================== 游標控制 ====================
    PAUSE_CURSOR(
        displayName = "暫停游標",
        description = "暫時停止游標追蹤",
        category = ActionCategory.CURSOR
    ),
    RESET_CENTER(
        displayName = "重置中心",
        description = "重新校正中心點",
        category = ActionCategory.CURSOR
    ),

    // ==================== 模式控制 ====================
    TOGGLE_EYE_CONTROL_MODE(
        displayName = "切換眼睛控制模式",
        description = "啟動/關閉眼睛方向控制",
        category = ActionCategory.MODE
    ),

    // ==================== App 啟動 ====================
    LAUNCH_APP(
        displayName = "啟動 App",
        description = "啟動指定的應用程式",
        category = ActionCategory.APP,
        requiresParameter = true  // 需要 App 包名參數
    ),

    // ==================== 無操作 ====================
    NONE(
        displayName = "無動作",
        description = "不執行任何操作",
        category = ActionCategory.NONE
    );

    companion object {
        /** 取得所有可用於映射的操作（排除 NONE） */
        fun getMappableActions(): List<SystemAction> =
            entries.filter { it != NONE }

        /** 依分類取得操作 */
        fun getByCategory(category: ActionCategory): List<SystemAction> =
            entries.filter { it.category == category && it != NONE }

        /** 取得當前裝置支援的操作 */
        fun getSupportedActions(apiLevel: Int = android.os.Build.VERSION.SDK_INT): List<SystemAction> =
            entries.filter { it.minApiLevel <= apiLevel && it != NONE }
    }
}

/**
 * 操作分類
 */
enum class ActionCategory(val displayName: String) {
    BASIC("基本操作"),
    SCROLL("滾動操作"),
    NAVIGATION("導航操作"),
    MEDIA("媒體控制"),
    SYSTEM("系統操作"),
    CURSOR("游標控制"),
    MODE("模式控制"),
    APP("App 啟動"),
    NONE("無")
}
```

---

## 5. 眼睛控制模式

### 5.1 設計概念

眼睛方向類手勢容易誤觸，因此需要先「啟動」眼睛控制模式才會偵測。

```
┌─────────────────────────────────────────────────────────────┐
│                     正常模式 (預設)                          │
│                                                             │
│   眼睛方向手勢 → 無作用                                      │
│   其他手勢 → 正常執行                                        │
│                                                             │
│                  ↓ 吐舌頭 (或使用者自訂)                     │
├─────────────────────────────────────────────────────────────┤
│                   眼睛控制模式 (啟動中)                       │
│                                                             │
│   游標外觀 → 藍色 + 光暈                                     │
│                                                             │
│   眼睛看上 → 持續執行映射的操作 (預設：向上滾動)              │
│   眼睛看下 → 持續執行映射的操作 (預設：向下滾動)              │
│   眼睛看左 → 持續執行映射的操作 (預設：快退)                  │
│   眼睛看右 → 持續執行映射的操作 (預設：快轉)                  │
│   瞇眼     → 持續執行映射的操作                              │
│   睜大眼   → 持續執行映射的操作                              │
│                                                             │
│                  ↓ 吐舌頭 或 3秒無動作                       │
└─────────────────────────────────────────────────────────────┘
```

### 5.2 EyeControlModeManager.kt

```kotlin
package com.example.facenavi.core.gesture

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 眼睛控制模式管理器
 *
 * 負責管理眼睛方向手勢的啟動/關閉狀態
 */
@Singleton
class EyeControlModeManager @Inject constructor() {

    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive

    private var autoCloseJob: Job? = null
    private val autoCloseDelayMs = 3000L  // 3 秒無動作自動關閉

    /**
     * 切換模式
     */
    fun toggle() {
        if (_isActive.value) {
            deactivate()
        } else {
            activate()
        }
    }

    /**
     * 啟動眼睛控制模式
     */
    fun activate() {
        _isActive.value = true
        startAutoCloseTimer()
    }

    /**
     * 關閉眼睛控制模式
     */
    fun deactivate() {
        _isActive.value = false
        autoCloseJob?.cancel()
    }

    /**
     * 重置自動關閉計時器（當偵測到眼睛方向手勢時呼叫）
     */
    fun resetAutoCloseTimer() {
        if (_isActive.value) {
            startAutoCloseTimer()
        }
    }

    private fun startAutoCloseTimer() {
        autoCloseJob?.cancel()
        autoCloseJob = CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
            delay(autoCloseDelayMs)
            deactivate()
        }
    }
}
```

### 5.3 游標外觀變化

| 狀態 | 外觀 | 顏色 |
|------|------|------|
| 正常模式 | 圓點 | 白色 `#FFFFFF` |
| 眼睛控制模式 | 圓點 + 外圈光暈 | 藍色 `#0A84FF` |

---

## 6. 資料模型與持久化

### 6.1 GestureMapping.kt

```kotlin
package com.example.facenavi.domain.model

import java.util.UUID

/**
 * 手勢映射資料模型
 *
 * IFTTT 風格：一個手勢對應一個操作
 * 使用者可建立無限個映射規則
 */
data class GestureMapping(
    val id: String = UUID.randomUUID().toString(),
    val gesture: FaceGesture,
    val action: SystemAction,
    val enabled: Boolean = true,
    val priority: Int = 0,                    // 優先順序（數字越大越優先）
    val actionParameter: String? = null       // 操作參數（如 App 包名）
) {
    companion object {
        fun createDefault(gesture: FaceGesture, action: SystemAction) =
            GestureMapping(gesture = gesture, action = action)

        fun createAppLaunch(gesture: FaceGesture, packageName: String) =
            GestureMapping(
                gesture = gesture,
                action = SystemAction.LAUNCH_APP,
                actionParameter = packageName
            )
    }
}
```

### 6.2 DefaultMappings.kt

```kotlin
package com.example.facenavi.data

import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureMapping
import com.example.facenavi.domain.model.SystemAction

/**
 * 預設手勢映射
 */
object DefaultMappings {

    val DEFAULTS: List<GestureMapping> = listOf(
        // === 基本操作 ===
        GestureMapping.createDefault(FaceGesture.BLINK_BOTH, SystemAction.CLICK),
        GestureMapping.createDefault(FaceGesture.MOUTH_OPEN, SystemAction.BACK),

        // === 眼睛控制模式啟動 ===
        GestureMapping.createDefault(FaceGesture.NOSE_WRINKLE, SystemAction.TOGGLE_EYE_CONTROL_MODE),

        // === 眼睛方向操作 (眼睛控制模式下) ===
        GestureMapping.createDefault(FaceGesture.LOOK_UP, SystemAction.SCROLL_UP),
        GestureMapping.createDefault(FaceGesture.LOOK_DOWN, SystemAction.SCROLL_DOWN),
        GestureMapping.createDefault(FaceGesture.LOOK_LEFT, SystemAction.MEDIA_REWIND),
        GestureMapping.createDefault(FaceGesture.LOOK_RIGHT, SystemAction.MEDIA_FAST_FORWARD),

        // === 其他 ===
        GestureMapping.createDefault(FaceGesture.CHEEK_PUFF, SystemAction.MEDIA_PLAY_PAUSE),
        GestureMapping.createDefault(FaceGesture.EYEBROW_LEFT, SystemAction.HOME),
    )
}
```

### 6.3 GestureMappingRepository.kt

```kotlin
package com.example.facenavi.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.facenavi.data.DefaultMappings
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureMapping
import com.example.facenavi.domain.model.SystemAction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.gestureMappingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gesture_mappings"
)

/**
 * 手勢映射資料庫
 *
 * 二次開發接口：
 * - mappingsFlow: 觀察所有映射規則
 * - addMapping(): 新增規則
 * - updateMapping(): 更新規則
 * - deleteMapping(): 刪除規則
 * - getActionForGesture(): 查詢手勢對應的操作
 */
@Singleton
class GestureMappingRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.gestureMappingDataStore

    private object Keys {
        val GESTURE_MAPPINGS = stringPreferencesKey("gesture_mappings_data")
    }

    /**
     * 觀察所有映射規則
     */
    val mappingsFlow: Flow<List<GestureMapping>> = dataStore.data.map { preferences ->
        val data = preferences[Keys.GESTURE_MAPPINGS]
        if (data != null) {
            deserializeMappings(data)
        } else {
            DefaultMappings.DEFAULTS
        }
    }

    /**
     * 取得當前所有映射（同步）
     */
    suspend fun getMappings(): List<GestureMapping> = mappingsFlow.first()

    /**
     * 儲存所有映射
     */
    suspend fun saveMappings(mappings: List<GestureMapping>) {
        dataStore.edit { preferences ->
            preferences[Keys.GESTURE_MAPPINGS] = serializeMappings(mappings)
        }
    }

    /**
     * 新增映射
     */
    suspend fun addMapping(mapping: GestureMapping) {
        val current = getMappings().toMutableList()
        current.add(mapping)
        saveMappings(current)
    }

    /**
     * 更新映射
     */
    suspend fun updateMapping(mapping: GestureMapping) {
        val current = getMappings().toMutableList()
        val index = current.indexOfFirst { it.id == mapping.id }
        if (index >= 0) {
            current[index] = mapping
            saveMappings(current)
        }
    }

    /**
     * 刪除映射
     */
    suspend fun deleteMapping(id: String) {
        val current = getMappings().filter { it.id != id }
        saveMappings(current)
    }

    /**
     * 重置為預設
     */
    suspend fun resetToDefaults() {
        saveMappings(DefaultMappings.DEFAULTS)
    }

    /**
     * 根據手勢取得對應的操作
     *
     * @param gesture 偵測到的手勢
     * @param mappings 當前映射規則
     * @return 對應的操作，若無則回傳 NONE
     */
    fun getActionForGesture(
        gesture: FaceGesture,
        mappings: List<GestureMapping>
    ): Pair<SystemAction, String?> {
        val mapping = mappings
            .filter { it.enabled && it.gesture == gesture }
            .maxByOrNull { it.priority }

        return Pair(
            mapping?.action ?: SystemAction.NONE,
            mapping?.actionParameter
        )
    }

    // ==================== 序列化/反序列化 ====================

    private fun serializeMappings(mappings: List<GestureMapping>): String {
        return mappings.joinToString("\n") { mapping ->
            listOf(
                mapping.id,
                mapping.gesture.name,
                mapping.action.name,
                mapping.enabled.toString(),
                mapping.priority.toString(),
                mapping.actionParameter ?: ""
            ).joinToString(",")
        }
    }

    private fun deserializeMappings(data: String): List<GestureMapping> {
        return try {
            data.split("\n").mapNotNull { line ->
                val parts = line.split(",")
                if (parts.size >= 5) {
                    GestureMapping(
                        id = parts[0],
                        gesture = FaceGesture.valueOf(parts[1]),
                        action = SystemAction.valueOf(parts[2]),
                        enabled = parts[3].toBoolean(),
                        priority = parts[4].toIntOrNull() ?: 0,
                        actionParameter = parts.getOrNull(5)?.takeIf { it.isNotEmpty() }
                    )
                } else null
            }
        } catch (e: Exception) {
            DefaultMappings.DEFAULTS
        }
    }
}
```

---

## 7. 核心模組實作

### 7.1 GestureProcessor.kt (重構)

```kotlin
package com.example.facenavi.core.gesture

import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureCategory
import com.example.facenavi.domain.model.TriggerType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 手勢處理器
 *
 * 職責：
 * 1. 分析 blendshapes 數值
 * 2. 偵測手勢
 * 3. 處理防抖動
 * 4. 區分瞬間/持續觸發
 */
@Singleton
class GestureProcessor @Inject constructor(
    private val eyeControlModeManager: EyeControlModeManager
) {
    // 偵測到的手勢事件
    private val _gestureFlow = MutableSharedFlow<FaceGesture>(replay = 0)
    val gestureFlow: SharedFlow<FaceGesture> = _gestureFlow

    // 即時 blendshapes 數值（供測試畫面使用）
    private val _blendshapesFlow = MutableStateFlow<Map<String, Float>>(emptyMap())
    val blendshapesFlow: StateFlow<Map<String, Float>> = _blendshapesFlow

    // 當前偵測到的手勢（UI 顯示用）
    private val _currentGesture = MutableStateFlow(FaceGesture.NONE)
    val currentGesture: StateFlow<FaceGesture> = _currentGesture

    // 閾值設定
    private var thresholds = GestureThresholds.DEFAULT

    // 防抖動：記錄每個手勢的最後觸發時間
    private val gestureCooldowns = mutableMapOf<FaceGesture, Long>()

    // 持續觸發：記錄正在持續中的手勢
    private val continuousGestures = mutableSetOf<FaceGesture>()

    fun updateThresholds(newThresholds: GestureThresholds) {
        thresholds = newThresholds
    }

    /**
     * 處理臉部資料
     */
    fun processGesture(faceData: FaceData) {
        val blendshapes = faceData.blendshapes
        _blendshapesFlow.value = blendshapes

        // 偵測所有手勢
        val detectedGestures = detectGestures(blendshapes)

        // 過濾：眼睛方向類只在眼睛控制模式下才觸發
        val filteredGestures = detectedGestures.filter { gesture ->
            if (gesture.category == GestureCategory.EYE_DIRECTION) {
                eyeControlModeManager.isActive.value
            } else {
                true
            }
        }

        // 處理觸發
        filteredGestures.forEach { gesture ->
            handleGestureTrigger(gesture)
        }

        // 更新當前手勢
        _currentGesture.value = filteredGestures.firstOrNull() ?: FaceGesture.NONE

        // 重置眼睛控制模式計時器
        if (filteredGestures.any { it.category == GestureCategory.EYE_DIRECTION }) {
            eyeControlModeManager.resetAutoCloseTimer()
        }
    }

    /**
     * 偵測所有符合條件的手勢
     */
    private fun detectGestures(blendshapes: Map<String, Float>): List<FaceGesture> {
        val detected = mutableListOf<FaceGesture>()

        // 逐一檢查每個手勢
        FaceGesture.entries.forEach { gesture ->
            if (gesture == FaceGesture.NONE || gesture == FaceGesture.DWELL) return@forEach

            val isTriggered = checkGestureTriggered(gesture, blendshapes)
            if (isTriggered) {
                detected.add(gesture)
            }
        }

        return detected
    }

    /**
     * 檢查特定手勢是否被觸發
     */
    private fun checkGestureTriggered(
        gesture: FaceGesture,
        blendshapes: Map<String, Float>
    ): Boolean {
        val threshold = thresholds.getThreshold(gesture)

        return when (gesture) {
            // 雙眼眨眼：兩眼都要超過閾值
            FaceGesture.BLINK_BOTH -> {
                val left = blendshapes["eyeBlinkLeft"] ?: 0f
                val right = blendshapes["eyeBlinkRight"] ?: 0f
                left > threshold && right > threshold
            }

            // 單眼眨眼：只有一眼超過閾值
            FaceGesture.BLINK_LEFT -> {
                val left = blendshapes["eyeBlinkLeft"] ?: 0f
                val right = blendshapes["eyeBlinkRight"] ?: 0f
                left > threshold && right < threshold
            }
            FaceGesture.BLINK_RIGHT -> {
                val left = blendshapes["eyeBlinkLeft"] ?: 0f
                val right = blendshapes["eyeBlinkRight"] ?: 0f
                right > threshold && left < threshold
            }

            // 眼睛方向類：雙眼都要符合
            FaceGesture.LOOK_UP -> {
                val left = blendshapes["eyeLookUpLeft"] ?: 0f
                val right = blendshapes["eyeLookUpRight"] ?: 0f
                left > threshold && right > threshold
            }
            FaceGesture.LOOK_DOWN -> {
                val left = blendshapes["eyeLookDownLeft"] ?: 0f
                val right = blendshapes["eyeLookDownRight"] ?: 0f
                left > threshold && right > threshold
            }
            FaceGesture.LOOK_LEFT -> {
                val outLeft = blendshapes["eyeLookOutLeft"] ?: 0f
                val inRight = blendshapes["eyeLookInRight"] ?: 0f
                outLeft > threshold && inRight > threshold
            }
            FaceGesture.LOOK_RIGHT -> {
                val inLeft = blendshapes["eyeLookInLeft"] ?: 0f
                val outRight = blendshapes["eyeLookOutRight"] ?: 0f
                inLeft > threshold && outRight > threshold
            }
            FaceGesture.SQUINT -> {
                val left = blendshapes["eyeSquintLeft"] ?: 0f
                val right = blendshapes["eyeSquintRight"] ?: 0f
                left > threshold && right > threshold
            }
            FaceGesture.WIDE_EYES -> {
                val left = blendshapes["eyeWideLeft"] ?: 0f
                val right = blendshapes["eyeWideRight"] ?: 0f
                left > threshold && right > threshold
            }

            // 嘴巴類
            FaceGesture.MOUTH_OPEN -> (blendshapes["jawOpen"] ?: 0f) > threshold
            FaceGesture.MOUTH_PUCKER -> (blendshapes["mouthPucker"] ?: 0f) > threshold
            FaceGesture.MOUTH_LEFT -> (blendshapes["mouthLeft"] ?: 0f) > threshold
            FaceGesture.MOUTH_RIGHT -> (blendshapes["mouthRight"] ?: 0f) > threshold
            FaceGesture.MOUTH_SMILE_LEFT -> (blendshapes["mouthSmileLeft"] ?: 0f) > threshold
            FaceGesture.MOUTH_SMILE_RIGHT -> (blendshapes["mouthSmileRight"] ?: 0f) > threshold

            // 眉毛類
            FaceGesture.EYEBROW_LEFT -> (blendshapes["browOuterUpLeft"] ?: 0f) > threshold
            FaceGesture.EYEBROW_RIGHT -> (blendshapes["browOuterUpRight"] ?: 0f) > threshold

            // 其他類
            FaceGesture.CHEEK_PUFF -> (blendshapes["cheekPuff"] ?: 0f) > threshold
            FaceGesture.TONGUE_OUT -> (blendshapes["tongueOut"] ?: 0f) > threshold

            else -> false
        }
    }

    /**
     * 處理手勢觸發（區分瞬間/持續）
     */
    private fun handleGestureTrigger(gesture: FaceGesture) {
        when (gesture.triggerType) {
            TriggerType.INSTANT -> {
                // 瞬間觸發：檢查冷卻時間
                if (canTriggerInstantGesture(gesture)) {
                    gestureCooldowns[gesture] = System.currentTimeMillis()
                    _gestureFlow.tryEmit(gesture)
                }
            }
            TriggerType.CONTINUOUS -> {
                // 持續觸發：標記為進行中並發送事件
                if (!continuousGestures.contains(gesture)) {
                    continuousGestures.add(gesture)
                }
                _gestureFlow.tryEmit(gesture)
            }
        }
    }

    private fun canTriggerInstantGesture(gesture: FaceGesture): Boolean {
        val lastTrigger = gestureCooldowns[gesture] ?: 0L
        val cooldown = thresholds.cooldownMs
        return System.currentTimeMillis() - lastTrigger >= cooldown
    }
}
```

### 7.2 GestureThresholds.kt

```kotlin
package com.example.facenavi.core.gesture

import com.example.facenavi.domain.model.FaceGesture

/**
 * 手勢偵測閾值設定
 *
 * 所有閾值範圍為 0.0 ~ 1.0
 * 可在設定中讓使用者調整
 */
data class GestureThresholds(
    // 眼睛眨眼
    val blinkThreshold: Float = 0.5f,

    // 眼睛方向
    val eyeDirectionThreshold: Float = 0.4f,
    val squintThreshold: Float = 0.5f,
    val eyeWideThreshold: Float = 0.5f,

    // 嘴巴
    val mouthOpenThreshold: Float = 0.5f,
    val mouthPuckerThreshold: Float = 0.5f,
    val mouthSideThreshold: Float = 0.4f,
    val smileThreshold: Float = 0.6f,

    // 眉毛
    val eyebrowThreshold: Float = 0.4f,

    // 其他
    val cheekPuffThreshold: Float = 0.5f,
    val tongueOutThreshold: Float = 0.5f,

    // 防抖動
    val cooldownMs: Long = 500L
) {
    companion object {
        val DEFAULT = GestureThresholds()
    }

    /**
     * 根據手勢取得對應閾值
     */
    fun getThreshold(gesture: FaceGesture): Float {
        return when (gesture) {
            FaceGesture.BLINK_LEFT, FaceGesture.BLINK_RIGHT, FaceGesture.BLINK_BOTH ->
                blinkThreshold

            FaceGesture.LOOK_UP, FaceGesture.LOOK_DOWN, FaceGesture.LOOK_LEFT, FaceGesture.LOOK_RIGHT ->
                eyeDirectionThreshold

            FaceGesture.SQUINT -> squintThreshold
            FaceGesture.WIDE_EYES -> eyeWideThreshold

            FaceGesture.MOUTH_OPEN -> mouthOpenThreshold
            FaceGesture.MOUTH_PUCKER -> mouthPuckerThreshold
            FaceGesture.MOUTH_LEFT, FaceGesture.MOUTH_RIGHT -> mouthSideThreshold
            FaceGesture.MOUTH_SMILE_LEFT, FaceGesture.MOUTH_SMILE_RIGHT -> smileThreshold

            FaceGesture.EYEBROW_LEFT, FaceGesture.EYEBROW_RIGHT -> eyebrowThreshold

            FaceGesture.CHEEK_PUFF -> cheekPuffThreshold
            FaceGesture.TONGUE_OUT -> tongueOutThreshold

            else -> 0.5f
        }
    }
}
```

### 7.3 ActionExecutor.kt

```kotlin
package com.example.facenavi.core.action

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import com.example.facenavi.domain.model.SystemAction

/**
 * 操作執行器
 *
 * 二次開發指南：
 * 新增操作時，在 execute() 方法加入對應的 case 處理
 */
class ActionExecutor(
    private val service: AccessibilityService,
    private val context: Context
) {
    private val handler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    /**
     * 執行操作
     *
     * @param action 要執行的操作
     * @param x 游標 X 座標（部分操作需要）
     * @param y 游標 Y 座標（部分操作需要）
     * @param parameter 額外參數（如 App 包名）
     */
    fun execute(action: SystemAction, x: Float, y: Float, parameter: String? = null) {
        when (action) {
            // === 基本操作 ===
            SystemAction.CLICK -> performClick(x, y)
            SystemAction.DOUBLE_CLICK -> performDoubleClick(x, y)
            SystemAction.LONG_PRESS -> performLongPress(x, y)

            // === 滾動操作 ===
            SystemAction.SCROLL_UP -> performScroll(x, y, 0f, -500f)
            SystemAction.SCROLL_DOWN -> performScroll(x, y, 0f, 500f)
            SystemAction.SCROLL_LEFT -> performScroll(x, y, -500f, 0f)
            SystemAction.SCROLL_RIGHT -> performScroll(x, y, 500f, 0f)

            // === 導航操作 ===
            SystemAction.HOME -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            SystemAction.BACK -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            SystemAction.RECENTS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            SystemAction.NOTIFICATIONS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            SystemAction.QUICK_SETTINGS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)

            // === 媒體控制 ===
            SystemAction.MEDIA_PLAY_PAUSE -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            SystemAction.MEDIA_NEXT -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            SystemAction.MEDIA_PREVIOUS -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            SystemAction.MEDIA_FAST_FORWARD -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)
            SystemAction.MEDIA_REWIND -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_REWIND)
            SystemAction.VOLUME_UP -> audioManager.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
            SystemAction.VOLUME_DOWN -> audioManager.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)

            // === 系統操作 ===
            SystemAction.TAKE_SCREENSHOT -> {
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                }
            }
            SystemAction.LOCK_SCREEN -> {
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                }
            }
            SystemAction.POWER_DIALOG -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            SystemAction.SPLIT_SCREEN -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)

            // === 游標控制 (由 OverlayService 處理) ===
            SystemAction.PAUSE_CURSOR -> { /* 由 OverlayService 處理 */ }
            SystemAction.RESET_CENTER -> { /* 由 OverlayService 處理 */ }

            // === 模式控制 (由 EyeControlModeManager 處理) ===
            SystemAction.TOGGLE_EYE_CONTROL_MODE -> { /* 由 GestureProcessor 處理 */ }

            // === App 啟動 ===
            SystemAction.LAUNCH_APP -> parameter?.let { launchApp(it) }

            SystemAction.NONE -> { /* no-op */ }
        }
    }

    // ==================== 私有方法 ====================

    private fun performClick(x: Float, y: Float) {
        val path = Path().apply {
            moveTo(x, y)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
            .build()
        service.dispatchGesture(gesture, null, null)
    }

    private fun performDoubleClick(x: Float, y: Float) {
        performClick(x, y)
        handler.postDelayed({ performClick(x, y) }, 100)
    }

    private fun performLongPress(x: Float, y: Float) {
        val path = Path().apply {
            moveTo(x, y)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 500))
            .build()
        service.dispatchGesture(gesture, null, null)
    }

    private fun performScroll(x: Float, y: Float, dx: Float, dy: Float) {
        val path = Path().apply {
            moveTo(x, y)
            lineTo(x + dx, y + dy)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()
        service.dispatchGesture(gesture, null, null)
    }

    private fun dispatchMediaKey(keyCode: Int) {
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private fun launchApp(packageName: String) {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            intent?.let {
                it.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(it)
            }
        } catch (e: Exception) {
            // App 不存在或無法啟動
        }
    }
}
```

---

## 8. UI 畫面設計

### 8.1 新增路由

```kotlin
// Screen.kt
sealed class Screen(val route: String) {
    // ... 現有路由 ...
    object GestureMapping : Screen("gesture_mapping")
    object GestureTest : Screen("gesture_test")
    object AddMapping : Screen("add_mapping")
}
```

### 8.2 GestureMappingScreen 設計

```
┌─────────────────────────────────────────────────────────────┐
│  ← 手勢映射設定                                    [重置]    │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  👁️ 雙眼眨眼                                        │   │
│  │  → 單擊                                    [開關]   │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  👄 張嘴                                            │   │
│  │  → 返回                                    [開關]   │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  👅 吐舌頭                                          │   │
│  │  → 切換眼睛控制模式                        [開關]   │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  👆 眼睛看上 (眼睛控制模式)                          │   │
│  │  → 向上滾動                                [開關]   │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ... 更多映射 ...                                           │
│                                                             │
│                      ＋ 新增映射                             │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

### 8.3 GestureTestScreen 設計

```
┌─────────────────────────────────────────────────────────────┐
│  ← 手勢測試                                                 │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  偵測到的手勢: 👁️ 雙眼眨眼                          │   │
│  │  對應動作: 單擊                                     │   │
│  │  眼睛控制模式: 關閉                                 │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ─────────────── Blendshapes 數值 ───────────────          │
│                                                             │
│  eyeBlinkLeft      ████████░░  0.82                        │
│  eyeBlinkRight     ████████░░  0.79                        │
│  eyeLookUpLeft     ██░░░░░░░░  0.18                        │
│  eyeLookUpRight    ██░░░░░░░░  0.19                        │
│  eyeLookDownLeft   █░░░░░░░░░  0.08                        │
│  eyeLookDownRight  █░░░░░░░░░  0.09                        │
│  jawOpen           ██░░░░░░░░  0.21                        │
│  mouthSmileLeft    ███░░░░░░░  0.34                        │
│  mouthSmileRight   ███░░░░░░░  0.31                        │
│  cheekPuff         █░░░░░░░░░  0.12                        │
│  tongueOut         █░░░░░░░░░  0.05                        │
│  ... (可滾動)                                               │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

---

## 9. 二次開發指南

### 9.1 新增手勢

1. **在 `FaceGesture.kt` 加入新枚舉值**
   ```kotlin
   NEW_GESTURE(
       displayName = "新手勢",
       description = "描述",
       category = GestureCategory.OTHER,
       triggerType = TriggerType.INSTANT,
       requiredBlendshapes = listOf("blendshapeName"),
       defaultThreshold = 0.5f
   ),
   ```

2. **在 `GestureProcessor.checkGestureTriggered()` 加入偵測邏輯**
   ```kotlin
   FaceGesture.NEW_GESTURE -> (blendshapes["blendshapeName"] ?: 0f) > threshold
   ```

3. **在 `GestureThresholds.kt` 加入閾值設定**（如需自訂閾值）

### 9.2 新增操作

1. **在 `SystemAction.kt` 加入新枚舉值**
   ```kotlin
   NEW_ACTION(
       displayName = "新操作",
       description = "描述",
       category = ActionCategory.SYSTEM,
       minApiLevel = 26
   ),
   ```

2. **在 `ActionExecutor.execute()` 加入執行邏輯**
   ```kotlin
   SystemAction.NEW_ACTION -> {
       // 執行邏輯
   }
   ```

### 9.3 MediaPipe Blendshapes 完整列表 (52 個)

| 類別 | Blendshape 名稱 |
|------|-----------------|
| **眼睛 (14)** | `eyeBlinkLeft`, `eyeBlinkRight`, `eyeLookDownLeft`, `eyeLookDownRight`, `eyeLookInLeft`, `eyeLookInRight`, `eyeLookOutLeft`, `eyeLookOutRight`, `eyeLookUpLeft`, `eyeLookUpRight`, `eyeSquintLeft`, `eyeSquintRight`, `eyeWideLeft`, `eyeWideRight` |
| **眉毛 (5)** | `browDownLeft`, `browDownRight`, `browInnerUp`, `browOuterUpLeft`, `browOuterUpRight` |
| **鼻子 (2)** | `noseSneerLeft`, `noseSneerRight` |
| **臉頰 (3)** | `cheekPuff`, `cheekSquintLeft`, `cheekSquintRight` |
| **嘴巴 (24)** | `jawForward`, `jawLeft`, `jawOpen`, `jawRight`, `mouthClose`, `mouthDimpleLeft`, `mouthDimpleRight`, `mouthFrownLeft`, `mouthFrownRight`, `mouthFunnel`, `mouthLeft`, `mouthLowerDownLeft`, `mouthLowerDownRight`, `mouthPressLeft`, `mouthPressRight`, `mouthPucker`, `mouthRight`, `mouthRollLower`, `mouthRollUpper`, `mouthShrugLower`, `mouthShrugUpper`, `mouthSmileLeft`, `mouthSmileRight`, `mouthStretchLeft`, `mouthStretchRight`, `mouthUpperUpLeft`, `mouthUpperUpRight` |
| **舌頭 (1)** | ~~`tongueOut`~~ **不可用** - MediaPipe 實際上不輸出此 blendshape |

### 9.4 AccessibilityService 全域操作完整列表

| 常數 | API | 說明 |
|------|-----|------|
| `GLOBAL_ACTION_BACK` | 16 | 返回 |
| `GLOBAL_ACTION_HOME` | 16 | 主畫面 |
| `GLOBAL_ACTION_RECENTS` | 16 | 最近應用 |
| `GLOBAL_ACTION_NOTIFICATIONS` | 16 | 通知面板 |
| `GLOBAL_ACTION_QUICK_SETTINGS` | 17 | 快速設定 |
| `GLOBAL_ACTION_POWER_DIALOG` | 21 | 電源選單 |
| `GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN` | 24 | 分割畫面 |
| `GLOBAL_ACTION_LOCK_SCREEN` | 28 | 鎖定螢幕 |
| `GLOBAL_ACTION_TAKE_SCREENSHOT` | 28 | 截圖 |
| `GLOBAL_ACTION_KEYCODE_HEADSETHOOK` | 31 | 耳機按鈕 |
| `GLOBAL_ACTION_ACCESSIBILITY_BUTTON` | 31 | 無障礙按鈕 |
| `GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE` | 31 | 收起通知 |
| `GLOBAL_ACTION_DPAD_*` | 34 | 方向鍵模擬 |

---

## 10. API 接口參考

### 10.1 GestureProcessor

```kotlin
interface IGestureProcessor {
    val gestureFlow: SharedFlow<FaceGesture>
    val blendshapesFlow: StateFlow<Map<String, Float>>
    val currentGesture: StateFlow<FaceGesture>

    fun processGesture(faceData: FaceData)
    fun updateThresholds(thresholds: GestureThresholds)
}
```

### 10.2 GestureMappingRepository

```kotlin
interface IGestureMappingRepository {
    val mappingsFlow: Flow<List<GestureMapping>>

    suspend fun getMappings(): List<GestureMapping>
    suspend fun saveMappings(mappings: List<GestureMapping>)
    suspend fun addMapping(mapping: GestureMapping)
    suspend fun updateMapping(mapping: GestureMapping)
    suspend fun deleteMapping(id: String)
    suspend fun resetToDefaults()

    fun getActionForGesture(
        gesture: FaceGesture,
        mappings: List<GestureMapping>
    ): Pair<SystemAction, String?>
}
```

### 10.3 EyeControlModeManager

```kotlin
interface IEyeControlModeManager {
    val isActive: StateFlow<Boolean>

    fun toggle()
    fun activate()
    fun deactivate()
    fun resetAutoCloseTimer()
}
```

### 10.4 ActionExecutor

```kotlin
interface IActionExecutor {
    fun execute(
        action: SystemAction,
        x: Float,
        y: Float,
        parameter: String? = null
    )
}
```

---

## 11. 檔案清單

### 11.1 需要新增的檔案

| 檔案 | 路徑 | 說明 |
|------|------|------|
| `GestureCategory.kt` | `domain/model/` | 手勢分類枚舉 |
| `TriggerType.kt` | `domain/model/` | 觸發類型枚舉 |
| `ActionCategory.kt` | `domain/model/` | 操作分類枚舉 |
| `GestureMapping.kt` | `domain/model/` | 映射資料模型 |
| `GestureThresholds.kt` | `core/gesture/` | 閾值設定 |
| `EyeControlModeManager.kt` | `core/gesture/` | 眼睛控制模式管理 |
| `ActionExecutor.kt` | `core/action/` | 操作執行器 |
| `DefaultMappings.kt` | `data/` | 預設映射 |
| `GestureMappingRepository.kt` | `data/repository/` | 映射資料庫 |
| `GestureMappingScreen.kt` | `ui/settings/` | 映射設定畫面 |
| `GestureMappingViewModel.kt` | `ui/settings/` | 映射設定 ViewModel |
| `GestureTestScreen.kt` | `ui/settings/` | 手勢測試畫面 |
| `GestureTestViewModel.kt` | `ui/settings/` | 測試 ViewModel |
| `AddMappingScreen.kt` | `ui/settings/` | 新增映射畫面 |
| `AddMappingViewModel.kt` | `ui/settings/` | 新增映射 ViewModel |

### 11.2 需要修改的檔案

| 檔案 | 修改內容 |
|------|----------|
| `FaceGesture.kt` | 完全重寫，加入新手勢 |
| `SystemAction.kt` | 完全重寫，加入新操作 |
| `GestureProcessor.kt` | 重構，支援更多手勢 |
| `FaceNaviAccessibilityService.kt` | 整合 ActionExecutor |
| `OverlayService.kt` | 整合 GestureMappingRepository |
| `Screen.kt` | 新增路由 |
| `FaceNaviNavGraph.kt` | 新增導航 |
| `SettingsScreen.kt` | 新增入口按鈕 |
| `CursorOverlay.kt` | 支援眼睛控制模式外觀 |

---

## 12. 測試要點

### 12.1 功能測試

- [ ] 所有 20 種手勢都能正確偵測
- [ ] 所有 27 種操作都能正確執行
- [ ] 眼睛控制模式正常啟動/關閉
- [ ] 眼睛方向手勢只在模式啟動時觸發
- [ ] 3 秒無動作自動關閉眼睛控制模式
- [ ] 映射規則可以正確儲存/載入
- [ ] 新增/編輯/刪除映射正常運作
- [ ] 重置為預設正常運作
- [ ] App 啟動功能正常

### 12.2 邊界測試

- [ ] 同時偵測多個手勢時只觸發優先順序最高的
- [ ] 防抖動機制正常（500ms 內不重複觸發）
- [ ] 持續觸發手勢可以持續執行操作
- [ ] API 28 以下裝置不顯示截圖/鎖屏選項

### 12.3 UI 測試

- [ ] 所有文字顯示繁體中文
- [ ] 手勢測試畫面數值即時更新
- [ ] 眼睛控制模式時游標外觀改變

---

## 版本歷史

| 版本 | 日期 | 說明 |
|------|------|------|
| 1.0 | 2024-12-05 | 初版規格 |
| 2.0 | 2024-12-06 | 完整重寫：20 手勢、27 操作、眼睛控制模式 |

---

**文件維護者**: FaceNavi Team
**最後更新**: 2024-12-06
