package io.github.dytroc.features

import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.event.message.MessageCreateEvent
import io.github.dytroc.config.Chances
import io.github.dytroc.config.PointAmounts
import io.github.dytroc.config.Timings
import io.github.dytroc.data.AltManager
import io.github.dytroc.data.DatabaseHandler.runDb
import io.github.dytroc.data.points.PointBank.addPoints
import io.github.dytroc.data.points.PointReason
import io.github.dytroc.libs.feature.Feature
import io.github.dytroc.utils.Snowstorm.snow
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random.Default.nextDouble

object ChatToPoints : Feature("chattoearn") {
    private val ttsChannel = 1508303042292748424UL.snow
    private val timestamps = ConcurrentHashMap<Snowflake, Long>()

    override fun onAdd(kord: Kord) {
        on<MessageCreateEvent>(
            {
                message.author?.isBot == false &&
                message.channelId != ttsChannel
            }
        ) {
            val author = message.author ?: return@on
            val id = AltManager.resolve(author.id)

            val timestamp = timestamps.getOrPut(id) { calculateGiveMoment() }
            if (System.currentTimeMillis() < timestamp) return@on

            if (nextDouble() < Chances.CHAT_TO_EARN_CHANCE) {
                timestamps[id] = calculateGiveMoment()

                runDb {
                    addPoints(
                        id,
                        PointAmounts.CHAT_TO_EARN.pick(),
                        PointReason.ChatToEarn(message.id.value)
                    )
                }
            }
        }
    }

    private fun calculateGiveMoment() = System.currentTimeMillis() + Timings.CHAT_TO_EARN_COOLDOWN
}