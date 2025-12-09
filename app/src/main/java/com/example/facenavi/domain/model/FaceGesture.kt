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

    // ==================== 連續眨眼類 (雙擊模式，防誤觸) ====================
    DOUBLE_BLINK_LEFT(
        displayName = "連續眨左眼兩次",
        description = "短時間內眨左眼兩次",
        category = GestureCategory.EYE_DOUBLE_BLINK,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("eyeBlinkLeft"),
        defaultThreshold = 0.5f
    ),
    DOUBLE_BLINK_RIGHT(
        displayName = "連續眨右眼兩次",
        description = "短時間內眨右眼兩次",
        category = GestureCategory.EYE_DOUBLE_BLINK,
        triggerType = TriggerType.INSTANT,
        requiredBlendshapes = listOf("eyeBlinkRight"),
        defaultThreshold = 0.5f
    ),
    DOUBLE_BLINK_BOTH(
        displayName = "連續眨雙眼兩次",
        description = "短時間內眨雙眼兩次",
        category = GestureCategory.EYE_DOUBLE_BLINK,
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
