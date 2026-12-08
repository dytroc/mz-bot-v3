package io.github.dytroc.data.points

import kotlin.random.Random.Default.nextLong

class PointRange(var min: Int, var max: Int) {
    fun pick() = nextLong(min.toLong(), max + 1L)

    operator fun plusAssign(value: Int) {
        min += value
        max += value
    }

    operator fun minusAssign(value: Int) {
        min -= value
        max -= value
    }

    operator fun timesAssign(value: Double) {
        min = (min * value).toInt()
        max = (max * value).toInt()
    }

    operator fun divAssign(value: Double) {
        min = (min / value).toInt()
        max = (max / value).toInt()
    }

    operator fun times(value: Double) = PointRange(
        (min / value).toInt(),
        (max / value).toInt(),
    )
}