package com.example.facenavi.data

import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureMapping
import com.example.facenavi.domain.model.SystemAction

/**
 * 預設手勢映射設定
 *
 * 二次開發指南：
 * 1. DEFAULTS：新使用者的預設映射（使用連續眨眼防誤觸）
 * 2. MINIMAL：最精簡的映射組合
 * 3. FULL：完整的建議映射組合
 * 4. 自訂預設組合：建立新的 List<GestureMapping>
 *
 * 連續眨眼說明：
 * - DOUBLE_BLINK_BOTH：連續眨雙眼兩次（500ms 內）
 * - DOUBLE_BLINK_LEFT：連續眨左眼兩次
 * - DOUBLE_BLINK_RIGHT：連續眨右眼兩次
 * - 這些手勢比單次眨眼更不易誤觸，推薦用於主要操作
 */
object DefaultMappings {

    /**
     * 新使用者預設映射（保守設定）
     * 使用連續眨眼，避免正常眨眼誤觸
     */
    val DEFAULTS: List<GestureMapping> = listOf(
        // 基本操作 - 連續眨雙眼兩次點擊（防誤觸）
        GestureMapping.createDefault(FaceGesture.DOUBLE_BLINK_BOTH, SystemAction.CLICK),

        // 導航 - 張嘴返回
        GestureMapping.createDefault(FaceGesture.MOUTH_OPEN, SystemAction.BACK),

        // 游標控制 - 皺鼻切換眼睛控制模式
        GestureMapping.createDefault(FaceGesture.NOSE_WRINKLE, SystemAction.TOGGLE_EYE_CONTROL_MODE),
    )

    /**
     * 最精簡映射（僅點擊）
     * 使用連續眨眼，減少誤觸
     */
    val MINIMAL: List<GestureMapping> = listOf(
        GestureMapping.createDefault(FaceGesture.DOUBLE_BLINK_BOTH, SystemAction.CLICK),
    )

    /**
     * 完整建議映射
     * 包含所有常用功能的推薦設定
     * 連續眨眼用於主要操作，單次眨眼可用於次要功能
     */
    val FULL: List<GestureMapping> = listOf(
        // ==================== 基本操作 (使用連續眨眼) ====================
        GestureMapping.createDefault(FaceGesture.DOUBLE_BLINK_BOTH, SystemAction.CLICK),
        GestureMapping.createDefault(FaceGesture.DOUBLE_BLINK_LEFT, SystemAction.SCROLL_UP),
        GestureMapping.createDefault(FaceGesture.DOUBLE_BLINK_RIGHT, SystemAction.SCROLL_DOWN),
        GestureMapping.createDefault(FaceGesture.MOUTH_PUCKER, SystemAction.LONG_PRESS),

        // ==================== 導航操作 ====================
        GestureMapping.createDefault(FaceGesture.MOUTH_OPEN, SystemAction.BACK),
        GestureMapping.createDefault(FaceGesture.CHEEK_PUFF, SystemAction.HOME),

        // ==================== 滾動操作 (眼睛控制模式) ====================
        GestureMapping.createDefault(FaceGesture.LOOK_UP, SystemAction.SCROLL_UP),
        GestureMapping.createDefault(FaceGesture.LOOK_DOWN, SystemAction.SCROLL_DOWN),
        GestureMapping.createDefault(FaceGesture.LOOK_LEFT, SystemAction.SCROLL_LEFT),
        GestureMapping.createDefault(FaceGesture.LOOK_RIGHT, SystemAction.SCROLL_RIGHT),

        // ==================== 媒體控制 ====================
        GestureMapping.createDefault(FaceGesture.MOUTH_LEFT, SystemAction.MEDIA_PREVIOUS),
        GestureMapping.createDefault(FaceGesture.MOUTH_RIGHT, SystemAction.MEDIA_NEXT),
        GestureMapping.createDefault(FaceGesture.MOUTH_SMILE_LEFT, SystemAction.VOLUME_DOWN),
        GestureMapping.createDefault(FaceGesture.MOUTH_SMILE_RIGHT, SystemAction.VOLUME_UP),

        // ==================== 模式控制 ====================
        GestureMapping.createDefault(FaceGesture.NOSE_WRINKLE, SystemAction.TOGGLE_EYE_CONTROL_MODE),

        // ==================== 游標控制 ====================
        GestureMapping.createDefault(FaceGesture.EYEBROW_LEFT, SystemAction.PAUSE_CURSOR),
        GestureMapping.createDefault(FaceGesture.EYEBROW_RIGHT, SystemAction.RESET_CENTER),
    )

