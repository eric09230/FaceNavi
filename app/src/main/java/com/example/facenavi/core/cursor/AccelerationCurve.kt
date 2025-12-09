package com.example.facenavi.core.cursor

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign

/**
 * Acceleration curve for cursor movement, similar to FPS game aiming mechanics.
 *
 * Implements velocity-based sensitivity:
 * - Slow/small head movements = precise, slow cursor movement (for fine aiming)
 * - Fast/large head movements = accelerated cursor movement (for quick repositioning)
 *
 * This is based on how games like Apex Legends, CS2, and Call of Duty handle
 * analog stick input with "response curves" or "acceleration curves".
 */
class AccelerationCurve(
    /**
     * Base sensitivity multiplier (1.0 = default)
     */
    private var baseSensitivity: Float = 1.0f,

    /**
     * Acceleration strength (0.0 = linear, 1.0 = strong acceleration)
     * Higher values mean more acceleration at high speeds
     */
    private var accelerationStrength: Float = 0.5f,

    /**
     * Threshold for when acceleration kicks in (normalized velocity 0-1)
     * Below this threshold, movement is linear/precise
     */
    private var accelerationThreshold: Float = 0.15f,

    /**
     * Maximum acceleration multiplier
     * Limits how much faster movement can get at high speeds
     */
    private var maxAcceleration: Float = 3.0f,

    /**
     * Curve type for the acceleration response
     */
    private var curveType: CurveType = CurveType.POWER
) {
    private var lastX: Float = 0f
    private var lastY: Float = 0f
    private var lastTimestamp: Long = 0L

    enum class CurveType {
        /**
         * Linear acceleration - simple multiplier based on velocity
         */
        LINEAR,

        /**
         * Power curve - smooth acceleration curve (like FPS games)
         * output = input^power, where power varies with velocity
         */
        POWER,

        /**
         * S-curve - smooth transition between low and high speed zones
         * Good for both precision and quick repositioning
         */
        S_CURVE
    }

    /**
     * Apply acceleration curve to input position.
     *
     * @param currentX Current raw X position (screen pixels)
     * @param currentY Current raw Y position (screen pixels)
     * @param timestamp Current timestamp in milliseconds
     * @param screenWidth Screen width for normalization
     * @param screenHeight Screen height for normalization
     * @return Pair of accelerated (X, Y) delta from center or last position
     */
    fun apply(
        currentX: Float,
        currentY: Float,
        timestamp: Long,
        screenWidth: Int,
        screenHeight: Int
    ): Pair<Float, Float> {
        if (lastTimestamp == 0L) {
            lastX = currentX
            lastY = currentY
            lastTimestamp = timestamp
            return currentX to currentY
        }

        val dt = (timestamp - lastTimestamp) / 1000f // seconds
        if (dt <= 0f) {
            return currentX to currentY
        }

        // Calculate raw delta (how much head moved)
        val deltaX = currentX - lastX
        val deltaY = currentY - lastY

        // Calculate velocity (pixels per second, normalized by screen size)
        val velocityX = abs(deltaX / dt) / screenWidth
        val velocityY = abs(deltaY / dt) / screenHeight
        val velocityMagnitude = kotlin.math.sqrt(velocityX * velocityX + velocityY * velocityY)

        // Apply acceleration curve based on velocity
        val accelerationMultiplier = calculateAcceleration(velocityMagnitude)

        // Apply acceleration to delta
        val acceleratedDeltaX = deltaX * accelerationMultiplier * baseSensitivity
        val acceleratedDeltaY = deltaY * accelerationMultiplier * baseSensitivity

        // Update state
        lastX = currentX
        lastY = currentY
        lastTimestamp = timestamp

        // Return new position (last position + accelerated delta)
        val newX = (currentX - deltaX) + acceleratedDeltaX
        val newY = (currentY - deltaY) + acceleratedDeltaY

        return newX to newY
    }

    /**
     * Calculate acceleration multiplier based on velocity.
     * Returns a value >= 1.0 that increases with velocity.
     *
     * 改進：使用軟閾值過渡，避免在閾值邊界產生突變
     */
    private fun calculateAcceleration(normalizedVelocity: Float): Float {
        // 軟閾值過渡區間（閾值的 50%）
        val softTransitionZone = accelerationThreshold * 0.5f
        val lowerBound = accelerationThreshold - softTransitionZone
        val upperBound = accelerationThreshold + softTransitionZone

        // 在過渡區間內使用平滑插值
        val transitionFactor = when {
            normalizedVelocity <= lowerBound -> 0f  // 完全在閾值以下
            normalizedVelocity >= upperBound -> 1f  // 完全在閾值以上
            else -> {
                // 使用 smoothstep 函數進行平滑過渡
                val t = (normalizedVelocity - lowerBound) / (upperBound - lowerBound)
                t * t * (3f - 2f * t)  // smoothstep: 3t² - 2t³
            }
        }

        // 如果完全在閾值以下，返回 1.0（無加速）
        if (transitionFactor == 0f) {
            return 1.0f
        }

        // Normalize velocity above threshold to 0-1 range
        val adjustedVelocity = ((normalizedVelocity - lowerBound) /
                               (1.0f - lowerBound)).coerceIn(0f, 1f)

        val rawAcceleration = when (curveType) {
            CurveType.LINEAR -> {
                // Linear: 1 + velocity * strength * (max - 1)
                1.0f + adjustedVelocity * accelerationStrength * (maxAcceleration - 1.0f)
            }

            CurveType.POWER -> {
                // Power curve: smooth exponential-like acceleration
                // Common in FPS games (similar to "classic" response curve)
                val power = 1.0f + accelerationStrength * 2.0f // 1.0 to 3.0
                val curved = adjustedVelocity.pow(1.0f / power)
                1.0f + curved * (maxAcceleration - 1.0f)
            }

            CurveType.S_CURVE -> {
                // S-curve: smooth transition using sigmoid-like function
                // Good for both precision at low speeds and quick repositioning
                val steepness = 3.0f + accelerationStrength * 7.0f // 3 to 10
                val sigmoid = 1.0f / (1.0f + kotlin.math.exp(-steepness * (adjustedVelocity - 0.5f)).toFloat())
                1.0f + sigmoid * (maxAcceleration - 1.0f)
            }
        }

        // 使用過渡因子混合：在過渡區間內平滑地從 1.0 過渡到完整加速值
        val acceleration = 1.0f + (rawAcceleration - 1.0f) * transitionFactor
        return acceleration.coerceIn(1.0f, maxAcceleration)
    }

    /**
     * Alternative method: Apply acceleration directly to normalized head pose delta.
     * Use this when working with pose changes rather than screen positions.
     */
    fun applyToDelta(
        deltaX: Float,
        deltaY: Float,
        dt: Float
    ): Pair<Float, Float> {
        if (dt <= 0f) {
            return deltaX to deltaY
        }

        // Calculate velocity magnitude
        val velocityX = abs(deltaX / dt)
        val velocityY = abs(deltaY / dt)
        val velocityMagnitude = kotlin.math.sqrt(velocityX * velocityX + velocityY * velocityY)

        // Normalize velocity (assume max expected velocity of ~2.0 rad/s for head movement)
        val normalizedVelocity = (velocityMagnitude / 2.0f).coerceIn(0f, 1f)

        // Apply acceleration
        val multiplier = calculateAcceleration(normalizedVelocity)

        return (deltaX * multiplier * baseSensitivity) to (deltaY * multiplier * baseSensitivity)
    }

    /**
     * Update acceleration curve parameters
     */
    fun updateParameters(
        baseSensitivity: Float = this.baseSensitivity,
        accelerationStrength: Float = this.accelerationStrength,
        accelerationThreshold: Float = this.accelerationThreshold,
        maxAcceleration: Float = this.maxAcceleration,
        curveType: CurveType = this.curveType
    ) {
        this.baseSensitivity = baseSensitivity
        this.accelerationStrength = accelerationStrength.coerceIn(0f, 1f)
        this.accelerationThreshold = accelerationThreshold.coerceIn(0f, 0.5f)
        this.maxAcceleration = maxAcceleration.coerceIn(1f, 5f)
        this.curveType = curveType
    }

    fun reset() {
        lastX = 0f
        lastY = 0f
        lastTimestamp = 0L
    }
}
