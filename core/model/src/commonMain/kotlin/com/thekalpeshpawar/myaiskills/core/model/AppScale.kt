package com.thekalpeshpawar.myaiskills.core.model

import kotlin.jvm.JvmInline

/**
 * How big everything in the app is shown.
 *
 * @property percent A multiple of 10 from 80 to 200, for example `110`.
 */
@JvmInline
value class AppScale private constructor(val percent: Int) {
    val factor: Float get() = percent / 100f

    /** The next bigger size, or the same one at the upper limit. */
    fun bigger(): AppScale = of(percent + STEP)

    /** The next smaller size, or the same one at the lower limit. */
    fun smaller(): AppScale = of(percent - STEP)

    companion object {
        private const val STEP = 10
        private val percents = 80..200

        val Normal = AppScale(100)
        val Smallest = AppScale(percents.first)
        val Biggest = AppScale(percents.last)

        /** Returns the nearest allowed size. */
        fun of(percent: Int): AppScale = AppScale(percent.coerceIn(percents) / STEP * STEP)
    }
}