    /**
     * 無障礙友善映射
     * 針對行動不便使用者優化，使用連續眨眼減少誤觸風險
     */
    val ACCESSIBILITY_FRIENDLY: List<GestureMapping> = listOf(
        // 使用連續眨眼，最大程度減少誤觸
        GestureMapping.createDefault(FaceGesture.DOUBLE_BLINK_BOTH, SystemAction.CLICK),
        GestureMapping.createDefault(FaceGesture.DOUBLE_BLINK_LEFT, SystemAction.BACK),
        GestureMapping.createDefault(FaceGesture.DOUBLE_BLINK_RIGHT, SystemAction.HOME),

        // 嘴巴操作作為備用
        GestureMapping.createDefault(FaceGesture.MOUTH_OPEN, SystemAction.BACK),
        GestureMapping.createDefault(FaceGesture.CHEEK_PUFF, SystemAction.HOME),

        // 眼睛控制模式
        GestureMapping.createDefault(FaceGesture.NOSE_WRINKLE, SystemAction.TOGGLE_EYE_CONTROL_MODE),
        GestureMapping.createDefault(FaceGesture.LOOK_UP, SystemAction.SCROLL_UP),
        GestureMapping.createDefault(FaceGesture.LOOK_DOWN, SystemAction.SCROLL_DOWN),
    )

    /**
     * 媒體控制專用映射
     * 適合看影片、聽音樂時使用
     */
    val MEDIA_FOCUSED: List<GestureMapping> = listOf(
        GestureMapping.createDefault(FaceGesture.DOUBLE_BLINK_BOTH, SystemAction.CLICK),
        GestureMapping.createDefault(FaceGesture.MOUTH_OPEN, SystemAction.MEDIA_PLAY_PAUSE),
        GestureMapping.createDefault(FaceGesture.MOUTH_LEFT, SystemAction.MEDIA_REWIND),
        GestureMapping.createDefault(FaceGesture.MOUTH_RIGHT, SystemAction.MEDIA_FAST_FORWARD),
        GestureMapping.createDefault(FaceGesture.CHEEK_PUFF, SystemAction.MEDIA_NEXT),
        GestureMapping.createDefault(FaceGesture.EYEBROW_LEFT, SystemAction.VOLUME_DOWN),
        GestureMapping.createDefault(FaceGesture.EYEBROW_RIGHT, SystemAction.VOLUME_UP),
    )

    /**
     * 傳統映射（使用單次眨眼）
     * 適合習慣單次眨眼觸發的使用者
     */
    val LEGACY_SINGLE_BLINK: List<GestureMapping> = listOf(
        GestureMapping.createDefault(FaceGesture.BLINK_BOTH, SystemAction.CLICK),
        GestureMapping.createDefault(FaceGesture.MOUTH_OPEN, SystemAction.BACK),
        GestureMapping.createDefault(FaceGesture.NOSE_WRINKLE, SystemAction.TOGGLE_EYE_CONTROL_MODE),
    )

    /**
     * 所有預設組合的名稱對應
     */
    val PRESETS: Map<String, List<GestureMapping>> = mapOf(
        "default" to DEFAULTS,
        "minimal" to MINIMAL,
        "full" to FULL,
        "accessibility" to ACCESSIBILITY_FRIENDLY,
        "media" to MEDIA_FOCUSED,
        "legacy" to LEGACY_SINGLE_BLINK
    )

    /**
     * 取得預設組合的顯示名稱
     */
    val PRESET_DISPLAY_NAMES: Map<String, String> = mapOf(
        "default" to "預設（連續眨眼）",
        "minimal" to "精簡",
        "full" to "完整",
        "accessibility" to "無障礙友善",
        "media" to "媒體控制",
        "legacy" to "傳統（單次眨眼）"
    )
}
