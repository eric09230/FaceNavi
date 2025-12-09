package com.example.facenavi.domain.model

/**
 * 速度控制模式設定
 *
 * 與位置控制不同，速度控制模式下：
 * - 頭部偏移量 → 控制游標移動的「速度」而非「位置」
 * - 頭部維持偏移 → 游標持續移動
 * - 頭部回正 → 游標停止（但停在當前位置）
 *
 * 三級速度區間：
 * ```
 * 頭部偏移幅度
 *   │
 *   │  Zone 0: 死區 (0 ~ deadZone)
 *   │  └─ 速度 = 0
 *   │
 *   ├─────── deadZone (進入) / deadZoneExit (離開) ← 遲滯
 *   │
 *   │  Zone 1: 慢速區 (deadZone ~ slowThreshold)
 *   │  └─ 速度 = slowSpeed px/秒
 *   │
 *   ├─────── slowThreshold (進入) / slowThresholdExit (離開) ← 遲滯
 *   │
 *   │  Zone 2: 中速區 (slowThreshold ~ fastThreshold)
 *   │  └─ 速度 = mediumSpeed px/秒
 *   │
 *   ├─────── fastThreshold (進入) / fastThresholdExit (離開) ← 遲滯
 *   │
 *   │  Zone 3: 快速區 (fastThreshold ~ 1.0)
 *   │  └─ 速度 = fastSpeed px/秒
 *   │
 *   ▼
 * ```
 */
