package com.example.facenavi.core.cursor

import com.example.facenavi.domain.model.SnapTarget
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * 邻居映射
 *
 * 记录当前目标的四方向邻居
 */
data class NeighborMap(
    val left: SnapTarget? = null,
    val right: SnapTarget? = null,
    val up: SnapTarget? = null,
    val down: SnapTarget? = null
) {
    /** 是否有任何邻居 */
    val hasAnyNeighbor: Boolean
        get() = left != null || right != null || up != null || down != null

    /** 邻居数量 */
    val neighborCount: Int
        get() = listOfNotNull(left, right, up, down).size

    /** 根据方向获取邻居 */
    fun getNeighborInDirection(direction: com.example.facenavi.core.gesture.DirectionEvent): SnapTarget? {
        return when (direction) {
            com.example.facenavi.core.gesture.DirectionEvent.LEFT -> left
            com.example.facenavi.core.gesture.DirectionEvent.RIGHT -> right
            com.example.facenavi.core.gesture.DirectionEvent.UP -> up
            com.example.facenavi.core.gesture.DirectionEvent.DOWN -> down
        }
    }
}

/**
 * 空间邻居索引
 *
 * 计算当前目标的四方向邻居，用于离散导航模式。
 *
 * 邻居判定规则：
 * - rightNeighbor: X 轴中心在当前目标右侧，且 Y 轴有重叠
 * - leftNeighbor: X 轴中心在当前目标左侧，且 Y 轴有重叠
 * - upNeighbor: Y 轴中心在当前目标上方，且 X 轴有重叠
 * - downNeighbor: Y 轴中心在当前目标下方，且 X 轴有重叠
 *
 * 当有多个候选时，选择距离最近的。
 *
 * 二次开发指南：
 * - overlapThreshold: 调整重叠判定的宽松度
 * - 可以扩展为支持对角线方向（UP_LEFT, UP_RIGHT 等）
 */
@Singleton
class SpatialNeighborIndex @Inject constructor() {

    /**
     * 重叠判定的最小百分比
     * 例如 0.3 表示至少要有 30% 的重叠才视为同一行/列
     */
    var overlapThreshold: Float = 0.3f

    /**
     * 为指定目标建立邻居索引
     *
     * @param targets 所有可吸附目标
     * @param current 当前吸附的目标
     * @return 四方向邻居映射
     */
    fun buildIndex(targets: List<SnapTarget>, current: SnapTarget): NeighborMap {
        if (targets.isEmpty()) return NeighborMap()

        // 过滤掉当前目标自身
        val candidates = targets.filter { it != current && it.bounds != current.bounds }

        var leftNeighbor: SnapTarget? = null
        var rightNeighbor: SnapTarget? = null
        var upNeighbor: SnapTarget? = null
        var downNeighbor: SnapTarget? = null

        var leftDistance = Float.MAX_VALUE
        var rightDistance = Float.MAX_VALUE
        var upDistance = Float.MAX_VALUE
        var downDistance = Float.MAX_VALUE

        for (candidate in candidates) {
            // 检查水平方向邻居（需要 Y 轴重叠）
            if (hasVerticalOverlap(current, candidate)) {
                val horizontalDistance = candidate.centerX - current.centerX

                if (horizontalDistance > 0) {
                    // 候选在右侧
                    if (horizontalDistance < rightDistance) {
                        rightDistance = horizontalDistance
                        rightNeighbor = candidate
                    }
                } else if (horizontalDistance < 0) {
                    // 候选在左侧
                    val absDistance = abs(horizontalDistance)
                    if (absDistance < leftDistance) {
                        leftDistance = absDistance
                        leftNeighbor = candidate
                    }
                }
            }

            // 检查垂直方向邻居（需要 X 轴重叠）
            if (hasHorizontalOverlap(current, candidate)) {
                val verticalDistance = candidate.centerY - current.centerY

                if (verticalDistance < 0) {
                    // 候选在上方（Y 值较小）
                    val absDistance = abs(verticalDistance)
                    if (absDistance < upDistance) {
                        upDistance = absDistance
                        upNeighbor = candidate
                    }
                } else if (verticalDistance > 0) {
                    // 候选在下方（Y 值较大）
                    if (verticalDistance < downDistance) {
                        downDistance = verticalDistance
                        downNeighbor = candidate
                    }
                }
            }
        }

        return NeighborMap(
            left = leftNeighbor,
            right = rightNeighbor,
            up = upNeighbor,
            down = downNeighbor
        )
    }

    /**
     * 计算指定范围内的邻居密度
     *
     * @param targets 所有可吸附目标
     * @param current 当前吸附的目标
     * @param radiusPx 检测半径（像素）
     * @return 范围内的邻居数量
     */
    fun calculateDensity(targets: List<SnapTarget>, current: SnapTarget, radiusPx: Float): Int {
        return targets.count { candidate ->
            candidate != current &&
                    candidate.bounds != current.bounds &&
                    candidate.distanceTo(current.centerX, current.centerY) <= radiusPx
        }
    }

    /**
     * 检查是否为密集区域
     *
     * @param targets 所有可吸附目标
     * @param current 当前吸附的目标
     * @param radiusPx 检测半径（像素）
     * @param threshold 密度阈值
     * @return 是否为密集区域
     */
    fun isDenseArea(
        targets: List<SnapTarget>,
        current: SnapTarget,
        radiusPx: Float,
        threshold: Int
    ): Boolean {
        return calculateDensity(targets, current, radiusPx) >= threshold
    }

    // ============ 私有方法 ============

    /**
     * 检查两个目标是否有垂直重叠（用于判断水平邻居）
     *
     * 垂直重叠 = Y 轴范围有交集
     */
    private fun hasVerticalOverlap(a: SnapTarget, b: SnapTarget): Boolean {
        val aTop = a.bounds.top.toFloat()
        val aBottom = a.bounds.bottom.toFloat()
        val bTop = b.bounds.top.toFloat()
        val bBottom = b.bounds.bottom.toFloat()

        // 计算重叠范围
        val overlapTop = maxOf(aTop, bTop)
        val overlapBottom = minOf(aBottom, bBottom)
        val overlapHeight = overlapBottom - overlapTop

        if (overlapHeight <= 0) return false

        // 计算重叠百分比（相对于较小的元素）
        val minHeight = minOf(aBottom - aTop, bBottom - bTop)
        val overlapRatio = overlapHeight / minHeight

        return overlapRatio >= overlapThreshold
    }

    /**
     * 检查两个目标是否有水平重叠（用于判断垂直邻居）
     *
     * 水平重叠 = X 轴范围有交集
     */
    private fun hasHorizontalOverlap(a: SnapTarget, b: SnapTarget): Boolean {
        val aLeft = a.bounds.left.toFloat()
        val aRight = a.bounds.right.toFloat()
        val bLeft = b.bounds.left.toFloat()
        val bRight = b.bounds.right.toFloat()

        // 计算重叠范围
        val overlapLeft = maxOf(aLeft, bLeft)
        val overlapRight = minOf(aRight, bRight)
        val overlapWidth = overlapRight - overlapLeft

        if (overlapWidth <= 0) return false

        // 计算重叠百分比（相对于较小的元素）
        val minWidth = minOf(aRight - aLeft, bRight - bLeft)
        val overlapRatio = overlapWidth / minWidth

        return overlapRatio >= overlapThreshold
    }
}
