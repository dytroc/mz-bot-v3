package io.github.dytroc.features

import dev.kord.common.entity.ArchiveDuration
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.TextChannelBehavior
import dev.kord.core.behavior.channel.threads.edit
import dev.kord.core.event.interaction.GuildButtonInteractionCreateEvent
import io.github.dytroc.config.SpecialSnowflakes
import io.github.dytroc.data.points.VirtualMoneyManager.removeVirtual
import io.github.dytroc.features.casino.BlackjackInfo
import io.github.dytroc.guildId
import io.github.dytroc.libs.casino.Bet
import io.github.dytroc.libs.casino.Gamble
import io.github.dytroc.libs.casino.GambleInfo
import io.github.dytroc.libs.casino.GambleParams
import io.github.dytroc.libs.feature.Feature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

object Casino : Feature("casino") {
    private val gambles = HashMap<Snowflake, Gamble>()

    val gambleInfos: Map<String, GambleInfo> = setOf(
        BlackjackInfo
    ).associateBy { it.name }

    override fun onAdd(kord: Kord) {
        on<GuildButtonInteractionCreateEvent> {
            val id = interaction.componentId
            if (id.substringBefore(':') != "gamble") return@on

            gambles[interaction.channelId]?.onButton(
                interaction, id.substringAfter(':')
            )

            interaction.deferPublicMessageUpdate()
        }
    }

    fun startGame(info: GambleInfo, starter: Bet, kord: Kord) = kord.launch(Dispatchers.Default) {
        val id = UUID.randomUUID()
        val key = "miniqueue_$id"

        val channel = TextChannelBehavior(guildId, SpecialSnowflakes.casinoChannelId, kord)
            .startPublicThread(info.name + " (${id.toString().take(5)})") {
                rateLimitPerUser = 2.seconds
                autoArchiveDuration = ArchiveDuration.Hour
            }

        val params = GambleParams(channel, key)
        val playerList = mutableListOf(starter)
        val game = info.start(params, playerList)
        gambles[channel.id] = game

        delay(1.seconds)

        game.onStart()
        game.onProgress()
        game.onEnd()

        playerList.forEach { (user, _) ->
            user.removeVirtual(key)
        }

        channel.edit {
            locked = true
            archived = true
        }
    }
}

