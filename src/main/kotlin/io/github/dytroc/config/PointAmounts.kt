package io.github.dytroc.config

import io.github.dytroc.data.points.PointRange

object PointAmounts {
    const val RECOMMENDATION = 300L

    val CHAT_TO_EARN = PointRange(15, 30)
    val VOICE_CHAT_EARN
        get() = PointRange(25, 75)

    const val VOICE_CHAT_EARN_DAILY_CAP = 1000L

    fun dailyCheck(position: Int) = when (position) {
        0 -> 2_500L
        1 -> 2_000L
        2 -> 1_500L
        else -> 1_000L
    }

    const val BLACKJACK_VICTORY = 90
    const val BLACKJACK_BLACKJACK = 140


    const val USER_DISCONNECT = 1000L
    const val MESSAGE_DELETE = 1000L
}