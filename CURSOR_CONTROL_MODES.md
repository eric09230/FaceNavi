# FaceNavi 游標控制模式 - 實作規格書 v1.0

> **版本**: 1.0
> **最後更新**: 2024-12-08
> **目標**: 實作可切換的游標控制模式，提供多種精度與適用場景選擇

---

## 目錄

1. [概述](#1-概述)
2. [控制模式定義](#2-控制模式定義)
3. [系統架構](#3-系統架構)
4. [模式 A：優化 Head Pose](#4-模式-a優化-head-pose)
5. [模式 B：Landmark 直接計算](#5-模式-blandmark-直接計算)
6. [模式 D：3DDFA_V2 整合](#6-模式-d3ddfa_v2-整合)
7. [資料模型與設定持久化](#7-資料模型與設定持久化)
8. [UI 畫面設計](#8-ui-畫面設計)
9. [檔案清單與實作順序](#9-檔案清單與實作順序)
10. [測試要點](#10-測試要點)
11. [二次開發指南](#11-二次開發指南)

---

## 1. 概述

### 1.1 背景

目前 FaceNavi 使用 MediaPipe Face Landmarker 的 Head Pose（transformation matrix）來控制游標。根據臨床研究 [PMC](https://pmc.ncbi.nlm.nih.gov/articles/PMC9502716/)，MediaPipe 在大角度旋轉時精度會降低，而 3DDFA_V2 表現更穩定。

### 1.2 設計目標

| 目標 | 說明 |
|------|------|
| **多模式切換** | 使用者可在設定中選擇不同控制模式 |
| **向後兼容** | 現有模式作為預設選項保留 |
| **漸進式實作** | 先實作 A、B 模式，D 模式作為未來擴展 |
| **易於二次開發** | 使用策略模式，新增模式只需實作介面 |

### 1.3 功能範圍

| 模式 | 名稱 | 精度 | 複雜度 | 實作優先順序 |
|------|------|------|--------|--------------|
| **A** | 優化 Head Pose | 中等 | 低 | P0 (首先實作) |
| **B** | Landmark 直接計算 | 中高 | 中 | P1 (次要) |
| **D** | 3DDFA_V2 | 高 | 高 | P2 (未來擴展) |

---

## 2. 控制模式定義

### 2.1 CursorControlMode 枚舉

```kotlin
package com.example.facenavi.domain.model

/**
 * 游標控制模式枚舉
 *
 * 二次開發指南：
 * 1. 新增模式：加入新枚舉值
 * 2. 在 CursorControllerStrategy 加入對應實作
 * 3. 在 SettingsScreen 加入 UI 選項
 */
enum class CursorControlMode(
    val displayName: String,
    val description: String,
    val isExperimental: Boolean = false
) {
    HEAD_POSE_OPTIMIZED(
        displayName = "頭部追蹤（優化）",
        description = "使用 MediaPipe Head Pose，搭配優化的濾波與死區參數",
        isExperimental = false
    ),
    LANDMARK_DIRECT(
        displayName = "鼻尖追蹤",
        description = "直接追蹤鼻尖 landmark 位置，避開 Head Pose 內部計算誤差",
        isExperimental = false
    ),
    TDDDFA_V2(
        displayName = "3DDFA_V2（進階）",
        description = "使用 3DDFA_V2 模型進行高精度頭部姿態估計",
        isExperimental = true
    );

    companion object {
        fun getAvailableModes(): List<CursorControlMode> =
            entries.filter { !it.isExperimental || BuildConfig.ENABLE_EXPERIMENTAL }

        val DEFAULT = HEAD_POSE_OPTIMIZED
    }
}
```

### 2.2 模式比較表

| 特性 | HEAD_POSE_OPTIMIZED | LANDMARK_DIRECT | TDDDFA_V2 |
|------|---------------------|-----------------|-----------|
| **輸入來源** | MediaPipe transformation matrix | MediaPipe landmarks #1, #4 | 3DDFA_V2 模型 |
| **計算方式** | yaw/pitch 映射 | 鼻尖相對臉部中心偏移 | 外部模型推論 |
| **精度 (小角度)** | 高 | 高 | 最高 |
| **精度 (大角度)** | 中 | 中高 | 高 |
| **延遲** | 低 | 最低 | 中 |
| **電量消耗** | 低 | 最低 | 高 |
| **依賴** | MediaPipe | MediaPipe | 3DDFA_V2 (35MB+) |

---

## 3. 系統架構

### 3.1 策略模式架構

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        FaceNavi 游標控制架構                              │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  ┌──────────────────┐                                                   │
│  │ MediaPipeFace    │                                                   │
│  │ Detector         │                                                   │
│  └────────┬─────────┘                                                   │
│           │                                                              │
│           ↓                                                              │
│  ┌──────────────────┐                                                   │
│  │    FaceData      │ (landmarks, headPose, blendshapes)                │
│  └────────┬─────────┘                                                   │
│           │                                                              │
│           ↓                                                              │
│  ┌────────────────────────────────────────────────────────────────┐     │
│  │                    CursorController                             │     │
│  │  ┌────────────────────────────────────────────────────────┐    │     │
│  │  │              CursorControlStrategy (介面)               │    │     │
│  │  └────────────────────────────────────────────────────────┘    │     │
│  │           ↑                    ↑                    ↑          │     │
│  │  ┌────────┴────────┐  ┌───────┴───────┐  ┌─────────┴───────┐  │     │
│  │  │ HeadPoseStrategy │  │LandmarkStrategy│  │ TDDDFA_Strategy │  │     │
│  │  │   (模式 A)       │  │   (模式 B)     │  │   (模式 D)      │  │     │
│  │  └─────────────────┘  └───────────────┘  └─────────────────┘  │     │
│  └────────────────────────────────────────────────────────────────┘     │
│           │                                                              │
│           ↓                                                              │
│  ┌──────────────────┐    ┌──────────────────┐    ┌──────────────────┐  │
│  │  ResponseCurve   │ →  │  OneEuroFilter   │ →  │  TargetSnapper   │  │
│  └──────────────────┘    └──────────────────┘    └──────────────────┘  │
│           │                                                              │
│           ↓                                                              │
│  ┌──────────────────┐                                                   │
│  │ CursorPosition   │ → OverlayService                                  │
│  └──────────────────┘                                                   │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

### 3.2 資料流程

```
FaceData
    │
    ├─→ HeadPoseStrategy: faceData.headPose.yaw/pitch
    │       ↓
    │   normalizedInput (-1 ~ +1)
    │
    ├─→ LandmarkStrategy: faceData.landmarks[1] (鼻尖)
    │       ↓
    │   相對於 landmarks[4] (鼻樑中點) 計算偏移
    │       ↓
    │   normalizedInput (-1 ~ +1)
    │
    └─→ TDDDFAStrategy: 外部模型推論
            ↓
        normalizedInput (-1 ~ +1)

所有 Strategy 輸出統一格式:
NormalizedCursorInput(x: Float, y: Float)  // 範圍 -1 ~ +1
```

---

## 4. 模式 A：優化 Head Pose

### 4.1 優化項目

基於現有 `CursorController.kt` 的優化：

| 項目 | 現有值 | 優化值 | 說明 |
|------|--------|--------|------|
| **OneEuroFilter minCutoff** | 2.5 | 1.5~2.0 | 更平滑 |
| **OneEuroFilter beta** | 0.08 | 0.15~0.2 | 快速移動時更響應 |
| **有效角度範圍** | ±30° | ±15° | 限制在高精度範圍 |
| **多幀平均** | 無 | 3~5 幀 | 減少單幀噪音 |
| **異常值過濾** | 無 | 3σ 規則 | 丟棄異常數據 |

### 4.2 HeadPoseOptimizedStrategy.kt

```kotlin
package com.example.facenavi.core.cursor.strategy

import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.NormalizedCursorInput
import kotlin.math.abs

/**
 * 模式 A: 優化 Head Pose 策略
 *
 * 優化項目：
 * 1. 限制有效角度範圍在 ±15° 內
 * 2. 多幀平均（3 幀）減少噪音
 * 3. 異常值過濾（3σ 規則）
 * 4. 調整後的 OneEuroFilter 參數
 */
class HeadPoseOptimizedStrategy : CursorControlStrategy {

    // ============ 配置參數 ============

    /** 有效角度範圍（度） - 超出此範圍的精度會降低 */
    private val maxEffectiveAngle = 15f

    /** 多幀平均的幀數 */
    private val averageFrameCount = 3

    /** 異常值過濾的標準差倍數 */
    private val outlierSigma = 3.0f

    // ============ 狀態追蹤 ============

    /** 歷史 yaw 值（用於多幀平均） */
    private val yawHistory = ArrayDeque<Float>(averageFrameCount)

    /** 歷史 pitch 值（用於多幀平均） */
    private val pitchHistory = ArrayDeque<Float>(averageFrameCount)

    /** 歷史 yaw 的統計（用於異常值檢測） */
    private var yawMean = 0f
    private var yawStd = 0f

    /** 歷史 pitch 的統計（用於異常值檢測） */
    private var pitchMean = 0f
    private var pitchStd = 0f

    // ============ 校準資料 ============

    private var centerYaw = 0f
    private var centerPitch = 0f

    override fun processInput(faceData: FaceData): NormalizedCursorInput {
        val rawYaw = faceData.headPose.yaw
        val rawPitch = faceData.headPose.pitch

        // ====== 步驟 1: 異常值過濾 ======
        val filteredYaw = filterOutlier(rawYaw, yawMean, yawStd, yawHistory.lastOrNull() ?: rawYaw)
        val filteredPitch = filterOutlier(rawPitch, pitchMean, pitchStd, pitchHistory.lastOrNull() ?: rawPitch)

        // ====== 步驟 2: 更新歷史並計算多幀平均 ======
        updateHistory(filteredYaw, filteredPitch)
        val avgYaw = yawHistory.average().toFloat()
        val avgPitch = pitchHistory.average().toFloat()

        // ====== 步驟 3: 計算相對中心的偏移 ======
        val offsetYaw = avgYaw - centerYaw
        val offsetPitch = avgPitch - centerPitch

        // ====== 步驟 4: 正規化到 -1 ~ +1（限制在有效範圍內）======
        val normalizedX = (offsetYaw / maxEffectiveAngle).coerceIn(-1f, 1f)
        val normalizedY = (offsetPitch / maxEffectiveAngle).coerceIn(-1f, 1f)

        return NormalizedCursorInput(normalizedX, normalizedY)
    }

    override fun recenter(faceData: FaceData) {
        centerYaw = faceData.headPose.yaw
        centerPitch = faceData.headPose.pitch
        reset()
    }

    override fun reset() {
        yawHistory.clear()
        pitchHistory.clear()
        yawMean = 0f
        yawStd = 0f
        pitchMean = 0f
        pitchStd = 0f
    }

    override fun getModeName(): String = "頭部追蹤（優化）"

    // ============ 私有方法 ============

    private fun filterOutlier(value: Float, mean: Float, std: Float, lastValue: Float): Float {
        // 如果標準差太小，不進行過濾
        if (std < 0.1f) return value

        // 3σ 規則：超出 mean ± 3σ 視為異常值
        val deviation = abs(value - mean)
        return if (deviation > outlierSigma * std) {
            lastValue  // 使用上一個有效值
        } else {
            value
        }
    }

    private fun updateHistory(yaw: Float, pitch: Float) {
        // 更新 yaw 歷史
        if (yawHistory.size >= averageFrameCount) {
            yawHistory.removeFirst()
        }
        yawHistory.addLast(yaw)

        // 更新 pitch 歷史
        if (pitchHistory.size >= averageFrameCount) {
            pitchHistory.removeFirst()
        }
        pitchHistory.addLast(pitch)

        // 更新統計量（使用滾動計算）
        if (yawHistory.size >= 2) {
            yawMean = yawHistory.average().toFloat()
            yawStd = calculateStd(yawHistory, yawMean)
            pitchMean = pitchHistory.average().toFloat()
            pitchStd = calculateStd(pitchHistory, pitchMean)
        }
    }

    private fun calculateStd(values: Collection<Float>, mean: Float): Float {
        if (values.size < 2) return 0f
        val variance = values.map { (it - mean) * (it - mean) }.average().toFloat()
        return kotlin.math.sqrt(variance)
    }
}
```

### 4.3 OneEuroFilter 優化參數

```kotlin
// 模式 A 推薦的 OneEuroFilter 參數
data class OptimizedFilterParams(
    val minCutoff: Double = 1.8,    // 原 2.5，降低以獲得更平滑
    val beta: Double = 0.15,        // 原 0.08，提高快速移動響應
    val dCutoff: Double = 1.0       // 保持不變
)
```

---

## 5. 模式 B：Landmark 直接計算

### 5.1 設計概念

直接使用 MediaPipe 的 478 個 landmarks，計算鼻尖相對於臉部中心的偏移量，避開 Head Pose estimation 的內部計算誤差。

### 5.2 關鍵 Landmarks

MediaPipe Face Mesh 重要點位：

| 索引 | 名稱 | 用途 |
|------|------|------|
| **1** | 鼻尖 (Nose Tip) | 追蹤點 |
| **4** | 鼻樑中點 | 參考點 |
| **168** | 眉心 (Glabella) | 臉部中心參考 |
| **234** | 左臉頰外側 | 臉部寬度計算 |
| **454** | 右臉頰外側 | 臉部寬度計算 |
| **10** | 額頭頂部 | 臉部高度計算 |
| **152** | 下巴底部 | 臉部高度計算 |

### 5.3 LandmarkDirectStrategy.kt

```kotlin
package com.example.facenavi.core.cursor.strategy

import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.NormalizedCursorInput
import kotlin.math.abs

/**
 * 模式 B: Landmark 直接計算策略
 *
 * 使用鼻尖 (landmark #1) 相對於臉部中心的位移來控制游標
 * 避開 MediaPipe Head Pose 的內部計算誤差
 *
 * 優點：
 * - 直接使用原始數據，減少誤差累積
 * - 計算量更低
 * - 不受 Head Pose estimation 演算法限制
 *
 * 缺點：
 * - 需要額外的臉部尺寸正規化
 * - 遮擋時可能不穩定
 */
class LandmarkDirectStrategy : CursorControlStrategy {

    // ============ Landmark 索引常數 ============
    companion object {
        const val NOSE_TIP = 1              // 鼻尖
        const val NOSE_BRIDGE = 4           // 鼻樑中點
        const val GLABELLA = 168            // 眉心
        const val LEFT_CHEEK_OUTER = 234    // 左臉頰外側
        const val RIGHT_CHEEK_OUTER = 454   // 右臉頰外側
        const val FOREHEAD_TOP = 10         // 額頭頂部
        const val CHIN_BOTTOM = 152         // 下巴底部
    }

    // ============ 配置參數 ============

    /** 靈敏度倍數 */
    private var sensitivityX = 2.5f
    private var sensitivityY = 2.5f

    /** 多幀平均的幀數 */
    private val averageFrameCount = 3

    // ============ 狀態追蹤 ============

    /** 歷史 X 偏移值 */
    private val xHistory = ArrayDeque<Float>(averageFrameCount)

    /** 歷史 Y 偏移值 */
    private val yHistory = ArrayDeque<Float>(averageFrameCount)

    /** 校準時的鼻尖相對位置 */
    private var centerOffsetX = 0f
    private var centerOffsetY = 0f

    /** 校準時的臉部尺寸（用於正規化） */
    private var calibratedFaceWidth = 1f
    private var calibratedFaceHeight = 1f

    override fun processInput(faceData: FaceData): NormalizedCursorInput {
        val landmarks = faceData.landmarks

        // 安全檢查
        if (landmarks.size < 478) {
            return NormalizedCursorInput(0f, 0f)
        }

        // ====== 步驟 1: 取得關鍵點 ======
        val noseTip = landmarks[NOSE_TIP]
        val glabella = landmarks[GLABELLA]
        val leftCheek = landmarks[LEFT_CHEEK_OUTER]
        val rightCheek = landmarks[RIGHT_CHEEK_OUTER]
        val forehead = landmarks[FOREHEAD_TOP]
        val chin = landmarks[CHIN_BOTTOM]

        // ====== 步驟 2: 計算臉部尺寸（用於正規化）======
        val faceWidth = abs(leftCheek.x - rightCheek.x)
        val faceHeight = abs(forehead.y - chin.y)

        // 避免除以零
        if (faceWidth < 0.001f || faceHeight < 0.001f) {
            return NormalizedCursorInput(0f, 0f)
        }

        // ====== 步驟 3: 計算鼻尖相對於眉心的偏移（正規化到臉部尺寸）======
        val rawOffsetX = (noseTip.x - glabella.x) / faceWidth
        val rawOffsetY = (noseTip.y - glabella.y) / faceHeight

        // ====== 步驟 4: 減去中心偏移 ======
        val offsetX = rawOffsetX - centerOffsetX
        val offsetY = rawOffsetY - centerOffsetY

        // ====== 步驟 5: 更新歷史並計算多幀平均 ======
        updateHistory(offsetX, offsetY)
        val avgX = xHistory.average().toFloat()
        val avgY = yHistory.average().toFloat()

        // ====== 步驟 6: 套用靈敏度並正規化到 -1 ~ +1 ======
        // 鼻尖向左(負X) = 頭轉右 = 游標向右(正X)
        // 鼻尖向下(正Y) = 頭低下 = 游標向下(正Y)
        val normalizedX = (-avgX * sensitivityX).coerceIn(-1f, 1f)
        val normalizedY = (avgY * sensitivityY).coerceIn(-1f, 1f)

        return NormalizedCursorInput(normalizedX, normalizedY)
    }

    override fun recenter(faceData: FaceData) {
        val landmarks = faceData.landmarks
        if (landmarks.size < 478) return

        val noseTip = landmarks[NOSE_TIP]
        val glabella = landmarks[GLABELLA]
        val leftCheek = landmarks[LEFT_CHEEK_OUTER]
        val rightCheek = landmarks[RIGHT_CHEEK_OUTER]
        val forehead = landmarks[FOREHEAD_TOP]
        val chin = landmarks[CHIN_BOTTOM]

        calibratedFaceWidth = abs(leftCheek.x - rightCheek.x)
        calibratedFaceHeight = abs(forehead.y - chin.y)

        if (calibratedFaceWidth > 0.001f && calibratedFaceHeight > 0.001f) {
            centerOffsetX = (noseTip.x - glabella.x) / calibratedFaceWidth
            centerOffsetY = (noseTip.y - glabella.y) / calibratedFaceHeight
        }

        reset()
    }

    override fun reset() {
        xHistory.clear()
        yHistory.clear()
    }

    override fun getModeName(): String = "鼻尖追蹤"

    /**
     * 設定靈敏度
     */
    fun setSensitivity(x: Float, y: Float) {
        sensitivityX = x.coerceIn(0.5f, 5f)
        sensitivityY = y.coerceIn(0.5f, 5f)
    }

    // ============ 私有方法 ============

    private fun updateHistory(x: Float, y: Float) {
        if (xHistory.size >= averageFrameCount) {
            xHistory.removeFirst()
        }
        xHistory.addLast(x)

        if (yHistory.size >= averageFrameCount) {
            yHistory.removeFirst()
        }
        yHistory.addLast(y)
    }
}
```

---

## 6. 模式 D：3DDFA_V2 整合

### 6.1 概述

3DDFA_V2 是一個高精度的 3D 人臉重建與姿態估計模型，根據臨床研究，其在各種角度下的誤差保持在 5° 以內。

**注意**: 此模式需要額外的模型檔案（~35MB），實作優先順序較低。

### 6.2 整合方式選項

| 方式 | 優點 | 缺點 |
|------|------|------|
| **TFLite 轉換** | 輕量、原生支援 | 需要模型轉換工作 |
| **ONNX Runtime** | 直接使用官方模型 | APK 體積增加 |
| **獨立 Python 服務** | 最快實作 | 需要額外後端 |

### 6.3 TDDDFAStrategy.kt（介面預留）

```kotlin
package com.example.facenavi.core.cursor.strategy

import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.NormalizedCursorInput

/**
 * 模式 D: 3DDFA_V2 策略（未實作）
 *
 * 此策略需要：
 * 1. 下載 3DDFA_V2 模型檔案
 * 2. 實作 TFLite 或 ONNX 推論
 * 3. 整合到現有 pipeline
 *
 * 參考資源：
 * - GitHub: https://github.com/cleardusk/3DDFA_V2
 * - 論文: https://arxiv.org/abs/2009.09960
 */
class TDDDFAStrategy : CursorControlStrategy {

    private var isInitialized = false
    private var centerYaw = 0f
    private var centerPitch = 0f

    override fun processInput(faceData: FaceData): NormalizedCursorInput {
        if (!isInitialized) {
            // TODO: 初始化 3DDFA_V2 模型
            return NormalizedCursorInput(0f, 0f)
        }

        // TODO: 實作 3DDFA_V2 推論
        // 1. 將 faceData 的相機畫面傳給 3DDFA_V2
        // 2. 取得 head pose (yaw, pitch, roll)
        // 3. 正規化輸出

        return NormalizedCursorInput(0f, 0f)
    }

    override fun recenter(faceData: FaceData) {
        // TODO: 使用 3DDFA_V2 計算當前 head pose 作為中心
    }

    override fun reset() {
        centerYaw = 0f
        centerPitch = 0f
    }

    override fun getModeName(): String = "3DDFA_V2（進階）"

    /**
     * 初始化 3DDFA_V2 模型
     * @param modelPath 模型檔案路徑
     * @return 是否初始化成功
     */
    fun initialize(modelPath: String): Boolean {
        // TODO: 載入模型
        isInitialized = false
        return isInitialized
    }

    /**
     * 釋放模型資源
     */
    fun release() {
        // TODO: 釋放 TFLite/ONNX 資源
        isInitialized = false
    }
}
```

---

## 7. 資料模型與設定持久化

### 7.1 CursorControlStrategy 介面

```kotlin
package com.example.facenavi.core.cursor.strategy

import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.NormalizedCursorInput

/**
 * 游標控制策略介面
 *
 * 所有游標控制模式都必須實作此介面
 */
interface CursorControlStrategy {
    /**
     * 處理臉部資料，輸出正規化的游標輸入
     * @param faceData 臉部偵測結果
     * @return 正規化的游標輸入（x, y 範圍 -1 ~ +1）
     */
    fun processInput(faceData: FaceData): NormalizedCursorInput

    /**
     * 重新定位中心點
     * @param faceData 當前臉部資料作為新中心
     */
    fun recenter(faceData: FaceData)

    /**
     * 重置策略狀態（清除歷史資料）
     */
    fun reset()

    /**
     * 取得模式名稱（用於 UI 顯示）
     */
    fun getModeName(): String
}
```

### 7.2 NormalizedCursorInput

```kotlin
package com.example.facenavi.domain.model

/**
 * 正規化的游標輸入
 *
 * x, y 範圍皆為 -1 ~ +1
 * - x: 負值=左, 正值=右
 * - y: 負值=上, 正值=下
 */
data class NormalizedCursorInput(
    val x: Float,
    val y: Float
) {
    companion object {
        val ZERO = NormalizedCursorInput(0f, 0f)
    }
}
```

### 7.3 UserSettings 更新

```kotlin
// 在 UserSettings.kt 中新增
data class UserSettings(
    // ... 現有欄位 ...

    // 游標控制模式
    val cursorControlMode: CursorControlMode = CursorControlMode.DEFAULT,

    // 模式 A 專用設定
    val headPoseMaxAngle: Float = 15f,           // 有效角度範圍
    val headPoseAverageFrames: Int = 3,          // 多幀平均數
    val headPoseOutlierSigma: Float = 3f,        // 異常值閾值

    // 模式 B 專用設定
    val landmarkSensitivityX: Float = 2.5f,      // X 軸靈敏度
    val landmarkSensitivityY: Float = 2.5f,      // Y 軸靈敏度

    // ... 其他欄位 ...
)
```

### 7.4 SettingsRepository 更新

```kotlin
// 在 SettingsRepository.kt 中新增
object Keys {
    // ... 現有 keys ...

    val CURSOR_CONTROL_MODE = stringPreferencesKey("cursor_control_mode")
    val HEAD_POSE_MAX_ANGLE = floatPreferencesKey("head_pose_max_angle")
    val HEAD_POSE_AVERAGE_FRAMES = intPreferencesKey("head_pose_average_frames")
    val LANDMARK_SENSITIVITY_X = floatPreferencesKey("landmark_sensitivity_x")
    val LANDMARK_SENSITIVITY_Y = floatPreferencesKey("landmark_sensitivity_y")
}
```

---

## 8. UI 畫面設計

### 8.1 SettingsScreen 新增區塊

```
┌─────────────────────────────────────────────────────────────────┐
│  設定                                                           │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ─────────────── 游標控制模式 ───────────────                   │
│                                                                 │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │  ○ 頭部追蹤（優化）                              推薦     │   │
│  │     使用 MediaPipe Head Pose，搭配優化的濾波參數         │   │
│  └─────────────────────────────────────────────────────────┘   │
│                                                                 │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │  ○ 鼻尖追蹤                                             │   │
│  │     直接追蹤鼻尖位置，避開 Head Pose 計算誤差             │   │
│  └─────────────────────────────────────────────────────────┘   │
│                                                                 │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │  ○ 3DDFA_V2（進階）                              實驗     │   │
│  │     高精度模型，需下載額外檔案（35MB）                    │   │
│  └─────────────────────────────────────────────────────────┘   │
│                                                                 │
│  ─────────────── 模式詳細設定 ───────────────                   │
│  (根據選擇的模式顯示不同設定項)                                  │
│                                                                 │
│  [頭部追蹤 選中時:]                                             │
│  有效角度範圍        ──────●────── 15°                         │
│  平滑幀數            ──●────────── 3 幀                        │
│                                                                 │
│  [鼻尖追蹤 選中時:]                                             │
│  X 軸靈敏度          ────●──────── 2.5x                        │
│  Y 軸靈敏度          ────●──────── 2.5x                        │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

### 8.2 CursorControlModeSection.kt

```kotlin
@Composable
fun CursorControlModeSection(
    selectedMode: CursorControlMode,
    onModeSelected: (CursorControlMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        SectionHeader(title = "游標控制模式")

        CursorControlMode.getAvailableModes().forEach { mode ->
            ModeOptionCard(
                mode = mode,
                isSelected = mode == selectedMode,
                onClick = { onModeSelected(mode) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 根據選擇的模式顯示詳細設定
        when (selectedMode) {
            CursorControlMode.HEAD_POSE_OPTIMIZED -> HeadPoseModeSettings(...)
            CursorControlMode.LANDMARK_DIRECT -> LandmarkModeSettings(...)
            CursorControlMode.TDDDFA_V2 -> TDDDFAModeSettings(...)
        }
    }
}
```

---

## 9. 檔案清單與實作順序

### 9.1 需要新增的檔案

| 優先順序 | 檔案 | 路徑 | 說明 |
|----------|------|------|------|
| P0 | `CursorControlMode.kt` | `domain/model/` | 模式枚舉 |
| P0 | `NormalizedCursorInput.kt` | `domain/model/` | 正規化輸入資料類 |
| P0 | `CursorControlStrategy.kt` | `core/cursor/strategy/` | 策略介面 |
| P0 | `HeadPoseOptimizedStrategy.kt` | `core/cursor/strategy/` | 模式 A 實作 |
| P1 | `LandmarkDirectStrategy.kt` | `core/cursor/strategy/` | 模式 B 實作 |
| P2 | `TDDDFAStrategy.kt` | `core/cursor/strategy/` | 模式 D 預留介面 |
| P0 | `CursorControlModeSection.kt` | `ui/settings/` | UI 設定區塊 |

### 9.2 需要修改的檔案

| 優先順序 | 檔案 | 修改內容 |
|----------|------|----------|
| P0 | `CursorController.kt` | 整合策略模式 |
| P0 | `UserSettings.kt` | 新增模式設定欄位 |
| P0 | `SettingsRepository.kt` | 新增模式持久化 |
| P0 | `SettingsScreen.kt` | 新增模式選擇 UI |
| P0 | `SettingsViewModel.kt` | 新增模式相關邏輯 |

### 9.3 實作順序

```
Phase 1 (P0): 基礎架構
├── 1.1 建立 CursorControlStrategy 介面
├── 1.2 建立 CursorControlMode 枚舉
├── 1.3 建立 NormalizedCursorInput 資料類
├── 1.4 重構 CursorController 使用策略模式
└── 1.5 實作 HeadPoseOptimizedStrategy (模式 A)

Phase 2 (P1): Landmark 模式
├── 2.1 實作 LandmarkDirectStrategy (模式 B)
├── 2.2 新增 UI 設定介面
└── 2.3 整合到 SettingsRepository

Phase 3 (P2): 3DDFA_V2 (未來)
├── 3.1 研究 3DDFA_V2 TFLite 轉換
├── 3.2 實作 TDDDFAStrategy
└── 3.3 新增模型下載機制
```

---

## 10. 測試要點

### 10.1 功能測試

- [ ] 模式切換正常運作
- [ ] 切換後游標立即使用新模式
- [ ] 設定正確持久化
- [ ] 重新定位（recenter）在各模式正常運作

### 10.2 精度測試

| 測試項目 | 模式 A | 模式 B | 通過標準 |
|----------|--------|--------|----------|
| 小角度（±5°）精度 | ✓ | ✓ | 游標穩定，無明顯抖動 |
| 中角度（±10°）精度 | ✓ | ✓ | 游標響應線性 |
| 大角度（±15°）精度 | ✓ | ✓ | 游標可達到螢幕邊緣 |
| 快速移動響應 | ✓ | ✓ | 延遲 <200ms |
| 靜止穩定性 | ✓ | ✓ | 抖動 <5px |

### 10.3 邊界測試

- [ ] 臉部部分遮擋時的行為
- [ ] 光線變化時的穩定性
- [ ] 多人臉場景處理
- [ ] 快速頭部移動的異常值過濾

---

## 11. 二次開發指南

### 11.1 新增控制模式

1. **新增枚舉值**
   ```kotlin
   // CursorControlMode.kt
   NEW_MODE(
       displayName = "新模式",
       description = "描述",
       isExperimental = true
   )
   ```

2. **實作策略**
   ```kotlin
   class NewModeStrategy : CursorControlStrategy {
       override fun processInput(faceData: FaceData): NormalizedCursorInput {
           // 實作邏輯
       }
       // ... 其他方法
   }
   ```

3. **註冊到 CursorController**
   ```kotlin
   // CursorController.kt
   private fun createStrategy(mode: CursorControlMode): CursorControlStrategy {
       return when (mode) {
           // ...
           CursorControlMode.NEW_MODE -> NewModeStrategy()
       }
   }
   ```

4. **新增 UI 設定（如需要）**

### 11.2 調整現有模式參數

模式 A 參數位置：`HeadPoseOptimizedStrategy.kt`
- `maxEffectiveAngle`: 有效角度範圍
- `averageFrameCount`: 多幀平均數
- `outlierSigma`: 異常值閾值

模式 B 參數位置：`LandmarkDirectStrategy.kt`
- `sensitivityX/Y`: 靈敏度
- `averageFrameCount`: 多幀平均數

### 11.3 MediaPipe Landmark 索引參考

常用索引速查：

| 索引 | 位置 | 用途 |
|------|------|------|
| 1 | 鼻尖 | 追蹤點 |
| 4 | 鼻樑中點 | 參考點 |
| 6 | 鼻子左側 | 深度估計 |
| 33 | 左眼內角 | 眼部追蹤 |
| 133 | 左眼外角 | 眼部追蹤 |
| 168 | 眉心 | 臉部中心 |
| 263 | 右眼內角 | 眼部追蹤 |
| 362 | 右眼外角 | 眼部追蹤 |
| 234, 454 | 臉頰外側 | 寬度計算 |
| 10, 152 | 額頭/下巴 | 高度計算 |

完整 478 點位圖參考：[MediaPipe Face Mesh](https://github.com/google-ai-edge/mediapipe/blob/master/mediapipe/modules/face_geometry/data/canonical_face_model_uv_visualization.png)

---

## 版本歷史

| 版本 | 日期 | 說明 |
|------|------|------|
| 1.0 | 2024-12-08 | 初版規格 |

---

**文件維護者**: FaceNavi Team
**最後更新**: 2024-12-08
