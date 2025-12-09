package com.example.facenavi.domain.model

/**
 * 手勢分類
 */
enum class GestureCategory(val displayName: String) {
    EYE_BLINK("眼睛眨眼"),
    EYE_DOUBLE_BLINK("連續眨眼"),   // 雙擊模式，防誤觸
    EYE_DIRECTION("眼睛方向"),      // 需要眼睛控制模式
    MOUTH("嘴巴"),
    EYEBROW("眉毛"),
    OTHER("其他"),
    SPECIAL("特殊")
}
