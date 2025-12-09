package com.example.facenavi.domain.model

import com.example.facenavi.core.cursor.DiscreteNavigationMode

/**
 * 吸附設定
 *
 * 控制游標吸附行為的參數
 */
data class SnappingConfig(
    /** 是否啟用吸附 */
    val enabled: Boolean = true,

    /** 吸附模式 */
    val mode: SnappingMode = SnappingMode.HARD,

    /** 吸附半徑 (dp) - 游標進入此範圍會觸發吸附
     *  較小的值讓相鄰元素更容易切換 */
    val snapRadiusDp: Float = 50f,  // 從 80 降到 50

    /** 脫離半徑倍數 - 脫離吸附需要移動到 snapRadius * exitMultiplier 之外
     *  數值越大，吸附越「黏」，不容易跳脫
     *  較小的值讓相鄰元素更容易切換 */
    val exitRadiusMultiplier: Float = 1.2f,  // 從 1.5 降到 1.2

    /** 磁鐵模式：吸引強度 (0.0~1.0) - 越高吸引力越強 */
    val magnetStrength: Float = 0.3f,

    /** 磁鐵模式：最小吸引距離 (dp) - 小於此距離時直接跳到中心 */
    val magnetSnapThresholdDp: Float = 15f,

    /** 是否過濾太大的元素 (如整個列表容器) */
    val filterLargeElements: Boolean = true,

    /** 元素最大寬度 (px) - 超過此寬度的元素不會被吸附
     *  增大此值可偵測更多按鈕 */
    val maxElementWidth: Int = 600,  // 從 400 增加到 600

    /** 元素最大高度 (px) - 超過此高度的元素不會被吸附
     *  增大此值可偵測更多按鈕 */
    val maxElementHeight: Int = 300,  // 從 200 增加到 300

    /** 是否過濾太小的元素 */
    val filterSmallElements: Boolean = true,

    /** 元素最小尺寸 (px) - 小於此尺寸的元素不會被吸附 */
    val minElementSize: Int = 20,

    /** 是否顯示吸附目標的視覺高亮 */
    val showTargetHighlight: Boolean = true,

    /** 吸附時是否隱藏游標圓點 */
    val hideCursorWhenSnapped: Boolean = true,

    // ====== 離散導航設定 ======

    /** 離散導航模式
     *  - OFF: 關閉，始終使用連續吸附
     *  - AUTO: 自動，密集區域自動切換到方向導航
     *  - ALWAYS: 始終，吸附後始終使用方向導航 */
    val discreteNavigationMode: DiscreteNavigationMode = DiscreteNavigationMode.AUTO,

    /** 密集區域判定半徑 (dp) - 在此範圍內的鄰居數量決定是否為密集區域 */
    val densityRadiusDp: Float = 80f,

    /** 密集區域判定閾值 - 周圍鄰居數量 >= 此值時視為密集區域 */
    val densityThreshold: Int = 2,

    /** 方向手勢：轉頭觸發角度（度）- 頭部需要轉動超過此角度才開始追蹤 */
    val directionTurnThreshold: Float = 10f,

    /** 方向手勢：回正判定角度（度）- 頭部回到中心此範圍內視為回正 */
    val directionReturnThreshold: Float = 5f,

    /** 方向手勢：切換冷卻時間 (ms) - 觸發後需等待此時間才能再次觸發 */
    val directionCooldownMs: Long = 300L
) {
    companion object {
        /** 預設設定 */
        val DEFAULT = SnappingConfig()

        /** 關閉吸附 */
        val DISABLED = SnappingConfig(enabled = false)
    }
}

/**
 * 吸附模式
 */
enum class SnappingMode(
    val displayName: String,
    val description: String
) {
    /** 硬吸附：進入範圍直接跳到目標中心 */
    HARD("硬吸附", "進入範圍直接跳到目標中心"),

    /** 磁鐵模式：漸進式吸引，距離越近吸力越大 (Phase 2) */
    MAGNET("磁鐵模式", "漸進式吸引，更自然的體驗")
}
