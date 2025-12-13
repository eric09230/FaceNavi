package com.example.facenavi.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.facenavi.core.playback.FullscreenDetector
import com.example.facenavi.di.PlaybackEntryPoint
import com.example.facenavi.domain.model.SnapTarget
import com.example.facenavi.domain.model.SystemAction
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * 無障礙服務
 *
 * 負責執行系統級操作，包括點擊、滑動、全域導航、媒體控制等。
 *
 * 二次開發指南：
 * 1. 新增操作：在 executeAction() 中加入對應的處理
 * 2. 注意 minApiLevel：某些操作需要特定 API 版本
 * 3. 緊急停止：長按音量鍵 3 秒可停止服務
 */
class FaceNaviAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var volumeDownPressTime: Long = 0L
    private val handler = Handler(Looper.getMainLooper())

    // 全螢幕偵測器 (透過 Hilt EntryPoint 獲取)
    private var fullscreenDetector: FullscreenDetector? = null

    companion object {
        private const val TAG = "FaceNaviAccessibility"
        private const val EMERGENCY_STOP_THRESHOLD = 3000L // 3 seconds

        private var instance: FaceNaviAccessibilityService? = null

        // 操作流（由 ActionExecutor 發送）
        val actionFlow = MutableSharedFlow<Pair<SystemAction, Pair<Float, Float>>>(
            extraBufferCapacity = 64
        )

        // 含參數的操作流
        val actionWithParamFlow = MutableSharedFlow<Triple<SystemAction, Pair<Float, Float>, String?>>(
            extraBufferCapacity = 64
        )

        // 可點擊元素列表 (供 TargetSnapper 使用)
        private val _clickableTargets = MutableStateFlow<List<SnapTarget>>(emptyList())
        val clickableTargets: StateFlow<List<SnapTarget>> = _clickableTargets

        fun isRunning(): Boolean = instance != null

        fun getInstance(): FaceNaviAccessibilityService? = instance

        /**
         * 檢查無障礙服務是否在系統設定中啟用
         */
        fun isEnabled(context: Context): Boolean {
            val service = "${context.packageName}/${FaceNaviAccessibilityService::class.java.name}"
            val enabledServices = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            return enabledServices?.contains(service) == true
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this

        // 初始化全螢幕偵測器
        initFullscreenDetector()

        // 監聽操作流
        serviceScope.launch {
            try {
                actionFlow.collect { (action, position) ->
                    try {
                        executeAction(action, position.first, position.second)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error executing action $action: ${e.message}", e)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in action flow collection: ${e.message}", e)
            }
        }

        // 監聽含參數的操作流
        serviceScope.launch {
            try {
                actionWithParamFlow.collect { (action, position, param) ->
                    try {
                        executeAction(action, position.first, position.second, param)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error executing action $action: ${e.message}", e)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in action with param flow collection: ${e.message}", e)
            }
        }

        Log.i(TAG, "Accessibility service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 當視窗內容變更時，更新可點擊元素列表和全螢幕狀態
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                // 延遲更新，避免頻繁呼叫
                handler.removeCallbacks(updateClickableTargetsRunnable)
                handler.postDelayed(updateClickableTargetsRunnable, 100)

                // 更新全螢幕狀態
                updateFullscreenState()
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                // 延遲更新，避免頻繁呼叫
                handler.removeCallbacks(updateClickableTargetsRunnable)
                handler.postDelayed(updateClickableTargetsRunnable, 100)
            }
        }
    }

    /**
     * 初始化全螢幕偵測器
     */
    private fun initFullscreenDetector() {
        try {
            val entryPoint = EntryPointAccessors.fromApplication(
                applicationContext,
                PlaybackEntryPoint::class.java
            )
            fullscreenDetector = entryPoint.fullscreenDetector()

            // 設置螢幕尺寸
            val windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val displayMetrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getMetrics(displayMetrics)
            fullscreenDetector?.updateScreenMetrics(displayMetrics)

            Log.i(TAG, "FullscreenDetector initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing FullscreenDetector: ${e.message}", e)
        }
    }

    /**
     * 更新全螢幕狀態
     */
    private fun updateFullscreenState() {
        try {
            val windowList = windows?.toList()
            val foregroundPackage = rootInActiveWindow?.packageName?.toString()
            fullscreenDetector?.onWindowsChanged(windowList, foregroundPackage)
        } catch (e: Exception) {
            Log.w(TAG, "Error updating fullscreen state: ${e.message}")
        }
    }

    private val updateClickableTargetsRunnable = Runnable {
        updateClickableTargets()
    }

    /**
     * 掃描並更新螢幕上所有可點擊的元素
     */
    private fun updateClickableTargets() {
        try {
            val root = rootInActiveWindow ?: return
            val targets = mutableListOf<SnapTarget>()
            findClickableNodes(root, targets)
            _clickableTargets.value = targets
            Log.d(TAG, "Updated clickable targets: ${targets.size} elements found")
        } catch (e: Exception) {
            Log.e(TAG, "Error updating clickable targets: ${e.message}", e)
        }
    }

    /**
     * 遞迴查找所有可點擊的節點
     *
     * 擴展偵測邏輯：
     * 1. isClickable - 標準可點擊屬性
     * 2. isCheckable - 可勾選的元素（checkbox, switch）
     * 3. ACTION_CLICK - 支援點擊動作的元素
     * 4. 特定類別名稱 - Button, ImageButton, CheckBox 等
     * 5. 向上遍歷 - 子元素有內容但不可點擊時，檢查父節點
     */
    private fun findClickableNodes(
        node: AccessibilityNodeInfo,
        targets: MutableList<SnapTarget>,
        addedBounds: MutableSet<String> = mutableSetOf() // 避免重複添加相同邊界的目標
    ) {
        try {
            // 檢查節點是否可見
            if (!node.isVisibleToUser) {
                // 不可見的節點，直接處理子節點
                processChildNodes(node, targets, addedBounds)
                return
            }

            // 擴展的可點擊判斷邏輯
            val isInteractive = isNodeInteractive(node)

            if (isInteractive) {
                val rect = Rect()
                node.getBoundsInScreen(rect)

                // 過濾無效的邊界
                if (rect.width() > 0 && rect.height() > 0) {
                    val boundsKey = "${rect.left},${rect.top},${rect.right},${rect.bottom}"

                    // 避免重複添加相同位置的目標
                    if (!addedBounds.contains(boundsKey)) {
                        addedBounds.add(boundsKey)

                        val className = node.className?.toString() ?: ""
                        val contentDesc = node.contentDescription?.toString() ?: ""

                        targets.add(
                            SnapTarget.fromRect(
                                rect = rect,
                                className = className,
                                contentDescription = contentDesc
                            )
                        )
                    }
                }
            } else {
                // 節點本身不可互動，但如果有內容（text 或 contentDescription），
                // 檢查是否有可點擊的父節點
                val hasContent = !node.text.isNullOrEmpty() || !node.contentDescription.isNullOrEmpty()
                if (hasContent && node.isEnabled) {
                    tryAddClickableParent(node, targets, addedBounds)
                }
            }

            // 遞迴處理子節點
            processChildNodes(node, targets, addedBounds)
        } catch (e: Exception) {
            // 忽略個別節點的錯誤，繼續處理其他節點
        }
    }

    /**
     * 向上遍歷尋找可點擊的父節點
     *
     * 用於處理 RecyclerView 項目、CardView 等情況，
     * 這些情況下子元素（如 TextView）有內容但不可點擊，
     * 而父容器才是真正可點擊的元素。
     */
    private fun tryAddClickableParent(
        node: AccessibilityNodeInfo,
        targets: MutableList<SnapTarget>,
        addedBounds: MutableSet<String>,
        maxDepth: Int = 5 // 最多向上遍歷 5 層
    ) {
        var current: AccessibilityNodeInfo? = node.parent
        var depth = 0

        while (current != null && depth < maxDepth) {
            try {
                // 檢查父節點是否可點擊
                if (current.isClickable || current.isCheckable) {
                    val rect = Rect()
                    current.getBoundsInScreen(rect)

                    if (rect.width() > 0 && rect.height() > 0) {
                        val boundsKey = "${rect.left},${rect.top},${rect.right},${rect.bottom}"

                        if (!addedBounds.contains(boundsKey)) {
                            addedBounds.add(boundsKey)

                            val className = current.className?.toString() ?: ""
                            val contentDesc = current.contentDescription?.toString()
                                ?: node.contentDescription?.toString()
                                ?: node.text?.toString()
                                ?: ""

                            targets.add(
                                SnapTarget.fromRect(
                                    rect = rect,
                                    className = className,
                                    contentDescription = contentDesc
                                )
                            )
                            Log.d(TAG, "Found clickable parent: $className for child content: $contentDesc")
                        }
                    }
                    break // 找到可點擊的父節點後停止
                }

                // 繼續向上
                val parent = current.parent
                current.recycle()
                current = parent
                depth++
            } catch (e: Exception) {
                break
            }
        }

        // 清理
        try {
            current?.recycle()
        } catch (e: Exception) {
            // ignore
        }
    }

    /**
     * 判斷節點是否可互動（擴展的可點擊判斷）
     *
     * 改進版：增加更多偵測方式以捕捉各種 UI 框架的可點擊元素
     */
    private fun isNodeInteractive(node: AccessibilityNodeInfo): Boolean {
        // 1. 標準可點擊屬性
        if (node.isClickable) return true

        // 2. 可勾選的元素
        if (node.isCheckable) return true

        // 3. 檢查是否支援點擊動作
        val actions = node.actionList
        if (actions != null) {
            for (action in actions) {
                if (action.id == AccessibilityNodeInfo.ACTION_CLICK ||
                    action.id == AccessibilityNodeInfo.ACTION_SELECT ||
                    action.id == AccessibilityNodeInfo.ACTION_LONG_CLICK) {
                    return true
                }
            }
        }

        // 4. 檢查特定的類別名稱（常見的可點擊 UI 元件）
        val className = node.className?.toString() ?: ""
        val interactiveClasses = listOf(
            // 標準 Android View
            "Button", "ImageButton", "CheckBox", "RadioButton",
            "Switch", "ToggleButton", "CompoundButton", "Spinner",
            "EditText", "AutoCompleteTextView", "SearchView",
            // Material 元件
            "CardView", "Chip", "FloatingActionButton", "ExtendedFloatingActionButton",
            "MaterialButton", "MaterialCardView", "ShapeableImageView",
            "Tab", "TabLayout", "NavigationBarItemView", "BottomNavigationItemView",
            "NavigationRailItemView", "MenuItem",
            // RecyclerView / ListView 項目
            "RecyclerView", "ListView", "GridView",
            // Compose 相關
            "ComposeView", "AndroidComposeView",
            // 其他常見
            "ImageView", "IconButton", "AppCompatImageButton", "AppCompatButton",
            "MaterialTextView", "AppCompatTextView"
        )
        if (interactiveClasses.any { className.contains(it, ignoreCase = true) }) {
            return true
        }

        // 5. 檢查 Compose 的可點擊元素（透過 role 或 contentDescription）
        // Compose 的 clickable modifier 通常會設置 contentDescription 或 stateDescription
        if (node.contentDescription != null && node.isEnabled) {
            // 如果有 contentDescription 且 enabled，可能是可互動的
            // 但需要排除純文字標籤
            val desc = node.contentDescription.toString().lowercase()
            if (desc.contains("button") || desc.contains("click") ||
                desc.contains("tap") || desc.contains("press") ||
                desc.contains("選擇") || desc.contains("點擊") || desc.contains("按鈕") ||
                desc.contains("toggle") || desc.contains("switch") || desc.contains("開關") ||
                desc.contains("menu") || desc.contains("選單") || desc.contains("更多")) {
                return true
            }
        }

        // 6. 可聚焦且啟用的元素（通常表示可互動）
        // 注意：這會增加一些誤判，但能捕捉更多可點擊元素
        if (node.isFocusable && node.isEnabled && !node.isScrollable) {
            // 排除純文字的 TextView（通常不可點擊）
            if (!className.endsWith("TextView") || node.contentDescription != null) {
                return true
            }
        }

        // 7. 檢查是否有 viewIdResourceName（有 ID 的元素更可能是互動元素）
        val viewId = node.viewIdResourceName
        if (viewId != null && node.isEnabled) {
            val idLower = viewId.lowercase()
            if (idLower.contains("button") || idLower.contains("btn") ||
                idLower.contains("click") || idLower.contains("action") ||
                idLower.contains("item") || idLower.contains("card") ||
                idLower.contains("toggle") || idLower.contains("switch")) {
                return true
            }
        }

        return false
    }

    /**
     * 處理子節點
     */
    private fun processChildNodes(
        node: AccessibilityNodeInfo,
        targets: MutableList<SnapTarget>,
        addedBounds: MutableSet<String> = mutableSetOf()
    ) {
        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (child != null) {
                findClickableNodes(child, targets, addedBounds)
                child.recycle()
            }
        }
    }

    /**
     * 手動觸發更新可點擊元素 (供外部呼叫)
     */
    fun refreshClickableTargets() {
        updateClickableTargets()
    }

    override fun onInterrupt() {
        Log.w(TAG, "Accessibility service interrupted")
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    volumeDownPressTime = System.currentTimeMillis()
                }
                KeyEvent.ACTION_UP -> {
                    val duration = System.currentTimeMillis() - volumeDownPressTime
                    if (duration >= EMERGENCY_STOP_THRESHOLD) {
                        triggerEmergencyStop()
                        return true // 消耗事件以防止音量變化
                    }
                }
            }
        }
        return super.onKeyEvent(event)
    }

    private fun triggerEmergencyStop() {
        Log.i(TAG, "Emergency stop triggered via volume key")
        serviceScope.launch {
            ServiceStateManager.getInstance()?.emergencyStop("Volume key long press")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        serviceScope.cancel()
        Log.i(TAG, "Accessibility service destroyed")
    }

    /**
     * 執行系統操作
     */
    private fun executeAction(action: SystemAction, x: Float, y: Float, parameter: String? = null) {
        // 檢查 API 等級
        if (Build.VERSION.SDK_INT < action.minApiLevel) {
            Log.w(TAG, "Action ${action.name} requires API ${action.minApiLevel}, current is ${Build.VERSION.SDK_INT}")
            return
        }

        when (action) {
            // ==================== 基本操作 ====================
            SystemAction.CLICK -> performClick(x, y)
            SystemAction.DOUBLE_CLICK -> performDoubleClick(x, y)
            SystemAction.LONG_PRESS -> performLongPress(x, y)

            // ==================== 滾動操作 ====================
            SystemAction.SCROLL_UP -> performScroll(x, y, 0f, -500f)
            SystemAction.SCROLL_DOWN -> performScroll(x, y, 0f, 500f)
            SystemAction.SCROLL_LEFT -> performScrollHorizontal(x, y, -500f)
            SystemAction.SCROLL_RIGHT -> performScrollHorizontal(x, y, 500f)

            // ==================== 導航操作 ====================
            SystemAction.HOME -> performGlobalAction(GLOBAL_ACTION_HOME)
            SystemAction.BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
            SystemAction.RECENTS -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            SystemAction.NOTIFICATIONS -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            SystemAction.QUICK_SETTINGS -> performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)

            // ==================== 媒體控制 ====================
            SystemAction.MEDIA_PLAY_PAUSE -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            SystemAction.MEDIA_NEXT -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            SystemAction.MEDIA_PREVIOUS -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            SystemAction.MEDIA_FAST_FORWARD -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)
            SystemAction.MEDIA_REWIND -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_REWIND)
            SystemAction.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE)
            SystemAction.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER)

            // ==================== 系統操作 ====================
            SystemAction.TAKE_SCREENSHOT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
                }
            }
            SystemAction.LOCK_SCREEN -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                }
            }
            SystemAction.POWER_DIALOG -> performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
            SystemAction.SPLIT_SCREEN -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
                }
            }

            // ==================== 游標控制 ====================
            SystemAction.PAUSE_CURSOR -> {
                // 由 ActionExecutor 處理
            }
            SystemAction.RESET_CENTER -> {
                // 由 ActionExecutor 處理
            }

            // ==================== 模式控制 ====================
            SystemAction.TOGGLE_EYE_CONTROL_MODE -> {
                // 由 ActionExecutor/GestureProcessor 處理
            }

            // ==================== App 啟動 ====================
            SystemAction.LAUNCH_APP -> {
                parameter?.let { packageName ->
                    launchApp(packageName)
                }
            }

            // ==================== 無操作 ====================
            SystemAction.NONE -> {
                // no-op
            }
        }
    }

    // === 基本手勢操作 ===

    private fun performClick(x: Float, y: Float) {
        if (!isValidCoordinate(x, y)) {
            Log.w(TAG, "Invalid click coordinates: ($x, $y)")
            return
        }

        val path = Path().apply { moveTo(x, y) }

        try {
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
                .build()
            dispatchGesture(gesture, null, null)
            Log.d(TAG, "Click at ($x, $y)")
        } catch (e: Exception) {
            Log.e(TAG, "Error performing click: ${e.message}", e)
        }
    }

    private fun performDoubleClick(x: Float, y: Float) {
        if (!isValidCoordinate(x, y)) {
            Log.w(TAG, "Invalid double click coordinates: ($x, $y)")
            return
        }

        performClick(x, y)
        handler.postDelayed({ performClick(x, y) }, 100)
        Log.d(TAG, "Double click at ($x, $y)")
    }

    private fun performLongPress(x: Float, y: Float) {
        if (!isValidCoordinate(x, y)) {
            Log.w(TAG, "Invalid long press coordinates: ($x, $y)")
            return
        }

        val path = Path().apply { moveTo(x, y) }

        try {
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 1000))
                .build()
            dispatchGesture(gesture, null, null)
            Log.d(TAG, "Long press at ($x, $y)")
        } catch (e: Exception) {
            Log.e(TAG, "Error performing long press: ${e.message}", e)
        }
    }

    private fun performScroll(x: Float, y: Float, dx: Float, dy: Float) {
        if (!isValidCoordinate(x, y)) {
            Log.w(TAG, "Invalid scroll coordinates: ($x, $y)")
            return
        }

        val path = Path().apply {
            moveTo(x, y)
            lineTo(x + dx, y + dy)
        }

        try {
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
                .build()
            dispatchGesture(gesture, null, null)
            Log.d(TAG, "Scroll from ($x, $y) by ($dx, $dy)")
        } catch (e: Exception) {
            Log.e(TAG, "Error performing scroll: ${e.message}", e)
        }
    }

    private fun performScrollHorizontal(x: Float, y: Float, dx: Float) {
        performScroll(x, y, dx, 0f)
    }

    // === 媒體控制 ===

    private fun dispatchMediaKey(keyCode: Int) {
        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val downEvent = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
            val upEvent = KeyEvent(KeyEvent.ACTION_UP, keyCode)
            audioManager.dispatchMediaKeyEvent(downEvent)
            audioManager.dispatchMediaKeyEvent(upEvent)
            Log.d(TAG, "Media key dispatched: $keyCode")
        } catch (e: Exception) {
            Log.e(TAG, "Error dispatching media key: ${e.message}", e)
        }
    }

    private fun adjustVolume(direction: Int) {
        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.adjustVolume(direction, AudioManager.FLAG_SHOW_UI)
            Log.d(TAG, "Volume adjusted: $direction")
        } catch (e: Exception) {
            Log.e(TAG, "Error adjusting volume: ${e.message}", e)
        }
    }

    // === App 啟動 ===

    private fun launchApp(packageName: String) {
        try {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                Log.d(TAG, "Launched app: $packageName")
            } else {
                Log.w(TAG, "Cannot find launch intent for: $packageName")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error launching app $packageName: ${e.message}", e)
        }
    }

    // === 工具函數 ===

    private fun isValidCoordinate(x: Float, y: Float): Boolean {
        return x.isFinite() && y.isFinite() && x >= 0 && y >= 0
    }
}
