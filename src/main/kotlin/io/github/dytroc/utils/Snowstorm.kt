package io.github.dytroc.utils

import dev.kord.common.entity.Snowflake

object Snowstorm {
    fun Snowflake.match(value: ULong) = this.value == value

    val String.snow
        get() = Snowflake(this)

    val ULong.snow
        get() = Snowflake(this)

    val Snowflake.long
        get() = value.toLong()
}