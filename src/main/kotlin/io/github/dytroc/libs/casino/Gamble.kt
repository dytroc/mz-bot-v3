package io.github.dytroc.libs.casino

import dev.kord.core.behavior.UserBehavior
import dev.kord.core.behavior.channel.threads.ThreadChannelBehavior
import dev.kord.core.entity.interaction.GuildButtonInteraction

data class GambleParams(val channel: ThreadChannelBehavior, val virtualKey: String)
data class Bet(val user: UserBehavior, var amount: Long)

abstract class Gamble(
    val params: GambleParams,
    val bets: MutableList<Bet>
) {
    abstract suspend fun onStart()
    abstract suspend fun onProgress()
    abstract suspend fun onEnd()

    abstract suspend fun onButton(buttonInteraction: GuildButtonInteraction, args: String)
}
