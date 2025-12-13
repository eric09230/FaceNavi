package com.example.facenavi.core.playback

import android.graphics.Rect
import android.util.DisplayMetrics
import android.util.Log
import android.view.accessibility.AccessibilityWindowInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 偵測全螢幕狀態
 *
 * 透過 AccessibilityService 提供的 window 資訊判斷當前是否為全螢幕模式。
 *
 * 偵測邏輯：
 * 1. 檢查系統 UI 視窗 (狀態列/導航列) 是否存在
 * 2. 檢查應用程式視窗是否覆蓋整個螢幕
 *
 * 當系統 UI 隱藏或應用視窗佔滿螢幕時，認定為全螢幕模式。
 */
@Singleton
class FullscreenDetector @Inject constructor() {

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen

    private val _foregroundPackage = MutableStateFlow<String?>(null)
    val foregroundPackage: StateFlow<String?> = _foregroundPackage

    private var screenWidth: Int = 0
    private var screenHeight: Int = 0

    // 狀態列和導航列的典型高度閾值 (dp 轉 px 後的近似值)
    private var statusBarMaxHeight: Int = 150
    private var navBarMaxHeight: Int = 200

    /**
     * 更新螢幕尺寸
     * 應在 AccessibilityService 啟動時呼叫
     */
    fun updateScreenMetrics(metrics: DisplayMetrics) {
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels

        // 根據螢幕密度調整閾值
        val density = metrics.density
        statusBarMaxHeight = (80 * density).toInt()  // 約 80dp
        navBarMaxHeight = (100 * density).toInt()    // 約 100dp

        Log.d(TAG, "Screen metrics updated: ${screenWidth}x${screenHeight}, density=$density")
    }

    /**
     * 當視窗狀態變化時呼叫
     *
     * @param windows AccessibilityService 提供的視窗列表
     * @param foregroundPackageName 當前前台應用的 package name
     */
    fun onWindowsChanged(windows: List<AccessibilityWindowInfo>?, foregroundPackageName: String?) {
        _foregroundPackage.value = foregroundPackageName

        if (windows == null || windows.isEmpty() || screenWidth == 0 || screenHeight == 0) {
            // 無法判斷，保持原狀態
            return
        }

        // 方法 1: 檢查系統 UI 視窗是否存在
        var hasStatusBar = false
        var hasNavigationBar = false

        windows.forEach { window ->
            if (window.type == AccessibilityWindowInfo.TYPE_SYSTEM) {
                val bounds = Rect()
                window.getBoundsInScreen(bounds)

                if (isStatusBarWindow(bounds)) {
                    hasStatusBar = true
                }
                if (isNavigationBarWindow(bounds)) {
                    hasNavigationBar = true
                }
            }
        }

        // 方法 2: 檢查應用視窗是否覆蓋整個螢幕
        val appWindow = windows.find {
            it.type == AccessibilityWindowInfo.TYPE_APPLICATION
        }
        val isWindowFullscreen = appWindow?.let { window ->
            val bounds = Rect()
            window.getBoundsInScreen(bounds)
            // 允許一些誤差 (10px)
            bounds.width() >= screenWidth - 10 && bounds.height() >= screenHeight - 10
        } ?: false

        // 綜合判斷：
        // - 沒有狀態列且沒有導航列 → 全螢幕
        // - 或者應用視窗覆蓋整個螢幕 → 全螢幕
        val wasFullscreen = _isFullscreen.value
        val isFullscreen = (!hasStatusBar && !hasNavigationBar) || isWindowFullscreen

        _isFullscreen.value = isFullscreen

        if (wasFullscreen != isFullscreen) {
            Log.d(TAG, "Fullscreen state changed: $isFullscreen " +
                    "(statusBar=$hasStatusBar, navBar=$hasNavigationBar, windowFull=$isWindowFullscreen)")
        }
    }

    /**
     * 判斷是否為狀態列視窗
     * 特徵：位於螢幕頂部，高度較小
     */
    private fun isStatusBarWindow(bounds: Rect): Boolean {
        return bounds.top == 0 &&
               bounds.height() < statusBarMaxHeight &&
               bounds.width() >= screenWidth - 10
    }

    /**
     * 判斷是否為導航列視窗
     * 特徵：位於螢幕底部或側邊，高度/寬度較小
     */
    private fun isNavigationBarWindow(bounds: Rect): Boolean {
        // 底部導航列
        val isBottomNav = bounds.bottom >= screenHeight - 10 &&
                          bounds.height() < navBarMaxHeight &&
                          bounds.width() >= screenWidth - 10

        // 側邊導航列 (平板或橫向模式)
        val isSideNav = (bounds.left == 0 || bounds.right >= screenWidth - 10) &&
                        bounds.width() < navBarMaxHeight &&
                        bounds.height() >= screenHeight - 10

        return isBottomNav || isSideNav
    }

    /**
     * 重置狀態
     */
    fun reset() {
        _isFullscreen.value = false
        _foregroundPackage.value = null
    }

    companion object {
        private const val TAG = "FullscreenDetector"
    }
}
