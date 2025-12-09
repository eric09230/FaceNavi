package com.example.facenavi.domain.model

/**
 * 系統操作枚舉
 *
 * 二次開發指南：
 * 1. 新增操作：在對應類別區塊加入新枚舉值
 * 2. 設定 minApiLevel：確保相容性
 * 3. 設定 requiresParameter：是否需要額外參數（如 App 包名）
 * 4. 在 ActionExecutor 加入執行邏輯
 */
enum class SystemAction(
    val displayName: String,              // 繁體中文顯示名稱
    val description: String,              // 描述文字
    val category: ActionCategory,         // 操作分類
    val minApiLevel: Int = 26,            // 最低 API 需求
    val requiresParameter: Boolean = false // 是否需要額外參數
) {
    // ==================== 基本操作 ====================
    CLICK(
        displayName = "單擊",
        description = "在游標位置點擊",
        category = ActionCategory.BASIC,
        minApiLevel = 24
    ),
    DOUBLE_CLICK(
        displayName = "雙擊",
        description = "在游標位置雙擊",
        category = ActionCategory.BASIC,
        minApiLevel = 24
    ),
    LONG_PRESS(
        displayName = "長按",
        description = "在游標位置長按",
        category = ActionCategory.BASIC,
        minApiLevel = 24
    ),

    // ==================== 滾動操作 ====================
    SCROLL_UP(
        displayName = "向上滾動",
        description = "頁面向上滾動",
        category = ActionCategory.SCROLL,
        minApiLevel = 24
    ),
    SCROLL_DOWN(
        displayName = "向下滾動",
        description = "頁面向下滾動",
        category = ActionCategory.SCROLL,
        minApiLevel = 24
    ),
    SCROLL_LEFT(
        displayName = "向左滾動",
        description = "頁面向左滾動",
        category = ActionCategory.SCROLL,
        minApiLevel = 24
    ),
    SCROLL_RIGHT(
        displayName = "向右滾動",
        description = "頁面向右滾動",
        category = ActionCategory.SCROLL,
        minApiLevel = 24
    ),

    // ==================== 導航操作 ====================
    HOME(
        displayName = "主畫面",
        description = "返回主畫面",
        category = ActionCategory.NAVIGATION,
        minApiLevel = 16
    ),
    BACK(
        displayName = "返回",
        description = "返回上一頁",
        category = ActionCategory.NAVIGATION,
        minApiLevel = 16
    ),
    RECENTS(
        displayName = "最近應用",
        description = "開啟最近應用程式",
        category = ActionCategory.NAVIGATION,
        minApiLevel = 16
    ),
    NOTIFICATIONS(
        displayName = "通知面板",
        description = "下拉通知面板",
        category = ActionCategory.NAVIGATION,
        minApiLevel = 16
    ),
    QUICK_SETTINGS(
        displayName = "快速設定",
        description = "開啟快速設定面板",
        category = ActionCategory.NAVIGATION,
        minApiLevel = 17
    ),

    // ==================== 媒體控制 ====================
    MEDIA_PLAY_PAUSE(
        displayName = "播放/暫停",
        description = "切換播放狀態",
        category = ActionCategory.MEDIA,
        minApiLevel = 19
    ),
    MEDIA_NEXT(
        displayName = "下一首",
        description = "下一首/下一集",
        category = ActionCategory.MEDIA,
        minApiLevel = 19
    ),
    MEDIA_PREVIOUS(
        displayName = "上一首",
        description = "上一首/上一集",
        category = ActionCategory.MEDIA,
        minApiLevel = 19
    ),
    MEDIA_FAST_FORWARD(
        displayName = "快轉",
        description = "快進",
        category = ActionCategory.MEDIA,
        minApiLevel = 19
    ),
    MEDIA_REWIND(
        displayName = "倒帶",
        description = "快退",
        category = ActionCategory.MEDIA,
        minApiLevel = 19
    ),
    VOLUME_UP(
        displayName = "音量增加",
        description = "增加音量",
        category = ActionCategory.MEDIA,
        minApiLevel = 1
    ),
    VOLUME_DOWN(
        displayName = "音量減少",
        description = "減少音量",
        category = ActionCategory.MEDIA,
        minApiLevel = 1
    ),

    // ==================== 系統操作 ====================
    TAKE_SCREENSHOT(
        displayName = "截圖",
        description = "擷取螢幕畫面",
        category = ActionCategory.SYSTEM,
        minApiLevel = 28
    ),
    LOCK_SCREEN(
        displayName = "鎖定螢幕",
        description = "鎖定裝置",
        category = ActionCategory.SYSTEM,
        minApiLevel = 28
    ),
    POWER_DIALOG(
        displayName = "電源選單",
        description = "開啟電源選單",
        category = ActionCategory.SYSTEM,
        minApiLevel = 21
    ),
    SPLIT_SCREEN(
        displayName = "分割畫面",
        description = "切換分割畫面模式",
        category = ActionCategory.SYSTEM,
        minApiLevel = 24
    ),

    // ==================== 游標控制 ====================
    PAUSE_CURSOR(
        displayName = "暫停游標",
        description = "暫時停止游標追蹤",
        category = ActionCategory.CURSOR
    ),
    RESET_CENTER(
        displayName = "重置中心",
        description = "重新校正中心點",
        category = ActionCategory.CURSOR
    ),

    // ==================== 模式控制 ====================
    TOGGLE_EYE_CONTROL_MODE(
        displayName = "切換眼睛控制模式",
        description = "啟動/關閉眼睛方向控制",
        category = ActionCategory.MODE
    ),

    // ==================== App 啟動 ====================
    LAUNCH_APP(
        displayName = "啟動 App",
        description = "啟動指定的應用程式",
        category = ActionCategory.APP,
        requiresParameter = true  // 需要 App 包名參數
    ),

    // ==================== 無操作 ====================
    NONE(
        displayName = "無動作",
        description = "不執行任何操作",
        category = ActionCategory.NONE
    );

    companion object {
        /** 取得所有可用於映射的操作（排除 NONE） */
        fun getMappableActions(): List<SystemAction> =
            entries.filter { it != NONE }

        /** 依分類取得操作 */
        fun getByCategory(category: ActionCategory): List<SystemAction> =
            entries.filter { it.category == category && it != NONE }

        /** 取得當前裝置支援的操作 */
        fun getSupportedActions(apiLevel: Int = android.os.Build.VERSION.SDK_INT): List<SystemAction> =
            entries.filter { it.minApiLevel <= apiLevel && it != NONE }
    }
}
