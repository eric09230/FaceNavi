package com.example.facenavi.domain.model

import java.util.UUID

/**
 * 組合動作資料模型
 *
 * 一個手勢可以觸發多個動作序列，依序執行。
 * 支援移動到指定位置、點擊、滾動等操作的組合。
 *
 * 使用情境：
 * 1. 快捷操作：一個手勢快速完成固定位置的操作
 * 2. 自動化流程：執行一連串自動化步驟
 * 3. 輔助定位：幫助難以精準控制游標的使用者快速到達目標
 *
 * 二次開發指南：
 * 1. 新增步驟類型：在 ComboStepType 加入新類型
 * 2. 修改執行邏輯：在 ComboActionExecutor 處理
 */
data class ComboAction(
    val id: String = UUID.randomUUID().toString(),
    val name: String,                           // 使用者自訂名稱
    val description: String = "",               // 描述說明
    val gesture: FaceGesture,                   // 觸發手勢
    val steps: List<ComboStep>,                 // 動作序列
    val enabled: Boolean = true,                // 是否啟用
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        /**
         * 建立簡單的「移動 + 點擊」組合
         */
        fun createMoveAndClick(
            name: String,
            gesture: FaceGesture,
            position: ScreenPosition
        ): ComboAction = ComboAction(
            name = name,
            gesture = gesture,
            steps = listOf(
                ComboStep(
                    type = ComboStepType.MOVE_TO_POSITION,
                    position = position,
                    delayAfterMs = 100
                ),
                ComboStep(
                    type = ComboStepType.SYSTEM_ACTION,
                    systemAction = SystemAction.CLICK,
                    delayAfterMs = 0
                )
            )
        )

        /**
         * 建立「移動 + 雙擊」組合
         */
        fun createMoveAndDoubleClick(
            name: String,
            gesture: FaceGesture,
            position: ScreenPosition
        ): ComboAction = ComboAction(
            name = name,
            gesture = gesture,
            steps = listOf(
                ComboStep(
                    type = ComboStepType.MOVE_TO_POSITION,
                    position = position,
                    delayAfterMs = 100
                ),
                ComboStep(
                    type = ComboStepType.SYSTEM_ACTION,
                    systemAction = SystemAction.DOUBLE_CLICK,
                    delayAfterMs = 0
                )
            )
        )
    }

    /**
     * 取得動作序列的簡短描述
     */
    fun getStepsDescription(): String {
        return steps.mapIndexed { index, step ->
            "${index + 1}. ${step.getDescription()}"
        }.joinToString(" → ")
    }

    /**
     * 計算總執行時間（預估）
     */
    fun getTotalDurationMs(): Long {
        return steps.sumOf { it.delayAfterMs + it.getEstimatedDurationMs() }
    }
}

/**
 * 組合動作步驟
 */
