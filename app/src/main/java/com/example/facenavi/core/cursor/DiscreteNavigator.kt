package com.example.facenavi.core.cursor

import android.content.res.Resources
import android.util.Log
import com.example.facenavi.core.gesture.DirectionEvent
import com.example.facenavi.core.gesture.DirectionGestureDetector
import com.example.facenavi.domain.model.HeadPose
import com.example.facenavi.domain.model.SnapTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 离散导航模式
 */
enum class DiscreteNavigationMode(
    val displayName: String,
    val description: String
) {
    OFF("关闭", "始终使用连续吸附"),
    AUTO("自动", "密集区域自动切换到方向导航"),
    ALWAYS("始终", "吸附后始终使用方向导航")
}

/**
 * 离散导航器
 *
 * 当吸附到元素后，根据方向手势（转头→回正）切换到邻居元素。
 * 解决密集元素区域难以精准选择的问题。
 *
 * 工作流程：
 * 1. TargetSnapper 吸附到元素后通知 DiscreteNavigator
 * 2. DiscreteNavigator 判断是否进入离散模式
 * 3. 在离散模式下，DirectionGestureDetector 检测方向手势
 * 4. 方向手势触发后，通过 SpatialNeighborIndex 找到邻居并切换
 *
 * 二次开发指南：
 * - 修改 shouldEnterDiscreteMode() 调整自动进入条件
 * - 修改 handleDirectionEvent() 调整导航逻辑
 * - 可扩展为支持更复杂的导航策略（如对角线）
 */
