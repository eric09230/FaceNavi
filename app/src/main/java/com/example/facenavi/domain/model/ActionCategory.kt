package com.example.facenavi.domain.model

/**
 * 操作分類
 */
enum class ActionCategory(val displayName: String) {
    BASIC("基本操作"),
    SCROLL("滾動操作"),
    NAVIGATION("導航操作"),
    MEDIA("媒體控制"),
    SYSTEM("系統操作"),
    CURSOR("游標控制"),
    MODE("模式控制"),
    APP("App 啟動"),
    NONE("無")
}
