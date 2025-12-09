package com.example.facenavi.domain.model

import kotlin.math.sqrt

/**
 * Represents the quality assessment of a calibration session.
 * Used to provide feedback to users about their calibration quality.
 */
data class CalibrationQuality(
    val stabilityScore: Float,     // 0-1: Head stability during calibration (1 = very stable)
    val rangeScore: Float,         // 0-1: Movement range coverage (1 = excellent range)
    val overallScore: Float,       // Combined score (weighted average)
    val recommendation: String,    // User-friendly recommendation text
    val isAcceptable: Boolean      // Whether calibration quality is acceptable
) {
    companion object {
        /**
         * Calculate calibration quality from collected head pose samples.
         *
         * @param headPoses List of HeadPose samples collected during calibration
         * @return CalibrationQuality assessment
         */
        fun calculate(headPoses: List<HeadPose>): CalibrationQuality {
            if (headPoses.isEmpty()) {
                return CalibrationQuality(
                    stabilityScore = 0f,
                    rangeScore = 0f,
                    overallScore = 0f,
                    recommendation = "No data collected. Please try again.",
                    isAcceptable = false
                )
            }

            // Calculate standard deviation for stability assessment
            val yawValues = headPoses.map { it.yaw }
            val pitchValues = headPoses.map { it.pitch }

            val yawStdDev = yawValues.standardDeviation()
            val pitchStdDev = pitchValues.standardDeviation()

            // Stability score: Lower standard deviation = more stable
            // Expected stable stdDev < 0.1, so we normalize
            val avgStdDev = (yawStdDev + pitchStdDev) / 2f
            val stabilityScore = (1f - avgStdDev * 5f).coerceIn(0f, 1f)

            // Range score: How much of the expected range was covered
            // Expected yaw range: ~0.6-0.8 radians, pitch range: ~0.4-0.5 radians
            val yawRange = (yawValues.maxOrNull() ?: 0f) - (yawValues.minOrNull() ?: 0f)
            val pitchRange = (pitchValues.maxOrNull() ?: 0f) - (pitchValues.minOrNull() ?: 0f)

            val yawRangeScore = (yawRange / 0.8f).coerceIn(0f, 1f)
            val pitchRangeScore = (pitchRange / 0.5f).coerceIn(0f, 1f)
            val rangeScore = (yawRangeScore + pitchRangeScore) / 2f

            // Overall score: weighted average (range is more important for usability)
            val overallScore = (stabilityScore * 0.4f + rangeScore * 0.6f)

            // Generate recommendation based on scores
            val recommendation = when {
                overallScore >= 0.8f -> "Excellent calibration!"
                overallScore >= 0.6f -> "Good calibration"
                rangeScore < 0.4f && stabilityScore >= 0.6f ->
                    "Try moving your head more to cover a larger range"
                stabilityScore < 0.4f && rangeScore >= 0.6f ->
                    "Try to keep your head steadier during calibration"
                rangeScore < 0.4f && stabilityScore < 0.4f ->
                    "Move slowly but cover the full range of motion"
                overallScore >= 0.5f -> "Acceptable calibration"
                else -> "Consider recalibrating for better accuracy"
            }

            return CalibrationQuality(
                stabilityScore = stabilityScore,
                rangeScore = rangeScore,
                overallScore = overallScore,
                recommendation = recommendation,
                isAcceptable = overallScore >= 0.5f
            )
        }

        /**
         * Calculate standard deviation of a list of floats.
         */
        private fun List<Float>.standardDeviation(): Float {
            if (isEmpty()) return 0f
            val mean = average().toFloat()
            val variance = map { (it - mean) * (it - mean) }.average().toFloat()
            return sqrt(variance)
        }
    }

    /**
     * Get star rating (1-5) based on overall score.
     */
    fun getStarRating(): Int {
        return when {
            overallScore >= 0.9f -> 5
            overallScore >= 0.7f -> 4
            overallScore >= 0.5f -> 3
            overallScore >= 0.3f -> 2
            else -> 1
        }
    }
}

/**
 * Calibration mode selection.
 */
enum class CalibrationMode {
    /** Manual 5-point calibration */
    MANUAL,
    /** Automatic calibration by natural head movement */
    AUTO
}
