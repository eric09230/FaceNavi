package com.example.facenavi.ui.navigation

sealed class Screen(val route: String) {
    object Permissions : Screen("permissions")
    object Calibration : Screen("calibration")
    object Dashboard : Screen("dashboard")
    object Settings : Screen("settings")
    object GestureMapping : Screen("gesture_mapping")
    object GestureTest : Screen("gesture_test")
    object ComboAction : Screen("combo_action")
    // DeadZoneSettings 已移除，死區設定已整合到響應曲線設定中

    // 表情校正
    object ExpressionCalibration : Screen("expression_calibration")
    object ExpressionCalibrationSelector : Screen("expression_calibration_selector")
}
