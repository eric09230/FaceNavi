package com.example.facenavi.core.cursor.strategy

import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.NormalizedCursorInput
import kotlin.math.abs

/**
 * 模式 B: Landmark 直接計算策略
 *
 * 使用鼻尖 (landmark #1) 相對於臉部中心的位移來控制游標，
 * 避開 MediaPipe Head Pose 的內部計算誤差。
 *
 * 優點：
 * - 直接使用原始 landmark 數據，減少誤差累積
 * - 計算量最低
 * - 不受 Head Pose estimation 演算法限制
 * - 大角度下可能比 Head Pose 更穩定
 *
 * 缺點：
 * - 需要額外的臉部尺寸正規化
 * - 部分遮擋時可能不穩定
 * - 深度變化（靠近/遠離相機）需要額外處理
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

        // 完整 478 點位圖參考：
        // https://github.com/google-ai-edge/mediapipe/blob/master/mediapipe/modules/face_geometry/data/canonical_face_model_uv_visualization.png
    }

    // ============ 配置參數 ============

    /** X 軸靈敏度倍數 */
    var sensitivityX = 2.5f
        private set

    /** Y 軸靈敏度倍數 */
    var sensitivityY = 2.5f
        private set

    /** 多幀平均的幀數 */
    var averageFrameCount = 3
        private set

    // ============ 狀態追蹤 ============

    /** 歷史 X 偏移值 */
    private val xHistory = ArrayDeque<Float>(averageFrameCount + 1)

    /** 歷史 Y 偏移值 */
    private val yHistory = ArrayDeque<Float>(averageFrameCount + 1)

    /** 校準時的鼻尖相對位置 */
    private var centerOffsetX = 0f
    private var centerOffsetY = 0f

    /** 校準時的臉部尺寸（用於正規化） */
    private var calibratedFaceWidth = 1f
    private var calibratedFaceHeight = 1f

    override fun processInput(faceData: FaceData): NormalizedCursorInput {
        val landmarks = faceData.landmarks

        // 安全檢查：確保有足夠的 landmarks
        if (landmarks.size < 478) {
            android.util.Log.w("FaceNavi", "LandmarkDirectStrategy: Not enough landmarks (${landmarks.size}/478)")
            return NormalizedCursorInput.ZERO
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
            android.util.Log.w("FaceNavi", "LandmarkDirectStrategy: Face dimensions too small")
            return NormalizedCursorInput.ZERO
        }

        // ====== 步驟 3: 計算鼻尖相對於眉心的偏移（正規化到臉部尺寸）======
        val rawOffsetX = (noseTip.x - glabella.x) / faceWidth
        val rawOffsetY = (noseTip.y - glabella.y) / faceHeight

        // ====== 步驟 4: 減去中心偏移 ======
        val offsetX = rawOffsetX - centerOffsetX
        val offsetY = rawOffsetY - centerOffsetY

        // ====== 步驟 5: 更新歷史並計算多幀平均 ======
        updateHistory(offsetX, offsetY)
        val avgX = if (xHistory.isNotEmpty()) xHistory.average().toFloat() else offsetX
        val avgY = if (yHistory.isNotEmpty()) yHistory.average().toFloat() else offsetY

        // ====== 步驟 6: 套用靈敏度並正規化到 -1 ~ +1 ======
        // 鼻尖向左(負X) = 頭轉右 = 游標向右(正X)
        // 鼻尖向下(正Y) = 頭低下 = 游標向下(正Y)
        val normalizedX = (-avgX * sensitivityX).coerceIn(-1f, 1f)
        val normalizedY = (avgY * sensitivityY).coerceIn(-1f, 1f)

        return NormalizedCursorInput(normalizedX, normalizedY)
    }

    override fun recenter(faceData: FaceData) {
        val landmarks = faceData.landmarks
        if (landmarks.size < 478) {
            android.util.Log.w("FaceNavi", "LandmarkDirectStrategy: Cannot recenter - not enough landmarks")
            return
        }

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
        android.util.Log.d("FaceNavi", "LandmarkDirectStrategy: Recentered - offset($centerOffsetX, $centerOffsetY)")
    }

    override fun reset() {
        xHistory.clear()
        yHistory.clear()
    }

    override fun getModeName(): String = "鼻尖追蹤"

    override fun getModeDescription(): String =
        "直接追蹤鼻尖 landmark 位置，避開 Head Pose 內部計算誤差"

    // ============ 公開配置方法 ============

    /**
     * 設定靈敏度
     */
    fun setSensitivity(x: Float, y: Float) {
        sensitivityX = x.coerceIn(0.5f, 5f)
        sensitivityY = y.coerceIn(0.5f, 5f)
    }

    /**
     * 更新配置參數
     */
    fun updateConfig(
        sensX: Float = sensitivityX,
        sensY: Float = sensitivityY,
        frameCount: Int = averageFrameCount
    ) {
        sensitivityX = sensX.coerceIn(0.5f, 5f)
        sensitivityY = sensY.coerceIn(0.5f, 5f)
        averageFrameCount = frameCount.coerceIn(1, 10)
        reset()
    }

    /**
     * 取得當前中心點（用於除錯）
     */
    fun getCenter(): Pair<Float, Float> = centerOffsetX to centerOffsetY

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