data class ComboStep(
    val id: String = UUID.randomUUID().toString(),
    val type: ComboStepType,                    // 步驟類型
    val systemAction: SystemAction? = null,     // 系統操作（當 type 為 SYSTEM_ACTION 時）
    val position: ScreenPosition? = null,       // 位置（當 type 為 MOVE_TO_POSITION 時）
    val relativeOffset: ScreenOffset? = null,   // 相對偏移（當 type 為 MOVE_RELATIVE 時）
    val waitDurationMs: Long = 0,               // 等待時間（當 type 為 WAIT 時）
    val delayAfterMs: Long = 0,                 // 此步驟完成後的延遲時間
    val parameter: String? = null               // 額外參數
) {
    /**
     * 取得步驟描述
     */
    fun getDescription(): String {
        return when (type) {
            ComboStepType.MOVE_TO_POSITION -> {
                position?.let { "移動到 (${it.x.toInt()}, ${it.y.toInt()})" } ?: "移動到位置"
            }
            ComboStepType.MOVE_RELATIVE -> {
                relativeOffset?.let { "相對移動 (${it.dx.toInt()}, ${it.dy.toInt()})" } ?: "相對移動"
            }
            ComboStepType.SYSTEM_ACTION -> {
                when (systemAction) {
                    SystemAction.LAUNCH_APP -> {
                        parameter?.let { pkg ->
                            // 簡化包名顯示
                            val appName = pkg.substringAfterLast('.')
                            "啟動 $appName"
                        } ?: "啟動 App"
                    }
                    else -> systemAction?.displayName ?: "系統操作"
                }
            }
            ComboStepType.WAIT -> {
                "等待 ${waitDurationMs}ms"
            }
        }
    }

    /**
     * 取得預估執行時間
     */
    fun getEstimatedDurationMs(): Long {
        return when (type) {
            ComboStepType.MOVE_TO_POSITION -> 50
            ComboStepType.MOVE_RELATIVE -> 50
            ComboStepType.SYSTEM_ACTION -> {
                when (systemAction) {
                    SystemAction.LONG_PRESS -> 1000
                    SystemAction.DOUBLE_CLICK -> 200
                    else -> 50
                }
            }
            ComboStepType.WAIT -> waitDurationMs
        }
    }

    companion object {
        /**
         * 建立移動到位置步驟
         */
        fun moveToPosition(position: ScreenPosition, delayAfterMs: Long = 0) = ComboStep(
            type = ComboStepType.MOVE_TO_POSITION,
            position = position,
            delayAfterMs = delayAfterMs
        )

        /**
         * 建立系統操作步驟
         */
        fun systemAction(action: SystemAction, delayAfterMs: Long = 0) = ComboStep(
            type = ComboStepType.SYSTEM_ACTION,
            systemAction = action,
            delayAfterMs = delayAfterMs
        )

        /**
         * 建立等待步驟
         */
        fun wait(durationMs: Long) = ComboStep(
            type = ComboStepType.WAIT,
            waitDurationMs = durationMs
        )

        /**
         * 建立相對移動步驟
         */
        fun moveRelative(offset: ScreenOffset, delayAfterMs: Long = 0) = ComboStep(
            type = ComboStepType.MOVE_RELATIVE,
            relativeOffset = offset,
            delayAfterMs = delayAfterMs
        )
    }
}

/**
 * 組合步驟類型
 */
enum class ComboStepType(
    val displayName: String,
    val description: String
) {
    MOVE_TO_POSITION(
        displayName = "移動到位置",
        description = "將游標移動到指定的螢幕位置"
    ),
    MOVE_RELATIVE(
        displayName = "相對移動",
        description = "將游標相對於當前位置移動指定的偏移量"
    ),
    SYSTEM_ACTION(
        displayName = "系統操作",
        description = "執行系統操作（點擊、滾動、導航等）"
    ),
    WAIT(
        displayName = "等待",
        description = "等待指定的時間後再執行下一步"
    )
}

/**
 * 螢幕位置（絕對座標）
 */
data class ScreenPosition(
    val x: Float,
    val y: Float
) {
    companion object {
        val ZERO = ScreenPosition(0f, 0f)

        /**
         * 從螢幕百分比建立位置
         * @param xPercent X 軸百分比 (0.0 ~ 1.0)
         * @param yPercent Y 軸百分比 (0.0 ~ 1.0)
         * @param screenWidth 螢幕寬度
         * @param screenHeight 螢幕高度
         */
        fun fromPercent(
            xPercent: Float,
            yPercent: Float,
            screenWidth: Int,
            screenHeight: Int
        ) = ScreenPosition(
            x = xPercent * screenWidth,
            y = yPercent * screenHeight
        )
    }

    /**
     * 轉換為百分比位置
     */
    fun toPercent(screenWidth: Int, screenHeight: Int): Pair<Float, Float> {
        return Pair(x / screenWidth, y / screenHeight)
    }
}

/**
 * 螢幕偏移量（相對座標）
 */
data class ScreenOffset(
    val dx: Float,
    val dy: Float
) {
    companion object {
        val ZERO = ScreenOffset(0f, 0f)
    }
}
