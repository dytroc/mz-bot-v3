package io.github.dytroc.utils

import io.github.dytroc.zone
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.previousOrSame
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

object Timekeeper {
    private val LocalDate.startOfDay
        get() = atStartOfDayIn(zone)

    val startOfDay
        get() = Clock.System.now().toLocalDateTime(zone).date.startOfDay

    val startOfWeek
        get() = Clock.System.now().toLocalDateTime(zone).date.previousOrSame(DayOfWeek.SUNDAY).startOfDay

    val startOfMonth: Instant
        get() {
            val date = Clock.System.now().toLocalDateTime(zone).date
            return date.startOfDay - (date.day - 1).days
        }
}