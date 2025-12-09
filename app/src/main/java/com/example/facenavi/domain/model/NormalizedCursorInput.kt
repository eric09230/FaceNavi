package com.example.facenavi.domain.model

/**
 * 正規化的游標輸入
 *
 * x, y 範圍皆為 -1 ~ +1
 * - x: 負值=左, 正值=右
 * - y: 負值=上, 正值=下
 *
 * 此類別用於統一不同游標控制策略的輸出格式
 */
data class NormalizedCursorInput(
    val x: Float,
    val y: Float
) {
    /**
     * 取得輸入的模長（magnitude）
     * 用於判斷輸入強度
     */
    val magnitude: Float
        get() = kotlin.math.sqrt(x * x + y * y)

    /**
     * 取得輸入的角度（弧度）
     * 用於極座標處理
     */
    val angle: Float
        get() = kotlin.math.atan2(y, x)

    /**
     * 限制範圍到 -1 ~ +1
     */
    fun clamp(): NormalizedCursorInput = NormalizedCursorInput(
        x = x.coerceIn(-1f, 1f),
        y = y.coerceIn(-1f, 1f)
    )

    /**
     * 套用靈敏度倍數
     */
    fun applyScale(scaleX: Float, scaleY: Float): NormalizedCursorInput = NormalizedCursorInput(
        x = x * scaleX,
        y = y * scaleY
    )

    companion object {
        val ZERO = NormalizedCursorInput(0f, 0f)

        /**
         * 從極座標建立
         * @param magnitude 模長 (0~1)
         * @param angleRadians 角度（弧度）
         */
        fun fromPolar(magnitude: Float, angleRadians: Float): NormalizedCursorInput {
            return NormalizedCursorInput(
                x = magnitude * kotlin.math.cos(angleRadians),
                y = magnitude * kotlin.math.sin(angleRadians)
            )
        }
    }
}
