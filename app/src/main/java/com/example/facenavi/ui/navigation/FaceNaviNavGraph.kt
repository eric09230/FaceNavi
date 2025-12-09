package com.example.facenavi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.facenavi.domain.model.CalibrationItem
import com.example.facenavi.ui.calibration.CalibrationScreen
import com.example.facenavi.ui.calibration.CalibrationItemSelectorScreen
import com.example.facenavi.ui.calibration.ExpressionCalibrationScreen
import com.example.facenavi.ui.home.HomeScreen
import com.example.facenavi.ui.permission.PermissionScreen
import com.example.facenavi.ui.settings.GestureMappingScreen
import com.example.facenavi.ui.settings.GestureTestScreen
import com.example.facenavi.ui.combo.ComboActionScreen
import com.example.facenavi.ui.settings.SettingsScreen

@Composable
fun FaceNaviNavGraph(
    navController: NavHostController,
    startDestination: String,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    isServiceRunning: Boolean,
    isCalibrated: Boolean,
    onStartCalibrationCamera: () -> Unit,
    onStopCalibrationCamera: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Permissions.route) {
            PermissionScreen(
                onNavigateToDashboard = {
                    // Check if calibration is needed
                    if (isCalibrated) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Permissions.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.Calibration.route) {
                            popUpTo(Screen.Permissions.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.Calibration.route) {
            // Start camera for face detection during calibration
            androidx.compose.runtime.LaunchedEffect(Unit) {
                onStartCalibrationCamera()
            }
            androidx.compose.runtime.DisposableEffect(Unit) {
                onDispose {
                    onStopCalibrationCamera()
                }
            }

            CalibrationScreen(
                onCalibrationComplete = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Calibration.route) { inclusive = true }
                    }
                },
                onSkip = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Calibration.route) { inclusive = true }
                    }
                }
            )
        }

        // New simplified Home screen (iOS style)
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onNavigateToCalibration = {
                    navController.navigate(Screen.Calibration.route)
                },
                onNavigateToExpressionCalibration = {
                    navController.navigate(Screen.ExpressionCalibrationSelector.route)
                },
                onStartService = onStartService,
                onStopService = onStopService,
                isServiceRunning = isServiceRunning
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToCalibration = {
                    navController.navigate(Screen.Calibration.route)
                },
                onNavigateToGestureMapping = {
                    navController.navigate(Screen.GestureMapping.route)
                },
                onNavigateToGestureTest = {
                    navController.navigate(Screen.GestureTest.route)
                },
                onNavigateToComboAction = {
                    navController.navigate(Screen.ComboAction.route)
                },
                onNavigateToExpressionCalibration = {
                    navController.navigate(Screen.ExpressionCalibration.route)
                }
            )
        }

        composable(Screen.GestureMapping.route) {
            GestureMappingScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.GestureTest.route) {
            GestureTestScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.ComboAction.route) {
            ComboActionScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }
        // DeadZoneSettings 路由已移除，死區設定已整合到響應曲線設定中

        // 表情校正
        composable(Screen.ExpressionCalibration.route) {
            // 啟動相機以進行表情偵測
            androidx.compose.runtime.LaunchedEffect(Unit) {
                onStartCalibrationCamera()
            }
            androidx.compose.runtime.DisposableEffect(Unit) {
                onDispose {
                    onStopCalibrationCamera()
                }
            }

            ExpressionCalibrationScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToSelector = {
                    navController.navigate(Screen.ExpressionCalibrationSelector.route)
                },
                onNavigateToGestureTest = {
                    // 先返回到設定，再進入手勢測試
                    navController.navigate(Screen.GestureTest.route) {
                        popUpTo(Screen.ExpressionCalibration.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.ExpressionCalibrationSelector.route) {
            // 啟動相機以進行表情偵測
            androidx.compose.runtime.LaunchedEffect(Unit) {
                onStartCalibrationCamera()
            }
            androidx.compose.runtime.DisposableEffect(Unit) {
                onDispose {
                    onStopCalibrationCamera()
                }
            }

            CalibrationItemSelectorScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onStartCalibration = { selectedItems, includeBaseline ->
                    // 返回到 ExpressionCalibrationScreen 並開始選擇性校正
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        "selectedItems",
                        selectedItems.map { it.name }
                    )
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        "includeBaseline",
                        includeBaseline
                    )
                    navController.popBackStack()
                }
            )
        }
    }
}
