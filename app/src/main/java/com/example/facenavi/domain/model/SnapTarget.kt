package com.example.facenavi.domain.model

import android.graphics.Rect

/**
 * 吸附目標
 *
 * 代表螢幕上一個可點擊的元素
 */
data class SnapTarget(
    val bounds: Rect,           // 元素邊界
    val centerX: Float,         // 中心 X
    val centerY: Float,         // 中心 Y
    val className: String = "", // 元素類別名稱 (用於除錯)
    val contentDescription: String = "" // 內容描述 (用於除錯)
) {
    companion object {
        /**
         * 從 Rect 建立 SnapTarget
         */
        fun fromRect(rect: Rect, className: String = "", contentDescription: String = ""): SnapTarget {
            return SnapTarget(
                bounds = rect,
                centerX = rect.centerX().toFloat(),
                centerY = rect.centerY().toFloat(),
                className = className,
                contentDescription = contentDescription
            )
        }
    }

    /**
     * 計算到游標位置的距離
     */
    fun distanceTo(x: Float, y: Float): Float {
        val dx = centerX - x
        val dy = centerY - y
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    /**
     * 檢查游標是否在元素邊界內
     */
    fun containsPoint(x: Float, y: Float): Boolean {
        return bounds.contains(x.toInt(), y.toInt())
    }

    /**
     * 取得元素的寬度
     */
    val width: Int get() = bounds.width()

    /**
     * 取得元素的高度
     */
    val height: Int get() = bounds.height()

    /**
     * 檢查元素是否太大 (可能是容器而非按鈕)
     */
    fun isTooLarge(maxWidth: Int = 400, maxHeight: Int = 200): Boolean {
        return width > maxWidth || height > maxHeight
    }

    /**
     * 檢查元素是否太小 (可能是裝飾性元素)
     */
    fun isTooSmall(minSize: Int = 20): Boolean {
        return width < minSize || height < minSize
    }
}
