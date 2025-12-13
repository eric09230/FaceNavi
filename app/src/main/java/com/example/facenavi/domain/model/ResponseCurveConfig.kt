package com.example.facenavi.domain.model

/**
 * FPS 風格三層響應曲線設定
 *
 * 參考遊戲控制器的設計：
 * - Dead Zone: 過濾微小抖動
 * - Precision Zone: 低速線性，精準控制
 * - Fast Zone: 加速曲線，快速移動
 *
 * 三層架構:
 * ```
 * 輸入 (頭部偏移量)
 *   │
 *   │  Zone 1: 死區 (0 ~ deadZone)
 *   │  └─ 輸出 = 0
 *   │
 *   ├─────── deadZone
 *   │
 *   │  Zone 2: 精準區 (deadZone ~ precisionThreshold)
 *   │  └─ 低速線性，靈敏度 = precisionSensitivity
 *   │
 *   ├─────── precisionThreshold
 *   │
 *   │  Zone 3: 快速區 (precisionThreshold ~ 1.0)
 *   │  └─ 加速曲線，靈敏度 = precisionSensitivity ~ fastMaxSensitivity
 *   │
 *   ▼
 * ```
 */
data class ResponseCurveConfig(
    // ============ Zone 1: 死區 ============
    /**
     * 死區閾值 (0.0 ~ 0.1)
     * 頭部移動量小於此值時視為靜止
     * 注意：此值是「正規化後」的閾值，不是原始弧度
     * 預設 0.05 (5% 的移動範圍)
     */
    val deadZone: Float = 0.05f,

    // ============ Zone 2: 精準控制區 ============
    /**
     * 精準區上限閾值 (0.1 ~ 0.7)
     * 從死區到此閾值之間為精準控制區
     * 較高的值 = 較大的精準區範圍
     */
    val precisionThreshold: Float = 0.35f,

    /**
     * 精準區靈敏度倍率 (0.2 ~ 1.0)
     * 在精準區內，輸出 = 輸入 × precisionSensitivity
     * 較低的值 = 更精準但更慢
     * 原本 0.4 太低，精準區幾乎不動，改成 0.7
     */
    val precisionSensitivity: Float = 0.7f,

    // ============ Zone 3: 快速移動區 ============
    /**
     * 快速區最大靈敏度倍率 (1.0 ~ 4.0)
     * 當輸入達到 100% 時的靈敏度
     */
    val fastMaxSensitivity: Float = 2.0f,

    /**
     * 曲線類型
     */
    val curveType: CurveType = CurveType.SMOOTH,

    /**
     * 是否啟用響應曲線
     * false = 全程線性 (1:1 映射，但仍保留死區)
     */
    val enabled: Boolean = true
) {
    /**
     * 曲線類型
     */
    enum class CurveType(val displayName: String, val description: String) {
        /**
         * 線性: 精準區和快速區都是線性，但斜率不同
         * 最可預測，適合需要一致性的使用者
         */
        LINEAR("線性", "精準區和快速區都是直線，斜率不同"),

        /**
         * 平滑: 使用 smoothstep 在區域間平滑過渡
         * 推薦給大多數使用者
         */
        SMOOTH("平滑", "區域間平滑過渡，推薦大多數使用者"),

        /**
         * 動態 (類似 CoD Dynamic): S 曲線
         * 開始快速響應，中間平緩，結尾加速
         * 94% 的 CoD 職業選手使用此模式
         */
        DYNAMIC("動態", "S 曲線，開始快、中間穩、結尾快"),

        /**
         * 指數: 使用冪次曲線
         * 低速極度精準，高速快速
         */
        EXPONENTIAL("指數", "低速極度精準，高速加速")
    }

    companion object {
        /**
         * 預設設定 (平衡模式)
         */
        val DEFAULT = ResponseCurveConfig()

        /**
         * 精準模式: 大範圍精準區，較低的快速區加速
         * 適合需要精細控制的使用者
         */
        val PRECISION = ResponseCurveConfig(
            deadZone = 0.06f,
            precisionThreshold = 0.5f,
            precisionSensitivity = 0.3f,
            fastMaxSensitivity = 1.5f,
            curveType = CurveType.SMOOTH
        )

        /**
         * 快速模式: 小範圍精準區，較高的加速
         * 適合需要快速轉向的使用者
         */
        val FAST = ResponseCurveConfig(
            deadZone = 0.04f,
            precisionThreshold = 0.25f,
            precisionSensitivity = 0.5f,
            fastMaxSensitivity = 2.5f,
            curveType = CurveType.DYNAMIC
        )

        /**
         * 線性模式: 全程線性，無加速 (除了死區)
         * 適合喜歡 1:1 控制感的使用者
         */
        val LINEAR_ONLY = ResponseCurveConfig(
            deadZone = 0.05f,
            precisionThreshold = 1.0f,  // 整個範圍都是「精準區」
            precisionSensitivity = 1.0f,
            fastMaxSensitivity = 1.0f,
            curveType = CurveType.LINEAR
        )

        /**
         * 停用: 完全線性，無死區，無加速
         */
        val DISABLED = ResponseCurveConfig(
            deadZone = 0f,
            precisionThreshold = 1.0f,
            precisionSensitivity = 1.0f,
            fastMaxSensitivity = 1.0f,
            curveType = CurveType.LINEAR,
            enabled = false
        )

        // 參數範圍常數
        const val DEAD_ZONE_MIN = 0f
        const val DEAD_ZONE_MAX = 0.15f
        const val PRECISION_THRESHOLD_MIN = 0.1f
        const val PRECISION_THRESHOLD_MAX = 0.8f
        const val PRECISION_SENSITIVITY_MIN = 0.02f  // 降低下限，允許更慢的精準控制
        const val PRECISION_SENSITIVITY_MAX = 1.0f
        const val FAST_MAX_SENSITIVITY_MIN = 0.2f    // 降低下限，允許整體更慢的速度
        const val FAST_MAX_SENSITIVITY_MAX = 4.0f
    }

    /**
     * 驗證並修正設定值到合法範圍
     */
    fun validated(): ResponseCurveConfig {
        return copy(
            deadZone = deadZone.coerceIn(DEAD_ZONE_MIN, DEAD_ZONE_MAX),
            precisionThreshold = precisionThreshold.coerceIn(PRECISION_THRESHOLD_MIN, PRECISION_THRESHOLD_MAX),
            precisionSensitivity = precisionSensitivity.coerceIn(PRECISION_SENSITIVITY_MIN, PRECISION_SENSITIVITY_MAX),
            fastMaxSensitivity = fastMaxSensitivity.coerceIn(FAST_MAX_SENSITIVITY_MIN, FAST_MAX_SENSITIVITY_MAX)
        )
    }
}
