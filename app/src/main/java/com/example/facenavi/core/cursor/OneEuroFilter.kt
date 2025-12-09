package com.example.facenavi.core.cursor

import kotlin.math.abs

class OneEuroFilter(
    private val minCutoff: Double = 1.0,
    private val beta: Double = 0.007,
    private val dCutoff: Double = 1.0
) {
    private var x: LowPassFilter? = null
    private var dx: LowPassFilter? = null
    private var lastTime: Long = 0

    fun filter(value: Double, timestamp: Long): Double {
        if (x == null) {
            x = LowPassFilter(alpha(minCutoff, 1.0 / 60.0), value)
            dx = LowPassFilter(alpha(dCutoff, 1.0 / 60.0), 0.0)
            lastTime = timestamp
            return value
        }

        // timestamp is in milliseconds, convert to seconds
        val dt = (timestamp - lastTime) / 1000.0
        lastTime = timestamp

        // Guard against dt being 0 or negative (which causes NaN/Infinity)
        if (dt <= 0.0) {
            return x!!.lastValue
        }

        val edx = (value - x!!.lastValue) / dt

        // Guard against infinite/NaN values
        if (!edx.isFinite()) {
            return x!!.lastValue
        }

        dx!!.alpha = alpha(dCutoff, dt)
        val edxFiltered = dx!!.filter(edx)

        val cutoff = minCutoff + beta * abs(edxFiltered)
        x!!.alpha = alpha(cutoff, dt)

        return x!!.filter(value)
    }

    private fun alpha(cutoff: Double, dt: Double): Double {
        val tau = 1.0 / (2 * Math.PI * cutoff)
        return 1.0 / (1.0 + tau / dt)
    }

    fun reset() {
        x = null
        dx = null
    }
}

private class LowPassFilter(var alpha: Double, initValue: Double) {
    var lastValue: Double = initValue

    fun filter(value: Double): Double {
        lastValue = alpha * value + (1 - alpha) * lastValue
        return lastValue
    }
}
