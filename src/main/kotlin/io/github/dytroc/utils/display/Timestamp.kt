package io.github.dytroc.utils.display

import kotlin.time.Instant

// Code from Kord Extensions
sealed class TimestampType(val string: String?) {

    object Default : TimestampType(null)

    object ShortDateTime : TimestampType(":f")

    object LongDateTime : TimestampType(":F")

    object ShortDate : TimestampType(":d")

    object LongDate : TimestampType(":D")

    object ShortTime : TimestampType(":t")

    object LongTime : TimestampType(":T")

    object RelativeTime : TimestampType(":R")

    fun format(value: Long) = "<t:$value${string ?: ""}>"
    fun format(value: String) = "<t:$value${string ?: ""}>"

    companion object {
        fun fromFormatSpecifier(string: String?): TimestampType? {
            return when (string) {
                "f" -> ShortDateTime
                "F" -> LongDateTime
                "d" -> ShortDate
                "D" -> LongDate
                "t" -> ShortTime
                "T" -> LongTime
                "R" -> RelativeTime
                null -> Default
                else -> null
            }
        }
    }
}

fun Instant.toDiscord(format: TimestampType): String = format.format(epochSeconds)