data class VelocityControlConfig(
    // ============ 是否啟用速度控制模式 ============
    /**
     * true = 速度控制模式（持續移動）
     * false = 位置控制模式（原本的 ResponseCurve）
     */
    val enabled: Boolean = false,

    // ============ 區間閾值（進入）============
    /**
     * 死區閾值（進入）
     * 頭部偏移小於此值時，游標停止移動
     */
    val deadZone: Float = 0.05f,

    /**
     * 慢速區上限閾值（進入中速區）
     */
    val slowThreshold: Float = 0.20f,

    /**
     * 中速區上限閾值（進入快速區）
     */
    val fastThreshold: Float = 0.45f,

    // ============ 遲滯閾值（離開）============
    /**
     * 離開死區的閾值（低於此值才回到死區）
     * 應小於 deadZone，實現遲滯效應
     */
    val deadZoneExit: Float = 0.03f,

    /**
     * 離開中速區的閾值（降回慢速區）
     */
    val slowThresholdExit: Float = 0.15f,

    /**
     * 離開快速區的閾值（降回中速區）
     */
    val fastThresholdExit: Float = 0.35f,

    // ============ 各區間速度（px/秒）============
    /**
     * 慢速區移動速度
     */
    val slowSpeed: Float = 80f,

    /**
     * 中速區移動速度
     */
    val mediumSpeed: Float = 200f,

    /**
     * 快速區移動速度
     */
    val fastSpeed: Float = 500f,

    // ============ 方向鎖定 ============
    /**
     * 是否啟用方向鎖定
     * 啟用後，當移動主要沿某軸時，會鎖定該方向減少抖動
     */
    val directionLockEnabled: Boolean = true,

    /**
     * 方向鎖定比例閾值
     * 當 |deltaX| > |deltaY| * ratio（或反之）時，鎖定為單軸移動
     * 值越大，越不容易鎖定（需要更明顯的單向移動）
     */
    val directionLockRatio: Float = 2.0f,

    /**
     * 方向鎖定持續時間（毫秒）
     * 鎖定後需要維持這麼長時間才會解除
     * 防止快速切換方向時抖動
     */
    val directionLockDurationMs: Long = 150L,

    // ============ 加速度曲線 ============
    /**
     * 是否啟用加速度曲線
     * 啟用後，持續移動會逐漸加速
     */
    val accelerationEnabled: Boolean = true,

    /**
     * 啟動期時間（毫秒）
     * 從開始移動到達到基礎速度的時間
     */
    val accelerationRampUpMs: Long = 300L,

    /**
     * 啟動期起始速度倍率
     * 剛開始移動時的速度 = baseSpeed × startMultiplier
     */
    val accelerationStartMultiplier: Float = 0.5f,

    /**
     * 加速開始時間（毫秒）
     * 持續移動超過此時間後開始加速
     */
    val accelerationStartMs: Long = 1500L,

    /**
     * 最大速度倍率
     * 持續移動時的最大速度 = baseSpeed × maxMultiplier
     */
    val accelerationMaxMultiplier: Float = 1.5f,

    /**
     * 達到最大速度的時間（毫秒）
     * 從 accelerationStartMs 開始，經過此時間達到最大速度
     */
    val accelerationMaxTimeMs: Long = 3000L,

    // ============ 邊緣自動回中心 ============
    /**
     * 是否啟用邊緣自動回中心
     * 當游標停留在螢幕邊緣超過指定時間時，自動移回螢幕中心
     */
    val edgeResetEnabled: Boolean = true,

    /**
     * 邊緣檢測閾值（像素）
     * 游標距離螢幕邊緣小於此值時，視為在邊緣
     */
    val edgeThresholdPx: Float = 5f,

    /**
     * 邊緣停留時間閾值（毫秒）
     * 游標在邊緣停留超過此時間後，自動移回中心
     */
    val edgeResetDelayMs: Long = 3000L
) {
    /**
     * 速度區間枚舉
     */
    enum class SpeedZone {
        DEAD,   // 死區，速度 = 0
        SLOW,   // 慢速區
        MEDIUM, // 中速區
        FAST    // 快速區
    }

    companion object {
        /**
         * 預設設定
         */
        val DEFAULT = VelocityControlConfig()

        /**
         * 精準模式：較大的慢速區，較低的速度
         */
        val PRECISION = VelocityControlConfig(
            enabled = true,
            deadZone = 0.06f,
            slowThreshold = 0.30f,
            fastThreshold = 0.55f,
            deadZoneExit = 0.04f,
            slowThresholdExit = 0.22f,
            fastThresholdExit = 0.45f,
            slowSpeed = 60f,
            mediumSpeed = 150f,
            fastSpeed = 350f,
            directionLockRatio = 1.8f
        )

        /**
         * 快速模式：較小的慢速區，較高的速度
         */
        val FAST = VelocityControlConfig(
            enabled = true,
            deadZone = 0.04f,
            slowThreshold = 0.15f,
            fastThreshold = 0.35f,
            deadZoneExit = 0.025f,
            slowThresholdExit = 0.10f,
            fastThresholdExit = 0.25f,
            slowSpeed = 100f,
            mediumSpeed = 280f,
            fastSpeed = 650f,
            directionLockRatio = 2.2f
        )

        // 參數範圍常數
        const val DEAD_ZONE_MIN = 0.02f
        const val DEAD_ZONE_MAX = 0.15f
        const val THRESHOLD_MIN = 0.10f
        const val THRESHOLD_MAX = 0.80f
        const val SPEED_MIN = 30f
        const val SPEED_MAX = 1000f
        const val DIRECTION_LOCK_RATIO_MIN = 1.2f
        const val DIRECTION_LOCK_RATIO_MAX = 4.0f
        const val ACCELERATION_MULTIPLIER_MIN = 0.3f
        const val ACCELERATION_MULTIPLIER_MAX = 3.0f

        // 邊緣回中心參數範圍
        const val EDGE_THRESHOLD_MIN = 1f
        const val EDGE_THRESHOLD_MAX = 50f
        const val EDGE_RESET_DELAY_MIN = 500L
        const val EDGE_RESET_DELAY_MAX = 10000L
    }

    /**
     * 驗證並修正設定值到合法範圍
     */
    fun validated(): VelocityControlConfig {
        return copy(
            deadZone = deadZone.coerceIn(DEAD_ZONE_MIN, DEAD_ZONE_MAX),
            slowThreshold = slowThreshold.coerceIn(deadZone + 0.05f, THRESHOLD_MAX),
            fastThreshold = fastThreshold.coerceIn(slowThreshold + 0.05f, THRESHOLD_MAX),
            deadZoneExit = deadZoneExit.coerceIn(DEAD_ZONE_MIN * 0.5f, deadZone),
            slowThresholdExit = slowThresholdExit.coerceIn(deadZone, slowThreshold),
            fastThresholdExit = fastThresholdExit.coerceIn(slowThreshold, fastThreshold),
            slowSpeed = slowSpeed.coerceIn(SPEED_MIN, SPEED_MAX),
            mediumSpeed = mediumSpeed.coerceIn(slowSpeed, SPEED_MAX),
            fastSpeed = fastSpeed.coerceIn(mediumSpeed, SPEED_MAX),
            directionLockRatio = directionLockRatio.coerceIn(DIRECTION_LOCK_RATIO_MIN, DIRECTION_LOCK_RATIO_MAX),
            accelerationStartMultiplier = accelerationStartMultiplier.coerceIn(ACCELERATION_MULTIPLIER_MIN, 1.0f),
            accelerationMaxMultiplier = accelerationMaxMultiplier.coerceIn(1.0f, ACCELERATION_MULTIPLIER_MAX),
            edgeThresholdPx = edgeThresholdPx.coerceIn(EDGE_THRESHOLD_MIN, EDGE_THRESHOLD_MAX),
            edgeResetDelayMs = edgeResetDelayMs.coerceIn(EDGE_RESET_DELAY_MIN, EDGE_RESET_DELAY_MAX)
        )
    }
}