@Singleton
class DiscreteNavigator @Inject constructor(
    private val directionDetector: DirectionGestureDetector,
    private val neighborIndex: SpatialNeighborIndex
) {
    companion object {
        private const val TAG = "DiscreteNavigator"
    }

    // ============ 配置参数 ============

    /** 离散导航模式 */
    var mode: DiscreteNavigationMode = DiscreteNavigationMode.AUTO

    /** 密集区域判定半径 (dp) */
    var densityRadiusDp: Float = 80f

    /** 密集区域判定阈值（邻居数量） */
    var densityThreshold: Int = 2

    // ============ 状态 ============

    /** 是否处于离散导航模式 */
    private val _isInDiscreteMode = MutableStateFlow(false)
    val isInDiscreteMode: StateFlow<Boolean> = _isInDiscreteMode

    /** 当前邻居信息（供 UI 显示方向指示器）*/
    private val _currentNeighbors = MutableStateFlow<NeighborMap?>(null)
    val currentNeighbors: StateFlow<NeighborMap?> = _currentNeighbors

    /** 当前吸附的目标 */
    private var currentTarget: SnapTarget? = null

    /** 所有可吸附目标 */
    private var allTargets: List<SnapTarget> = emptyList()

    /** 螢幕密度 */
    private val density: Float = Resources.getSystem().displayMetrics.density

    // ============ 公开方法 ============

    /**
     * 更新目标列表
     */
    fun updateTargets(targets: List<SnapTarget>) {
        allTargets = targets
        // 如果当前有吸附目标，更新邻居信息
        currentTarget?.let { updateNeighbors(it) }
    }

    /**
     * 当 TargetSnapper 吸附到新目标时调用
     *
     * @param target 新吸附的目标，null 表示脱离吸附
     */
    fun onTargetSnapped(target: SnapTarget?) {
        currentTarget = target

        if (target == null) {
            // 脱离吸附，退出离散模式
            exitDiscreteMode()
            return
        }

        // 判断是否应该进入离散模式
        when (mode) {
            DiscreteNavigationMode.OFF -> {
                exitDiscreteMode()
            }
            DiscreteNavigationMode.ALWAYS -> {
                enterDiscreteMode(target)
            }
            DiscreteNavigationMode.AUTO -> {
                if (shouldEnterDiscreteMode(target)) {
                    enterDiscreteMode(target)
                } else {
                    exitDiscreteMode()
                }
            }
        }
    }

    /**
     * 处理头部姿态，检测方向手势并导航
     *
     * @param headPose 当前头部姿态
     * @return 如果切换了目标，返回新目标；否则返回 null
     */
    fun processHeadPose(headPose: HeadPose): SnapTarget? {
        // 不在离散模式，不处理
        if (!_isInDiscreteMode.value) return null

        // 检测方向手势
        val directionEvent = directionDetector.process(headPose) ?: return null

        // 处理方向事件
        return handleDirectionEvent(directionEvent)
    }

    /**
     * 处理方向事件
     *
     * @param event 方向事件
     * @return 新的吸附目标，如果没有邻居则返回 null
     */
    fun handleDirectionEvent(event: DirectionEvent): SnapTarget? {
        val neighbors = _currentNeighbors.value ?: return null
        val newTarget = neighbors.getNeighborInDirection(event)

        if (newTarget != null) {
            Log.d(TAG, "Navigate ${event.name}: ${currentTarget?.contentDescription} -> ${newTarget.contentDescription}")
            currentTarget = newTarget
            updateNeighbors(newTarget)
            return newTarget
        } else {
            Log.d(TAG, "No neighbor in direction ${event.name}")
            return null
        }
    }

    /**
     * 同步中心点到 DirectionGestureDetector
     */
    fun recenterDirection(headPose: HeadPose) {
        directionDetector.recenter(headPose)
    }

    /**
     * 重置状态
     */
    fun reset() {
        currentTarget = null
        allTargets = emptyList()
        _isInDiscreteMode.value = false
        _currentNeighbors.value = null
        directionDetector.reset()
    }

    /**
     * 更新配置
     */
    fun updateConfig(
        mode: DiscreteNavigationMode = this.mode,
        densityRadiusDp: Float = this.densityRadiusDp,
        densityThreshold: Int = this.densityThreshold,
        turnThreshold: Float = directionDetector.turnThreshold,
        returnThreshold: Float = directionDetector.returnThreshold,
        cooldownMs: Long = directionDetector.cooldownMs
    ) {
        this.mode = mode
        this.densityRadiusDp = densityRadiusDp
        this.densityThreshold = densityThreshold
        directionDetector.updateConfig(turnThreshold, returnThreshold, cooldownMs)
    }

    /**
     * 获取当前状态信息（用于调试）
     */
    fun getDebugInfo(): String {
        val neighbors = _currentNeighbors.value
        return buildString {
            append("Mode: ${mode.name}, ")
            append("Active: ${_isInDiscreteMode.value}, ")
            append("Target: ${currentTarget?.contentDescription ?: "none"}, ")
            append("Neighbors: L=${neighbors?.left != null}, R=${neighbors?.right != null}, ")
            append("U=${neighbors?.up != null}, D=${neighbors?.down != null}, ")
            append("Gesture: ${directionDetector.getCurrentState()}")
        }
    }

    // ============ 私有方法 ============

    /**
     * 判断是否应该进入离散模式
     */
    private fun shouldEnterDiscreteMode(target: SnapTarget): Boolean {
        val radiusPx = densityRadiusDp * density
        return neighborIndex.isDenseArea(allTargets, target, radiusPx, densityThreshold)
    }

    /**
     * 进入离散导航模式
     */
    private fun enterDiscreteMode(target: SnapTarget) {
        if (!_isInDiscreteMode.value) {
            Log.d(TAG, "Entering discrete mode for: ${target.contentDescription}")
        }
        _isInDiscreteMode.value = true
        updateNeighbors(target)
    }

    /**
     * 退出离散导航模式
     */
    private fun exitDiscreteMode() {
        if (_isInDiscreteMode.value) {
            Log.d(TAG, "Exiting discrete mode")
        }
        _isInDiscreteMode.value = false
        _currentNeighbors.value = null
        directionDetector.reset()
    }

    /**
     * 更新邻居信息
     */
    private fun updateNeighbors(target: SnapTarget) {
        _currentNeighbors.value = neighborIndex.buildIndex(allTargets, target)
    }
}
