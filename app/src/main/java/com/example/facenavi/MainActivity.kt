package com.example.facenavi

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.example.facenavi.core.cursor.CursorController
import com.example.facenavi.core.dwell.DwellDetector
import com.example.facenavi.core.vision.FaceDetector
import com.example.facenavi.data.repository.SettingsRepository
import com.example.facenavi.data.source.camera.CameraSource
import com.example.facenavi.domain.model.CameraFpsMode
import com.example.facenavi.service.FaceNaviAccessibilityService
import com.example.facenavi.service.OverlayService
import com.example.facenavi.service.ServiceStateManager
import com.example.facenavi.ui.navigation.FaceNaviNavGraph
import com.example.facenavi.ui.navigation.Screen
import com.example.facenavi.ui.theme.FaceNaviTheme
import com.example.facenavi.ui.theme.TechTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var cameraSource: CameraSource
    @Inject lateinit var faceDetector: FaceDetector
    @Inject lateinit var cursorController: CursorController
    @Inject lateinit var dwellDetector: DwellDetector
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var serviceStateManager: ServiceStateManager

    private var isServiceRunning by mutableStateOf(false)
    private var isCalibrated by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Load calibration status with timeout to prevent ANR
        runBlocking {
            val calibration = withTimeoutOrNull(500L) {
                settingsRepository.calibrationFlow.first()
            }
            isCalibrated = calibration?.isCalibrated ?: false
        }

        // Load settings and calibration data and apply to controllers
        lifecycleScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                dwellDetector.updateSettings(
                    settings.dwellEnabled,
                    settings.dwellTimeMs,
                    settings.dwellRadiusPx
                )
                // Update acceleration curve settings
                cursorController.updateAccelerationSettings(settings)
            }
        }

        lifecycleScope.launch {
            settingsRepository.calibrationFlow.collect { calibration ->
                cursorController.setCalibrationData(calibration)
                isCalibrated = calibration.isCalibrated
            }
        }

        setContent {
            val navController = rememberNavController()

            // Determine start destination based on permissions
            val startDestination = remember {
                val hasCameraPermission = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

                val hasOverlayPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Settings.canDrawOverlays(this)
                } else {
                    true
                }

                val hasAccessibilityPermission = FaceNaviAccessibilityService.isEnabled(this)

                if (hasCameraPermission && hasOverlayPermission && hasAccessibilityPermission) {
                    if (isCalibrated) {
                        Screen.Home.route  // Use new Home screen instead of Dashboard
                    } else {
                        Screen.Calibration.route
                    }
                } else {
                    Screen.Permissions.route
                }
            }

            // Wrap in FaceNaviTheme for Light/Dark mode support
            FaceNaviTheme {
                androidx.compose.material3.Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    FaceNaviNavGraph(
                        navController = navController,
                        startDestination = startDestination,
                        onStartService = { startFaceNaviService() },
                        onStopService = { stopFaceNaviService() },
                        isServiceRunning = isServiceRunning,
                        isCalibrated = isCalibrated,
                        onStartCalibrationCamera = { startCalibrationCamera() },
                        onStopCalibrationCamera = { stopCalibrationCamera() }
                    )
                }
            }
        }
    }

    /**
     * Start camera for calibration (no overlay service, just face detection)
     */
    private fun startCalibrationCamera() {
        android.util.Log.d("FaceNavi", "Starting calibration camera")
        // Reset face detector to clear timestamp state before starting camera
        // This prevents MediaPipe timestamp crash when camera is restarted
        faceDetector.reset()

        // Get FPS setting and start camera
        lifecycleScope.launch {
            val settings = settingsRepository.settingsFlow.first()
            val targetFps = when (settings.cameraFpsMode) {
                CameraFpsMode.CUSTOM -> settings.customFps
                else -> settings.cameraFpsMode.targetFps
            }
            cameraSource.start(this@MainActivity, targetFps)
            android.util.Log.d("FaceNavi", "Calibration camera started with $targetFps FPS")

            // Camera -> FaceDetector
            cameraSource.frameFlow.collect { (bitmap, timestamp) ->
                faceDetector.processImage(bitmap, timestamp)
            }
        }
    }

    /**
     * Stop camera after calibration
     */
    private fun stopCalibrationCamera() {
        android.util.Log.d("FaceNavi", "Stopping calibration camera")
        cameraSource.stop()
    }

    private fun startFaceNaviService() {
        android.util.Log.d("FaceNavi", "startFaceNaviService called")

        // Start the OverlayService which now handles all face tracking
        val intent = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }

        serviceStateManager.setState(com.example.facenavi.domain.model.NavState.RUNNING)
        isServiceRunning = true
        android.util.Log.d("FaceNavi", "FaceNavi service started")
    }

    private fun stopFaceNaviService() {
        android.util.Log.d("FaceNavi", "stopFaceNaviService called")
        stopService(Intent(this, OverlayService::class.java))
        serviceStateManager.setState(com.example.facenavi.domain.model.NavState.IDLE)
        isServiceRunning = false
    }

    override fun onDestroy() {
        super.onDestroy()
        // Note: We don't stop the service here anymore.
        // The service should continue running in the background.
        // User must explicitly stop it via the Dashboard.
    }
}
