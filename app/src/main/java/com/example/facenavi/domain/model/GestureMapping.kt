package com.example.facenavi.domain.model

import java.util.UUID

/**
 * 手勢映射資料模型
 *
 * IFTTT 風格：一個手勢對應一個操作
 * 使用者可建立無限個映射規則
 */
data class GestureMapping(
    val id: String = UUID.randomUUID().toString(),
    val gesture: FaceGesture,
    val action: SystemAction,
    val enabled: Boolean = true,
    val priority: Int = 0,                    // 優先順序（數字越大越優先）
    val actionParameter: String? = null       // 操作參數（如 App 包名）
) {
    companion object {
        fun createDefault(gesture: FaceGesture, action: SystemAction) =
            GestureMapping(gesture = gesture, action = action)

        fun createAppLaunch(gesture: FaceGesture, packageName: String) =
            GestureMapping(
                gesture = gesture,
                action = SystemAction.LAUNCH_APP,
                actionParameter = packageName
            )
    }
}
