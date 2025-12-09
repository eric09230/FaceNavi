package com.example.facenavi.domain.model

/**
 * 游標控制模式枚舉
 *
 * 二次開發指南：
 * 1. 新增模式：加入新枚舉值
 * 2. 在 CursorControllerStrategyFactory 加入對應實作
 * 3. 在 SettingsScreen 加入 UI 選項
 */
enum class CursorControlMode(
    val displayName: String,
    val description: String,
    val isExperimental: Boolean = false
) {
    HEAD_POSE_OPTIMIZED(
        displayName = "頭部追蹤（優化）",
        description = "使用 MediaPipe Head Pose，搭配優化的濾波與死區參數",
        isExperimental = false
    ),
    LANDMARK_DIRECT(
        displayName = "鼻尖追蹤",
        description = "直接追蹤鼻尖 landmark 位置，避開 Head Pose 內部計算誤差",
        isExperimental = false
    ),
    TDDDFA_V2(
        displayName = "3DDFA_V2（進階）",
        description = "使用 3DDFA_V2 模型進行高精度頭部姿態估計",
        isExperimental = true
    );

    companion object {
        /**
         * 取得可用的模式列表
         * @param includeExperimental 是否包含實驗性模式
         */
        fun getAvailableModes(includeExperimental: Boolean = false): List<CursorControlMode> =
            entries.filter { !it.isExperimental || includeExperimental }

        val DEFAULT = HEAD_POSE_OPTIMIZED
    }
}
