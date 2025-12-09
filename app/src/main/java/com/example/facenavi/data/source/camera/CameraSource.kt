package com.example.facenavi.data.source.camera

import android.graphics.Bitmap
import android.util.Range
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface CameraSource {
    val frameFlow: Flow<Pair<Bitmap, Long>>

    /**
     * 相機支援的 FPS 範圍
     */
    val supportedFpsRange: StateFlow<Range<Int>?>

    /**
     * 目前設定的目標 FPS
     */
    val currentTargetFps: StateFlow<Int>

    /**
     * 啟動相機
     * @param lifecycleOwner 生命週期擁有者
     * @param targetFps 目標幀率（預設 30）
     */
    fun start(lifecycleOwner: LifecycleOwner, targetFps: Int = 30)

    fun stop()

    /**
     * 更新目標 FPS（需重新綁定相機）
     */
    fun updateTargetFps(lifecycleOwner: LifecycleOwner, targetFps: Int)
}
