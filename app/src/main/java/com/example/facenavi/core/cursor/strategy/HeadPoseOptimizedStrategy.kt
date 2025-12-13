package com.example.facenavi.core.cursor.strategy

import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.NormalizedCursorInput
import kotlin.math.abs
import kotlin.math.sqrt

private const val RAD_TO_DEG = 180f / Math.PI.toFloat()

/**
 * 模式 A: 優化 Head Pose 策略
 *
 * 使用 MediaPipe 的 Head Pose (yaw/pitch) 來控制游標，
 * 並搭配以下優化項目：
 *
 * 1. 限制有效角度範圍在 ±15° 內（高精度區間）
 * 2. 多幀平均（3 幀）減少噪音
 * 3. 異常值過濾（3σ 規則）
 * 4. 調整後的 OneEuroFilter 參數建議
 *
 * 優點：
 * - 相容現有系統
 * - 計算量低
 * - 可直接使用 MediaPipe 輸出
 *
 * 缺點：
 * - 大角度時精度會降低（>15°）
 * - 依賴 MediaPipe Head Pose 估計的品質
 */
class HeadPoseOptimizedStrategy : CursorControlStrategy {

    // ============ 配置參數 ============

    /** 有效角度範圍（度） - 超出此範圍的精度會降低 */
    // 原本 15° 太小，用戶看手機時 pitch 經常 30-50°
    // 增加到 25° 以提供更大的有效範圍
    var maxEffectiveAngle = 25f
        private set

    /** 多幀平均的幀數 */
    var averageFrameCount = 3
        private set

    /** 異常值過濾的標準差倍數 */
    var outlierSigma = 3.0f
        private set

    // ============ 狀態追蹤 ============

    /** 歷史 yaw 值（用於多幀平均） */
    private val yawHistory = ArrayDeque<Float>(averageFrameCount + 1)

    /** 歷史 pitch 值（用於多幀平均） */
    private val pitchHistory = ArrayDeque<Float>(averageFrameCount + 1)

    /** 歷史 yaw 的統計（用於異常值檢測） */
    private var yawMean = 0f
    private var yawStd = 0f

    /** 歷史 pitch 的統計（用於異常值檢測） */
    private var pitchMean = 0f
    private var pitchStd = 0f

    // ============ 校準資料 ============

    private var centerYaw = 0f
    private var centerPitch = 0f

    // ============ 診斷模式 ============
    /** 啟用詳細診斷日誌 */
    var diagnosticMode = false

    // 追蹤原始數據的變化量（用於診斷）
    private var lastRawYaw = 0f
    private var lastRawPitch = 0f
    private var frameCount = 0

    override fun processInput(faceData: FaceData): NormalizedCursorInput {
        frameCount++

        // MediaPipe 輸出的 headPose 是弧度，需要轉換為度數
        val rawYaw = faceData.headPose.yaw * RAD_TO_DEG
        val rawPitch = faceData.headPose.pitch * RAD_TO_DEG

        // ====== 診斷：原始數據跳動量 ======
        val rawJitterYaw = kotlin.math.abs(rawYaw - lastRawYaw)
        val rawJitterPitch = kotlin.math.abs(rawPitch - lastRawPitch)
        lastRawYaw = rawYaw
        lastRawPitch = rawPitch

        // ====== 步驟 1: 異常值過濾 ======
        val filteredYaw = filterOutlier(rawYaw, yawMean, yawStd, yawHistory.lastOrNull() ?: rawYaw)
        val filteredPitch = filterOutlier(rawPitch, pitchMean, pitchStd, pitchHistory.lastOrNull() ?: rawPitch)

        // ====== 步驟 2: 更新歷史並計算多幀平均 ======
        updateHistory(filteredYaw, filteredPitch)
        val avgYaw = if (yawHistory.isNotEmpty()) yawHistory.average().toFloat() else filteredYaw
        val avgPitch = if (pitchHistory.isNotEmpty()) pitchHistory.average().toFloat() else filteredPitch

        // ====== 步驟 3: 計算相對中心的偏移 ======
        val offsetYaw = avgYaw - centerYaw
        val offsetPitch = avgPitch - centerPitch

        // ====== 步驟 4: 正規化到 -1 ~ +1（限制在有效範圍內）======
        // Yaw: 正值(頭左轉) -> 游標向右(正X)
        // Pitch: 正值(抬頭) -> 游標向上(負Y，但這裡輸出正規化值，後續處理會處理方向)
        val normalizedX = (offsetYaw / maxEffectiveAngle).coerceIn(-1f, 1f)
        val normalizedY = (-offsetPitch / maxEffectiveAngle).coerceIn(-1f, 1f)  // 反轉 pitch

        // ====== 診斷日誌（每 10 幀輸出一次）======
        if (diagnosticMode && frameCount % 10 == 0) {
            android.util.Log.d("FaceNavi", "HeadPose診斷 | " +
                "原始: yaw=${String.format("%+.2f", rawYaw)}° pitch=${String.format("%+.2f", rawPitch)}° | " +
                "跳動: Δyaw=${String.format("%.3f", rawJitterYaw)}° Δpitch=${String.format("%.3f", rawJitterPitch)}° | " +
                "平均後: yaw=${String.format("%+.2f", avgYaw)}° pitch=${String.format("%+.2f", avgPitch)}° | " +
                "輸出: x=${String.format("%+.3f", normalizedX)} y=${String.format("%+.3f", normalizedY)}")
        }

        return NormalizedCursorInput(normalizedX, normalizedY)
    }

    override fun recenter(faceData: FaceData) {
        // MediaPipe 輸出的 headPose 是弧度，需要轉換為度數
        centerYaw = faceData.headPose.yaw * RAD_TO_DEG
        centerPitch = faceData.headPose.pitch * RAD_TO_DEG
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

    override fun getModeDescription(): String =
        "使用 MediaPipe Head Pose，搭配優化的濾波與死區參數"

    // ============ 公開配置方法 ============

    /**
     * 更新配置參數
     */
    fun updateConfig(
        maxAngle: Float = maxEffectiveAngle,
        frameCount: Int = averageFrameCount,
        sigma: Float = outlierSigma
    ) {
        maxEffectiveAngle = maxAngle.coerceIn(5f, 30f)
        averageFrameCount = frameCount.coerceIn(1, 10)
        outlierSigma = sigma.coerceIn(1f, 5f)
        // 清除歷史（配置改變可能導致歷史資料不適用）
        reset()
    }

    /**
     * 取得當前中心點（用於除錯）
     */
    fun getCenter(): Pair<Float, Float> = centerYaw to centerPitch

    // ============ 私有方法 ============

    private fun filterOutlier(value: Float, mean: Float, std: Float, lastValue: Float): Float {
        // 如果標準差太小，不進行過濾（避免初始階段誤判）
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
        return sqrt(variance)
    }
}
