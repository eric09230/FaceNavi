package com.example.facenavi.core.cursor

import android.content.res.Resources
import android.util.Log
import com.example.facenavi.domain.model.CursorPosition
import com.example.facenavi.domain.model.HeadPose
import com.example.facenavi.domain.model.SnapTarget
import com.example.facenavi.domain.model.SnappingConfig
import com.example.facenavi.domain.model.SnappingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 目標吸附器
 *
 * 負責：
 * 1. 接收可點擊元素列表
 * 2. 根據游標位置計算最近的目標
 * 3. 在吸附範圍內時，調整游標位置到目標中心
 * 4. 提供當前吸附狀態給 UI 顯示
 * 5. 整合離散導航模式，支援方向手勢導航
 *
 * 二次開發指南：
 * - applySnapping(): 主要入口，傳入原始游標位置，返回吸附後的位置
 * - processHeadPoseForDiscrete(): 處理離散導航的方向手勢
 * - updateTargets(): 更新可吸附目標列表
 * - updateConfig(): 更新吸附設定
 */
@Singleton
class TargetSnapper @Inject constructor(
    private val discreteNavigator: DiscreteNavigator
) {
    companion object {
        private const val TAG = "TargetSnapper"
    }

    private var config: SnappingConfig = SnappingConfig.DEFAULT
    private var targets: List<SnapTarget> = emptyList()

    // 當前吸附的目標 (供 UI 顯示高亮用)
    private val _currentSnappedTarget = MutableStateFlow<SnapTarget?>(null)
    val currentSnappedTarget: StateFlow<SnapTarget?> = _currentSnappedTarget

    // 是否正在吸附中
    private val _isSnapping = MutableStateFlow(false)
    val isSnapping: StateFlow<Boolean> = _isSnapping

    // 是否應該隱藏游標 (吸附中且設定為隱藏)
    private val _shouldHideCursor = MutableStateFlow(false)
    val shouldHideCursor: StateFlow<Boolean> = _shouldHideCursor

    // 螢幕密度 (用於 dp 轉 px)
    private val density: Float = Resources.getSystem().displayMetrics.density

    // 記住上一個吸附的目標，用於實現「黏性」
    private var lastSnappedTarget: SnapTarget? = null

    /**
     * 更新吸附設定
     */
    fun updateConfig(newConfig: SnappingConfig) {
        config = newConfig
        // 如果吸附被關閉，清除當前吸附狀態
        if (!config.enabled) {
            _currentSnappedTarget.value = null
            _isSnapping.value = false
            _shouldHideCursor.value = false
            lastSnappedTarget = null
            discreteNavigator.reset()
        }

        // 同步離散導航設定
        discreteNavigator.updateConfig(
            mode = config.discreteNavigationMode,
            densityRadiusDp = config.densityRadiusDp,
            densityThreshold = config.densityThreshold,
            turnThreshold = config.directionTurnThreshold,
            returnThreshold = config.directionReturnThreshold,
            cooldownMs = config.directionCooldownMs
        )
    }

    /**
     * 更新可吸附目標列表
     *
     * @param newTargets 從 AccessibilityService 取得的可點擊元素
     */
    fun updateTargets(newTargets: List<SnapTarget>) {
        // 過濾不合適的元素
        targets = newTargets.filter { target ->
            val passLargeFilter = !config.filterLargeElements ||
                    !target.isTooLarge(config.maxElementWidth, config.maxElementHeight)
            val passSmallFilter = !config.filterSmallElements ||
                    !target.isTooSmall(config.minElementSize)
            passLargeFilter && passSmallFilter
        }

        // 同步到離散導航器
        discreteNavigator.updateTargets(targets)
    }

    /**
     * 應用吸附邏輯
     *
     * @param originalPosition 原始游標位置
     * @return 吸附後的游標位置 (可能與原始位置相同)
     */
    fun applySnapping(originalPosition: CursorPosition): CursorPosition {
        // 吸附未啟用，直接返回原始位置
        if (!config.enabled) {
            clearSnappingState()
            return originalPosition
        }

        // 沒有可吸附目標
        if (targets.isEmpty()) {
            clearSnappingState()
            return originalPosition
        }

        val snapRadiusPx = config.snapRadiusDp * density
        val exitRadiusPx = snapRadiusPx * config.exitRadiusMultiplier

        // 如果目前有吸附的目標，檢查是否要脫離
        if (lastSnappedTarget != null) {
            val distanceToLast = lastSnappedTarget!!.distanceTo(originalPosition.x, originalPosition.y)

            // 需要移動超過 exitRadius 才能脫離
            if (distanceToLast <= exitRadiusPx) {
                // 還在黏性範圍內，維持吸附
                _currentSnappedTarget.value = lastSnappedTarget
                _isSnapping.value = true
                _shouldHideCursor.value = config.hideCursorWhenSnapped

                return when (config.mode) {
                    SnappingMode.HARD -> {
                        CursorPosition(
                            x = lastSnappedTarget!!.centerX,
                            y = lastSnappedTarget!!.centerY,
                            isValid = true
                        )
                    }
                    SnappingMode.MAGNET -> {
                        applyMagnetMode(originalPosition, lastSnappedTarget!!, distanceToLast, snapRadiusPx)
                    }
                }
            } else {
                // 脫離了黏性範圍，清除上一個目標
                lastSnappedTarget = null
                discreteNavigator.onTargetSnapped(null)
            }
        }

        // 找到最近的目標
        val nearestTarget = findNearestTarget(originalPosition.x, originalPosition.y)

        if (nearestTarget == null) {
            clearSnappingState()
            return originalPosition
        }

        val distance = nearestTarget.distanceTo(originalPosition.x, originalPosition.y)

        // 檢查是否在吸附範圍內
        if (distance <= snapRadiusPx) {
            // 檢查是否是新目標
            val isNewTarget = lastSnappedTarget != nearestTarget

            _currentSnappedTarget.value = nearestTarget
            _isSnapping.value = true
            _shouldHideCursor.value = config.hideCursorWhenSnapped
            lastSnappedTarget = nearestTarget

            // 通知離散導航器（僅在切換到新目標時）
            if (isNewTarget) {
                discreteNavigator.onTargetSnapped(nearestTarget)
            }

            return when (config.mode) {
                SnappingMode.HARD -> {
                    // 硬吸附：直接跳到目標中心
                    CursorPosition(
                        x = nearestTarget.centerX,
                        y = nearestTarget.centerY,
                        isValid = true
                    )
                }
                SnappingMode.MAGNET -> {
                    applyMagnetMode(originalPosition, nearestTarget, distance, snapRadiusPx)
                }
            }
        } else {
            // 不在吸附範圍內
            clearSnappingState()
            return originalPosition
        }
    }

    /**
     * 磁鐵模式：根據距離漸進式吸引
     */
    private fun applyMagnetMode(
        originalPosition: CursorPosition,
        target: SnapTarget,
        distance: Float,
        snapRadiusPx: Float
    ): CursorPosition {
        val magnetSnapThresholdPx = config.magnetSnapThresholdDp * density

        // 如果非常接近，直接跳到中心
        if (distance <= magnetSnapThresholdPx) {
            return CursorPosition(
                x = target.centerX,
                y = target.centerY,
                isValid = true
            )
        }

        // 計算吸引力：距離越近，吸引越強
        // attractionFactor 從 0 (在邊緣) 到 1 (在中心)
        val normalizedDistance = (distance / snapRadiusPx).coerceIn(0f, 1f)
        val attractionFactor = (1f - normalizedDistance) * config.magnetStrength

        // 計算吸引後的位置
        val deltaX = target.centerX - originalPosition.x
        val deltaY = target.centerY - originalPosition.y

        return CursorPosition(
            x = originalPosition.x + deltaX * attractionFactor,
            y = originalPosition.y + deltaY * attractionFactor,
            isValid = true
        )
    }

    /**
     * 找到距離游標最近的目標
     */
    private fun findNearestTarget(x: Float, y: Float): SnapTarget? {
        if (targets.isEmpty()) return null

        return targets.minByOrNull { it.distanceTo(x, y) }
    }

    /**
     * 取得當前吸附目標的邊界 (用於 UI 高亮顯示)
     */
    fun getSnappedTargetBounds(): android.graphics.Rect? {
        return _currentSnappedTarget.value?.bounds
    }

    /**
     * 清除所有狀態
     */
    fun clear() {
        targets = emptyList()
        clearSnappingState()
        discreteNavigator.reset()
    }

    // ============ 離散導航相關方法 ============

    /**
     * 處理頭部姿態以進行離散導航
     *
     * 當處於離散導航模式時，檢測方向手勢並切換到鄰居目標。
     *
     * @param headPose 當前頭部姿態
     * @return 如果透過方向手勢切換了目標，返回新的游標位置；否則返回 null
     */
    fun processHeadPoseForDiscrete(headPose: HeadPose): CursorPosition? {
        // 不在吸附狀態，不處理
        if (!_isSnapping.value) return null

        // 處理方向手勢
        val newTarget = discreteNavigator.processHeadPose(headPose) ?: return null

        // 更新吸附狀態到新目標
        _currentSnappedTarget.value = newTarget
        lastSnappedTarget = newTarget

        Log.d(TAG, "Discrete navigation: switched to ${newTarget.contentDescription}")

        return CursorPosition(
            x = newTarget.centerX,
            y = newTarget.centerY,
            isValid = true
        )
    }

    /**
     * 同步中心點到方向手勢偵測器
     *
     * 當用戶點擊「重新定位」時應調用此方法
     */
    fun recenterDirectionGesture(headPose: HeadPose) {
        discreteNavigator.recenterDirection(headPose)
    }

    /**
     * 是否處於離散導航模式
     */
    val isInDiscreteMode: StateFlow<Boolean>
        get() = discreteNavigator.isInDiscreteMode

    /**
     * 當前鄰居信息（供 UI 顯示方向指示器）
     */
    val currentNeighbors: StateFlow<NeighborMap?>
        get() = discreteNavigator.currentNeighbors

    /**
     * 獲取離散導航除錯資訊
     */
    fun getDiscreteNavigationDebugInfo(): String {
        return discreteNavigator.getDebugInfo()
    }

    // ============ 私有輔助方法 ============

    /**
     * 清除吸附狀態
     */
    private fun clearSnappingState() {
        _currentSnappedTarget.value = null
        _isSnapping.value = false
        _shouldHideCursor.value = false
        lastSnappedTarget = null
        discreteNavigator.onTargetSnapped(null)
    }
}
