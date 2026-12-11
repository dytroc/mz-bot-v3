package io.github.dytroc.features

import dev.kord.common.entity.ChannelType
import dev.kord.core.Kord
import dev.kord.core.behavior.GuildBehavior
import dev.kord.core.behavior.channel.VoiceChannelBehavior
import io.github.dytroc.commands.handleDailyChecks
import io.github.dytroc.config.Chances.VOICE_MEMBER_CHANCE
import io.github.dytroc.config.PointAmounts
import io.github.dytroc.config.SpecialSnowflakes
import io.github.dytroc.config.Timings
import io.github.dytroc.data.AltManager.isAlt
import io.github.dytroc.data.DatabaseHandler.runDb
import io.github.dytroc.data.points.PointBank
import io.github.dytroc.data.points.PointReason
import io.github.dytroc.guildId
import io.github.dytroc.libs.feature.Feature
import io.github.dytroc.logger
import io.github.dytroc.utils.Timekeeper.startOfDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.toSet
import kotlinx.coroutines.launch
import kotlin.random.Random.Default.nextDouble
import kotlin.time.Duration.Companion.minutes

object RepeatedLoops : Feature("repeated_loops") {
    override fun onAdd(kord: Kord) {
        kord.launch(Dispatchers.Default) { handleDailyChecks(kord) }
        kord.launch(Dispatchers.Default) { while (true) kord.voicePoints() }
    }

    private suspend fun Kord.voicePoints() {
        delay(Timings.CHECK_VOICE_POINTS.minutes)
        try {
            val points = GuildBehavior(guildId, this)
            val day = startOfDay
            points.channels.filter {
                it.type == ChannelType.GuildVoice
            }.collect { channel ->
                if (channel.id == SpecialSnowflakes.afkChannelId) return@collect
                val users = (channel as VoiceChannelBehavior).voiceStates.mapNotNull {
                    it.getMemberOrNull()
                }.filter {
                    !it.isBot && !it.isAlt
                }.toSet()

                if (users.size < 2) return@collect
                val chance = (users.size - 1) * VOICE_MEMBER_CHANCE
                val base = PointAmounts.VOICE_CHAT_EARN

                if (users.size >= 5) base *= 2.0

                for (user in users) if (nextDouble() < chance) runDb {
                    val remainingUntilCap = PointAmounts.VOICE_CHAT_EARN_DAILY_CAP - PointBank.getTransactionsAfter(
                        user.id, day, "vce"
                    ).fold(0L) { acc, current ->
                        acc + current.points
                    }

                    val amount = (if (user.premiumSince != null) base * 1.25 else base).pick()
                        .coerceAtMost(remainingUntilCap)
                    if (amount > 0) PointBank.addPoints(
                        user.id,
                        amount,
                        PointReason.VoiceChatEarn(channel.id.value)
                    )
                }
            }
        } catch (exception: Exception) {
            logger.error(exception) { "Error while looking up voice points" }
        }
    }
}