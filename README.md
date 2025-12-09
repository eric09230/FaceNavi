# FaceNavi - 臉部游標控制系統

> 基於 MediaPipe 與無障礙服務的 Android 非接觸式操作系統

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-green.svg)](https://www.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin-blue.svg)](https://kotlinlang.org)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Clean-orange.svg)](https://developer.android.com/topic/architecture)

---

## 📱 專案簡介

FaceNavi 是一款為肢體障礙者設計的 Android 無障礙應用，透過臉部動作控制手機游標，實現免手觸控操作。

### 核心功能
- ✅ **頭部姿態控制** - 頭部左右/上下移動控制游標
- ✅ **手勢識別** - 眨眼點擊、張嘴返回
- ✅ **懸浮游標** - 即時顯示游標位置
- ✅ **全域點擊** - 透過無障礙服務實現系統級操作
- ✅ **停留點擊** - 游標停留自動點擊 (Phase 2 已完成)
- ✅ **iOS 風格 UI** - 現代科技美學設計 (Phase 2 已完成)
- ✅ **設定持久化** - DataStore 響應式設定 (Phase 2 已完成)
- 🔜 **校正引導** - 個人化校正流程 (Phase 4)

---

## 🏗️ 技術架構

### 技術棧
| 類別 | 技術 |
|------|------|
| 語言 | Kotlin |
| UI | Jetpack Compose + Material 3 |
| 視覺識別 | Google MediaPipe Face Landmarker |
| 相機 | CameraX |
| 依賴注入 | Hilt |
| 非同步 | Kotlin Coroutines + Flow |
| 系統權限 | AccessibilityService API |

### 架構模式
- **MVVM + Clean Architecture**
- **單向數據流 (Unidirectional Data Flow)**
- **依賴注入 (Dependency Injection)**

```
┌─────────────────────────────────────────┐
│        Presentation Layer (UI)          │
│  - MainActivity (Compose)               │
│  - CursorOverlay (Compose)              │
└─────────────────┬───────────────────────┘
                  │
┌─────────────────▼───────────────────────┐
│          Domain Layer                   │
│  - FaceData, CursorPosition             │
│  - SystemAction, FaceGesture            │
└─────────────────┬───────────────────────┘
                  │
┌─────────────────▼───────────────────────┐
│           Core Layer                    │
│  - FaceDetector (MediaPipe)             │
│  - CursorController (座標映射)           │
│  - GestureProcessor (手勢識別)           │
└─────────────────┬───────────────────────┘
                  │
┌─────────────────▼───────────────────────┐
│          Data Layer                     │
│  - CameraSource (CameraX)               │
└─────────────────────────────────────────┘
```

---

## 🚀 快速開始

### 前置需求
- Android Studio Hedgehog (2023.1.1+)
- JDK 11+
- Android 8.0 (API 26+) 測試裝置
- 前置相機

### 安裝步驟

#### 1. 克隆專案
```bash
git clone https://github.com/your-repo/FaceNavi.git
cd FaceNavi
```

#### 2. 下載 MediaPipe 模型文件
```bash
# 下載模型 (~25MB)
curl -O https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/latest/face_landmarker.task

# 移動到 assets 目錄
mkdir -p app/src/main/assets
mv face_landmarker.task app/src/main/assets/
```

#### 3. 設定 JAVA_HOME (Windows)
```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
```

#### 4. 編譯專案
```bash
./gradlew build
```

#### 5. 安裝到裝置
```bash
./gradlew installDebug
adb shell am start -n com.example.facenavi/.MainActivity
```

---

## 📖 使用說明

### 授予權限
FaceNavi 需要三個權限：

1. **相機權限** 📷
   - 用途: 臉部偵測
   - 在應用中點擊「相機權限」→「授權」

2. **懸浮視窗權限** 🔲
   - 用途: 顯示游標
   - 在設定中開啟「FaceNavi」的懸浮視窗權限

3. **無障礙服務** ♿
   - 用途: 全域點擊
   - 在無障礙設定中啟用「FaceNavi」

### 基本操作

| 動作 | 效果 |
|------|------|
| 頭部左右轉 | 游標 X 軸移動 |
| 頭部上下點 | 游標 Y 軸移動 |
| 雙眼眨眼 | 執行點擊 |
| 張嘴 | 返回鍵 |

---

## 📂 專案文檔

| 文檔 | 說明 |
|------|------|
| [IMPLEMENTATION_STATUS.md](./IMPLEMENTATION_STATUS.md) | 實作狀態、開發指南、Bug 修復紀錄 |
| [project.md](./project.md) | 技術架構設計書 v2.1 (含測試與部署) |
| [UI_DESIGN_GUIDE.md](./UI_DESIGN_GUIDE.md) | iOS 風格 UI 設計指南與程式碼範例 |

---

## 🛠️ 開發者指南

### 專案結構
```
app/src/main/java/com/example/facenavi/
├── FaceNaviApplication.kt          # Hilt Application
├── MainActivity.kt                  # 主 Activity
│
├── di/                              # 依賴注入
│   ├── AppModule.kt
│   └── VisionModule.kt
│
├── domain/model/                    # 領域模型
│   ├── FaceData.kt
│   ├── CursorPosition.kt
│   └── ...
│
├── core/                            # 核心邏輯
│   ├── vision/
│   │   ├── FaceDetector.kt
│   │   └── MediaPipeFaceDetector.kt
│   ├── cursor/
│   │   ├── CursorController.kt
│   │   └── OneEuroFilter.kt
│   └── gesture/
│       └── GestureProcessor.kt
│
├── data/source/camera/              # 資料來源
│   ├── CameraSource.kt
│   └── CameraSourceImpl.kt
│
├── service/                         # Android 服務
│   ├── OverlayService.kt
│   └── FaceNaviAccessibilityService.kt
│
└── ui/                              # UI 層
    ├── theme/
    └── overlay/
        └── CursorOverlay.kt
```

### 除錯技巧

#### 查看即時日誌
```bash
adb logcat | grep -E "FaceNavi|MediaPipe|Exception"
```

#### 使用 scrcpy 螢幕鏡像
```bash
scrcpy
```

#### 檢查服務狀態
```bash
# 檢查 OverlayService
adb shell dumpsys activity services | grep OverlayService

# 檢查無障礙服務
adb shell settings get secure enabled_accessibility_services
```

---

## 🐛 已知問題與修復

### 2024-12-04 修復項目

#### ✅ MediaPipeFaceDetector.kt 編譯錯誤
- **問題**: MediaPipe API Optional 處理錯誤
- **修復**: 正確使用 `isPresent` 與 `get()` 方法

#### ✅ OverlayService.kt Import 錯誤
- **問題**: 錯誤的 `ViewTreeLifecycleOwner` import
- **修復**: 移除錯誤的 import 語句

#### ✅ MainActivity.kt 權限狀態不更新
- **問題**: Compose UI 無法響應權限變更
- **修復**: 添加 `permissionCheckTrigger` 機制

詳見 [IMPLEMENTATION_STATUS.md](./IMPLEMENTATION_STATUS.md#已知-bug-修復紀錄)

---

## 🎨 UI 設計

FaceNavi 採用 **iOS 風格 × 現代科技美學**：

- **Glassmorphism** - 毛玻璃質感
- **Dark Mode** - 深灰背景 + 霓虹藍/綠
- **Rounded Corners** - 大圓角卡片式設計
- **Visual Feedback** - 清晰的狀態指示

完整設計規範與程式碼範例見 [UI_DESIGN_GUIDE.md](./UI_DESIGN_GUIDE.md)

---

## 🗺️ 開發路線圖

### Phase 1: MVP ✅ (已完成)
- [x] CameraX 接入
- [x] MediaPipe 臉部偵測
- [x] 基礎游標控制
- [x] 眨眼/張嘴手勢
- [x] 無障礙服務點擊

### Phase 2: 進階控制 ✅ (已完成 2024-12-04)
- [x] 停留點擊 (Dwell Click)
- [x] 長寬比適配
- [x] 可調整靈敏度參數
- [x] 設定持久化 (DataStore)
- [x] iOS 風格 UI 重新設計
- [x] Navigation 三畫面架構
- [x] Dashboard 與 Settings 畫面

### Phase 3: 穩健性 📅 (計劃中)
- [ ] 物理按鍵緊急停止
- [ ] 電話來電自動暫停
- [ ] 螢幕鎖定處理
- [ ] 熱管理 (Thermal Throttling)

### Phase 4: 使用者體驗 📅 (計劃中)
- [ ] 校正引導精靈
- [ ] iOS 風格 UI 重新設計
- [ ] 手勢自定義 UI
- [ ] 停留進度條動畫

---

## 🤝 貢獻指南

歡迎提交 Issue 或 Pull Request！

### 開發流程
1. Fork 本專案
2. 建立功能分支 (`git checkout -b feature/AmazingFeature`)
3. 提交變更 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 開啟 Pull Request

### 程式碼風格
- 遵循 [Kotlin Coding Conventions](https://kotlinlang.org/docs/coding-conventions.html)
- 使用 ktlint 格式化程式碼
- 提交前執行 `./gradlew build` 確保編譯通過

---

## 📄 授權

本專案採用 MIT License - 詳見 [LICENSE](LICENSE) 文件

---

## 🙏 致謝

- [Google MediaPipe](https://developers.google.com/mediapipe) - 臉部偵測技術
- [CameraX](https://developer.android.com/training/camerax) - 相機 API
- [Jetpack Compose](https://developer.android.com/jetpack/compose) - 現代 UI 工具包
- [Hilt](https://dagger.dev/hilt/) - 依賴注入框架

---

## 📞 聯絡方式

- **專案維護者**: FaceNavi Team
- **Email**: contact@facenavi.app
- **Issue Tracker**: [GitHub Issues](https://github.com/your-repo/FaceNavi/issues)

---

**最後更新**: 2024-12-04
**版本**: 1.1.0 (Phase 2 完成)
