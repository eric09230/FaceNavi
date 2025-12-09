package com.example.facenavi.core.vision

import android.graphics.Bitmap
import com.example.facenavi.domain.model.FaceData
import kotlinx.coroutines.flow.Flow

interface FaceDetector {
    val faceDataFlow: Flow<FaceData?>
    fun processImage(bitmap: Bitmap, timestamp: Long)
    fun close()

    /**
     * Reset the face detector state.
     * Call this before restarting camera or recalibration to avoid timestamp issues.
     */
    fun reset()
}
