package io.github.dytroc.utils

import io.github.dytroc.zone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

object Timekeeper {
    val startOfDay
        get() = Clock.System.now().toLocalDateTime(zone).date.atStartOfDayIn(zone)
}