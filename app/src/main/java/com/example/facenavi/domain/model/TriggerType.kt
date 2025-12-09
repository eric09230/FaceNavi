package com.example.facenavi.domain.model

/**
 * 觸發類型
 */
enum class TriggerType {
    INSTANT,        // 瞬間觸發（偵測到就觸發一次）
    CONTINUOUS      // 持續觸發（偵測期間持續執行）
}
