package com.example.facenavi.domain.model

data class FaceData(
    val landmarks: List<Landmark>,
    val headPose: HeadPose,
    val blendshapes: Map<String, Float>,
    val timestamp: Long
)

data class Landmark(
    val x: Float,
    val y: Float,
    val z: Float
)

data class HeadPose(
    val pitch: Float,
    val yaw: Float,
    val roll: Float
)
