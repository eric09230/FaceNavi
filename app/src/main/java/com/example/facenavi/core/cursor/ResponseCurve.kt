package com.example.facenavi.core.cursor

import com.example.facenavi.domain.model.ResponseCurveConfig
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * FPS 遊戲風格的三層響應曲線
 *
 * 處理流程:
 * 1. 死區過濾 (Dead Zone) - 過濾微小抖動
 * 2. 縮放到 0~1 範圍 (Scaled Radial) - 消除死區邊緣跳躍
 * 3. 套用三層曲線 (Precision + Fast zones) - 實現精準控制與快速移動
 *
 * 參考:
 * - Xbox/PlayStation 控制器的 Response Curve
 * - Call of Duty 的 Standard/Linear/Dynamic 模式
 * - Apex Legends 的搖桿設定
 * - GitHub: Minimuino/thumbstick-deadzones
 *
 * @see ResponseCurveConfig 設定參數
 */
class ResponseCurve(
    private var config: ResponseCurveConfig = ResponseCurveConfig.DEFAULT
) {
    /**
     * 套用響應曲線到單軸輸入
     *
     * @param input 原始輸入 (-1.0 ~ 1.0，相對於中心點的偏移)
     * @param deadZoneOverride 覆蓋死區閾值 (可選，用於方向獨立死區)
     * @return 經過曲線處理的輸出 (-fastMaxSensitivity ~ +fastMaxSensitivity)
     */
    fun apply(input: Float, deadZoneOverride: Float? = null): Float {
        val deadZone = deadZoneOverride ?: config.deadZone
        val absInput = abs(input)
        val inputSign = sign(input)

        // ============ Zone 1: 死區處理 ============
        if (absInput <= deadZone) {
            return 0f
        }

        // 如果停用曲線，只做死區處理後直接返回
        if (!config.enabled) {
            // Scaled dead zone: 重新映射到 0~1，避免死區邊緣跳躍
            val scaled = (absInput - deadZone) / (1f - deadZone)
            return scaled * inputSign
        }

        // 將輸入縮放到 0~1 範圍 (Scaled Radial Dead Zone)
        // 這確保了死區邊緣不會有跳躍
        val scaledInput = ((absInput - deadZone) / (1f - deadZone)).coerceIn(0f, 1f)

        // 套用三層曲線
        val output = applyThreeZoneCurve(scaledInput)

        return output * inputSign
    }

    /**
     * 套用響應曲線到 2D 向量輸入 (極座標方式)
     *
     * 這是更正確的做法：對向量的「幅度」套用曲線，保持方向不變
     * 避免了獨立處理 X/Y 軸時可能產生的對角線扭曲
     *
     * @param inputX X 軸輸入 (-1.0 ~ 1.0)
     * @param inputY Y 軸輸入 (-1.0 ~ 1.0)
     * @param deadZoneX X 軸死區 (可選)
     * @param deadZoneY Y 軸死區 (可選)
     * @return Pair(outputX, outputY)
     */
    fun apply2D(
        inputX: Float,
        inputY: Float,
        deadZoneX: Float? = null,
        deadZoneY: Float? = null
    ): Pair<Float, Float> {
        val dzX = deadZoneX ?: config.deadZone
        val dzY = deadZoneY ?: config.deadZone

        // 計算輸入向量的幅度
        val magnitude = sqrt(inputX * inputX + inputY * inputY)
        if (magnitude < 0.0001f) {
            return 0f to 0f
        }

        // 計算方向角度
        val angle = kotlin.math.atan2(inputY.toDouble(), inputX.toDouble())
        val cosAngle = kotlin.math.cos(angle).toFloat()
        val sinAngle = kotlin.math.sin(angle).toFloat()

        // 計算該方向上的「等效死區」
        // 這實現了橢圓形死區，允許 X/Y 有不同的死區大小
        val effectiveDeadZone = if (dzX == dzY) {
            dzX  // 圓形死區
        } else {
            // 橢圓形死區: 在當前角度方向上的死區半徑
            sqrt((dzX * cosAngle).pow(2) + (dzY * sinAngle).pow(2))
        }

        // 死區檢查
        if (magnitude <= effectiveDeadZone) {
            return 0f to 0f
        }

        // 如果停用曲線，只做死區處理
        if (!config.enabled) {
            val scaled = (magnitude - effectiveDeadZone) / (1f - effectiveDeadZone)
            return (cosAngle * scaled) to (sinAngle * scaled)
        }

        // 縮放幅度 (Scaled Radial Dead Zone)
        val scaledMagnitude = ((magnitude - effectiveDeadZone) / (1f - effectiveDeadZone))
            .coerceIn(0f, 1f)

        // 套用三層曲線到幅度
        val outputMagnitude = applyThreeZoneCurve(scaledMagnitude)

        // 轉回笛卡爾座標，保持原始方向
        return (cosAngle * outputMagnitude) to (sinAngle * outputMagnitude)
    }

    /**
     * 三層曲線的核心邏輯
     *
     * Zone 2 (精準區): 0 ~ precisionThreshold
     *   - 低速線性移動，靈敏度 = precisionSensitivity
     *   - 用於精細瞄準和微調
     *
     * Zone 3 (快速區): precisionThreshold ~ 1.0
     *   - 加速曲線，從 precisionSensitivity 加速到 fastMaxSensitivity
     *   - 用於快速轉向和大範圍移動
     *
     * @param input 縮放後的輸入 (0~1，已經過死區處理)
     * @return 輸出 (0 ~ fastMaxSensitivity)
     */
    private fun applyThreeZoneCurve(input: Float): Float {
        val precisionThreshold = config.precisionThreshold
        val precisionSens = config.precisionSensitivity
        val fastMaxSens = config.fastMaxSensitivity

        return when {
            // ============ Zone 2: 精準控制區 ============
            // 輸入範圍: 0 ~ precisionThreshold
            // 輸出範圍: 0 ~ (precisionThreshold × precisionSensitivity)
            input <= precisionThreshold -> {
                when (config.curveType) {
                    ResponseCurveConfig.CurveType.LINEAR,
                    ResponseCurveConfig.CurveType.SMOOTH -> {
                        // 線性: output = input × sensitivity
                        input * precisionSens
                    }
                    ResponseCurveConfig.CurveType.DYNAMIC -> {
                        // Dynamic: 開頭稍快一點 (ease-out 曲線)
                        // 讓使用者感覺到「即時響應」
                        val t = input / precisionThreshold
                        val curved = t * (2f - t)  // 1 - (1-t)² = 2t - t²
                        curved * precisionThreshold * precisionSens
                    }
                    ResponseCurveConfig.CurveType.EXPONENTIAL -> {
                        // 指數: 開頭更慢，提供更高精度
                        val t = input / precisionThreshold
                        val curved = t.pow(1.5f)
                        curved * precisionThreshold * precisionSens
                    }
                }
            }

            // ============ Zone 3: 快速移動區 ============
            // 輸入範圍: precisionThreshold ~ 1.0
            // 輸出範圍: (precisionThreshold × precisionSensitivity) ~ fastMaxSensitivity
            else -> {
                // 精準區的最終輸出值 (作為快速區的起點)
                val precisionEndOutput = precisionThreshold * precisionSens

                // 快速區內的位置 (正規化到 0 ~ 1)
                val fastZoneInput = (input - precisionThreshold) / (1f - precisionThreshold)

                // 快速區的輸出範圍 (從精準區終點到最大靈敏度)
                val fastZoneRange = fastMaxSens - precisionEndOutput

                val fastOutput = when (config.curveType) {
                    ResponseCurveConfig.CurveType.LINEAR -> {
                        // 線性: 直線加速
                        fastZoneInput * fastZoneRange
                    }
                    ResponseCurveConfig.CurveType.SMOOTH -> {
                        // Smoothstep: 平滑的 S 形過渡
                        // f(t) = 3t² - 2t³
                        val t = fastZoneInput
                        val smoothed = t * t * (3f - 2f * t)
                        smoothed * fastZoneRange
                    }
                    ResponseCurveConfig.CurveType.DYNAMIC -> {
                        // S 曲線 (反向): 中間平緩，兩端加速
                        // 類似 CoD 的 Dynamic 模式
                        // 這讓使用者在中速時有較好的控制，高速時快速轉向
                        val t = fastZoneInput
                        val sCurve = if (t < 0.5f) {
                            // 前半段: ease-in (慢 → 快)
                            2f * t * t
                        } else {
                            // 後半段: ease-out (快 → 穩定於最大值)
                            1f - (-2f * t + 2f).pow(2) / 2f
                        }
                        sCurve * fastZoneRange
                    }
                    ResponseCurveConfig.CurveType.EXPONENTIAL -> {
                        // 指數曲線: 越來越快
                        // 低速仍然精準，但高速時會快速加速
                        val t = fastZoneInput
                        // 使用 0.6 次方使曲線在開頭較平緩
                        t.pow(0.6f) * fastZoneRange
                    }
                }

                precisionEndOutput + fastOutput
            }
        }
    }

    /**
     * 取得指定輸入值對應的輸出值 (用於 UI 繪製曲線預覽)
     *
     * @param input 輸入值 (0 ~ 1，假設已超過死區)
     * @return 輸出值
     */
    fun getOutputForInput(input: Float): Float {
        if (input <= 0f) return 0f
        if (!config.enabled) return input
        return applyThreeZoneCurve(input.coerceIn(0f, 1f))
    }

    /**
     * 取得曲線上多個點 (用於 UI 繪製)
     *
     * @param points 要取樣的點數
     * @return List of (input, output) pairs
     */
    fun getCurvePoints(points: Int = 50): List<Pair<Float, Float>> {
        return (0..points).map { i ->
            val input = i.toFloat() / points
            input to getOutputForInput(input)
        }
    }

    /**
     * 更新設定
     */
    fun updateConfig(newConfig: ResponseCurveConfig) {
        config = newConfig.validated()
    }

    /**
     * 取得當前設定
     */
    fun getConfig(): ResponseCurveConfig = config

    /**
     * 重置狀態
     * (目前此類別無內部狀態，但保留此方法以便未來擴充)
     */
    fun reset() {
        // 目前無狀態需要重置
    }

    companion object {
        /**
         * 建立預設的響應曲線
         */
        fun createDefault() = ResponseCurve(ResponseCurveConfig.DEFAULT)

        /**
         * 建立精準模式的響應曲線
         */
        fun createPrecision() = ResponseCurve(ResponseCurveConfig.PRECISION)

        /**
         * 建立快速模式的響應曲線
         */
        fun createFast() = ResponseCurve(ResponseCurveConfig.FAST)
    }
}
