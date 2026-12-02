package io.github.dytroc.features.casino

import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.SeparatorSpacingSize
import dev.kord.core.behavior.MessageBehavior
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.edit
import dev.kord.core.entity.interaction.GuildButtonInteraction
import dev.kord.rest.builder.component.ContainerBuilder
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.container
import io.github.dytroc.config.PointAmounts
import io.github.dytroc.config.Timings
import io.github.dytroc.data.DatabaseHandler.runDb
import io.github.dytroc.data.points.PointBank
import io.github.dytroc.data.points.PointReason
import io.github.dytroc.data.points.VirtualMoneyManager
import io.github.dytroc.libs.casino.Bet
import io.github.dytroc.libs.casino.CardDeck
import io.github.dytroc.libs.casino.CardValue
import io.github.dytroc.libs.casino.Gamble
import io.github.dytroc.libs.casino.GambleInfo
import io.github.dytroc.libs.casino.GambleParams
import io.github.dytroc.libs.casino.GameMode
import io.github.dytroc.libs.casino.PlayingCard
import io.github.dytroc.utils.Mailbox.addComp
import io.github.dytroc.utils.Mailbox.defaults
import io.github.dytroc.utils.display.MzColors
import io.github.dytroc.utils.display.NumberParser.comma
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds

object BlackjackInfo : GambleInfo {
    override val gameMode = GameMode.Singleplayer
    override val name = "블랙잭"
    override val description = ContainerBuilder().apply {
        textDisplay("### 블랙잭")
        textDisplay("딜러보다 높은 카드를 뽑으면서 21을 넘기지 않으려는 도박 게임입니다.")
        separator(SeparatorSpacingSize.Large)
        textDisplay("""
            * 모두가 같은 스탠다드 52카드 덱을 공유합니다.
            * 처음에 딜러가 카드 1장을 뽑고, 그 카드를 보여줍니다.
            * 4가지 선택을 할 수 있습니다.
              * **힛:** 1장을 더 뽑습니다.
              * **스탠드:** 뽑는 것을 멈춥니다. (마지막 선택으로부터 ${Timings.BLACKJACK_INACTIVITY}초 지날 시, 자동 스탠드) 
              * **스플릿:** 첫 2장이 페어면, 베팅금을 또 내서 게임 2개를 엽니다. (재스플릿을 불가)
              * **더블 다운:** 2장일 때만 가능하며, 베팅금을 2배로 내서 딱 1장만 더 뽑고 선택을 멈춥니다.
            * 카드 뽑다가 21을 넘기면 버스트로 바로 패배입니다.
            * 딜러는 17 이상이 나올 때까지 뽑습니다. (소프트 17일 경우, 히트)
            * 블랙잭은 스플릿, 힛 없이 21의 카드합을 이룬 것을 말합니다.
              * 딜러가 블랙잭 상태면, 플레이어가 블랙잭 상태가 아닌 이상 자동 패배입니다.
            * 게임 결과
              * **블랙잭:** ${(100 + PointAmounts.BLACKJACK_BLACKJACK) / 100.0}배
              * **일반 승리:** ${(100 + PointAmounts.BLACKJACK_VICTORY) / 100.0}배
              * **푸시 (동점):** 환급
              * **패배:** 모두 잃기
        """.trimIndent())
    }

    override fun start(params: GambleParams, bets: MutableList<Bet>) = Blackjack(params, bets)
}

private enum class HandState {
    PLAYING,
    STANDING,
    BUSTED,
    DOUBLED_DOWN
}

private class Session(
    private val cardDeck: CardDeck,
    val isSplit: Boolean,
    initCards: List<PlayingCard> = emptyList(),
    initCardAmount: Int = 2,
) {
    var state = HandState.PLAYING
    val cards = ArrayList(initCards).apply {
        repeat(initCardAmount) {
            add(cardDeck.draw())
        }
    }

    val possibleValues: Set<Int>
        get() {
            val sum = cards.sumOf { it.value.asNumber }
            val aces = cards.count { it.value == CardValue.Ace }

            return (0..aces)
                .mapTo(HashSet()) { sum - it * 10 }
        }

    val value
        get() =  possibleValues
            .filter { it <= 21 }
            .maxOrNull() ?: possibleValues.min()

    fun isBusted() = state == HandState.BUSTED
    @OptIn(ExperimentalStdlibApi::class)
    fun isSame() = cards.allEqualBy { it.value.asNumber }

    val isBlackjack
        get() = cards.size == 2 && !isSplit && value == 21

    fun draw(): PlayingCard {
        val drawn = cardDeck.draw()
        cards.add(drawn)

        if (possibleValues.all { it > 21 }) state = HandState.BUSTED

        return drawn
    }
}

private fun ContainerBuilder.fillCards(session: Session, extra: String = "") {
    textDisplay(
        "# ${session.cards.joinToString(" ") { it.getEmoji() }}\n"
        + "**카드 가치:** ${
            if (session.isBusted()) "~~${session.value}~~\n***__버스트!__***"
            else session.possibleValues
                .filter { it <= 21 }
                .sortedDescending()
                .joinToString(" / ")
        }$extra"
    )
}

private data class BetSession(val session: Session, var amount: Long)

class Blackjack(params: GambleParams, bets: MutableList<Bet>) : Gamble(params, bets) {
    private val bet = bets.first()
    private val playerSessions = ArrayList<BetSession>()
    private val cardDeck = CardDeck()
    private val dealer = Session(cardDeck, false, initCardAmount = 1)

    override suspend fun onStart() {
        params.channel.createMessage {
            addComp()
            container {
                textDisplay("## 블랙잭 - 딜러")
                separator(SeparatorSpacingSize.Small)
                fillCards(dealer)
                separator(SeparatorSpacingSize.Large)
                textDisplay("-# ${bet.user.mention} - ${bet.amount.comma} 포인트 베팅")
            }
        }

        delay(2.seconds)

        playerSessions.add(BetSession(Session(cardDeck, false), bet.amount))
    }

    private var input: Channel<BlackjackAction>? = null

    override suspend fun onProgress() {
        turn()

        delay(1.seconds)

        val dealerMessage: MessageBehavior = params.channel.createMessage {
            addComp()
            separator(SeparatorSpacingSize.Small)
            textDisplay("딜러 턴 대기 중...")
        }

        while (when {
                dealer.value == 17 -> dealer.possibleValues.size > 1
                else -> dealer.value < 17
            }) {
            dealer.draw()

            dealerMessage.edit {
                addComp()
                separator(SeparatorSpacingSize.Small)
                container {
                    textDisplay("## 블랙잭 - 딜러")
                    separator(SeparatorSpacingSize.Small)
                    fillCards(dealer)
                }
            }

            delay(2.seconds)
        }
    }

    val applyBuilder: MessageBuilder.() -> Unit = {
        defaults()

        separator(SeparatorSpacingSize.Small)
        container {
            accentColor = MzColors.PRIMARY
            textDisplay("## 블랙잭 - 플레이어")
            playerSessions.forEachIndexed { index, (session, bet) ->
                separator(SeparatorSpacingSize.Small)
                fillCards(session, "\n-# ${bet.comma} 포인트 베팅")
                if (session.state == HandState.PLAYING) {
                    actionRow {
                        interactionButton(ButtonStyle.Success, "gamble:hit-$index") { label = "힛"}
                        interactionButton(ButtonStyle.Secondary, "gamble:stand-$index") { label = "스탠드" }

                        if (session.cards.size == 2) {
                            interactionButton(ButtonStyle.Danger, "gamble:doubledown-$index") { label = "더블 다운"}
                            if (session.isSame() && !session.isSplit)
                                interactionButton(ButtonStyle.Primary, "gamble:split") { label = "스플릿"}
                        }
                    }
                }
            }
        }
    }

    private suspend fun turn() {
        val channel = params.channel
        val message = params.channel.createMessage(applyBuilder)

        while (playerSessions.any { (session, _) -> session.state == HandState.PLAYING }) {
            val currentIn = Channel<BlackjackAction>(Channel.CONFLATED)
            input = currentIn

            val action = withTimeoutOrNull(Timings.BLACKJACK_INACTIVITY.seconds) {
                currentIn.receive()
            } ?: BlackjackAction.StandAll
            input = null
            currentIn.close()

            when (action) {
                BlackjackAction.StandAll -> {
                    playerSessions.forEach { (session, _) ->
                        if (session.state == HandState.PLAYING) session.state = HandState.STANDING
                    }
                    message.edit(applyBuilder)

                    channel.createMessage("> **스탠드!**")
                    break
                }
                is BlackjackAction.Stand -> {
                    val (session, _) = playerSessions[action.id]
                    session.state = HandState.STANDING
                    message.edit(applyBuilder)

                    channel.createMessage("> **스탠드!**")
                }
                BlackjackAction.Split -> {
                    if (playerSessions.size != 1) continue
                    if (!PointBank.hasVirtual(bet.user.id, bet.amount)) {
                        channel.createMessage("포인트가 부족합니다!")
                        continue
                    }

                    VirtualMoneyManager.addVirtual(bet.user.id, params.virtualKey, -bet.amount)
                    bet.amount *= 2

                    val (original, amount) = playerSessions.removeFirst()
                    repeat(2) {
                        playerSessions.add(
                            BetSession(Session(cardDeck, true, arrayListOf(original.cards[it]), 1), amount)
                        )
                    }
                    channel.createMessage("> **스플릿!**")
                    message.edit(applyBuilder)
                }

                is BlackjackAction.Hit -> {
                    val (session, _) = playerSessions[action.id]
                    val drawn = session.draw()
                    message.edit(applyBuilder)

                    channel.createMessage("> **힛!** ${drawn.getEmoji()}")
                }
                is BlackjackAction.DoubleDown -> {
                    val betSession = playerSessions[action.id]
                    val (session, amount) = betSession
                    if (!PointBank.hasVirtual(bet.user.id, amount)) {
                        channel.createMessage("포인트가 부족합니다!")
                        continue
                    }

                    VirtualMoneyManager.addVirtual(bet.user.id, params.virtualKey, -amount)
                    betSession.amount *= 2
                    bet.amount += amount

                    session.state = HandState.DOUBLED_DOWN
                    val drawn = session.draw()
                    message.edit(applyBuilder)
                    channel.createMessage("> **더블 다운!** ${drawn.getEmoji()} (`${
                        amount.comma}` → `${(amount * 2).comma
                    }` 포인트)")
                }
            }
        }
    }

    override suspend fun onEnd() {
        val container = ContainerBuilder().apply {
            accentColor = MzColors.PRIMARY
            textDisplay("## 게임 결과")
        }

        runDb {
            val player = bet.user
            playerSessions.forEach { (session, bet) ->
                val result = when {
                    dealer.isBlackjack && session.isBlackjack ->
                        GameResults.PUSH
                    dealer.isBlackjack ->
                        GameResults.DEFEAT
                    session.isBlackjack ->
                        GameResults.BLACKJACK
                    session.isBusted() ->
                        GameResults.DEFEAT
                    dealer.isBusted() || dealer.value < session.value ->
                        GameResults.VICTORY
                    dealer.value == session.value ->
                        GameResults.PUSH
                    else ->
                        GameResults.DEFEAT
                }

                val amount = result.pointChange * bet / 100

                container.textDisplay("* **${result.display}:** `${abs(amount).comma}` 포인트 ${
                    when (result) {
                        GameResults.DEFEAT -> "잃음"
                        GameResults.PUSH -> "환급"
                        else -> "획득"
                    }
                }")

                PointBank.addPoints(
                    player.id, amount, PointReason.Blackjack(result.display)
                )
            }
        }

        params.channel.createMessage {
            defaults()
            components = mutableListOf(container)
        }
    }

    override suspend fun onButton(buttonInteraction: GuildButtonInteraction, args: String) {
        if (buttonInteraction.user.id != bet.user.id) return

        val data = args.split("-")
        input?.send(when (data[0]) {
            "stand" -> BlackjackAction.Stand(data[1].toInt())
            "split" -> BlackjackAction.Split
            "hit" -> BlackjackAction.Hit(data[1].toInt())
            "doubledown" -> BlackjackAction.DoubleDown(data[1].toInt())
            else -> throw IllegalArgumentException("Wrong button!")
        })
    }
}

sealed interface BlackjackAction {
    class Hit(val id: Int) : BlackjackAction
    class DoubleDown(val id: Int) : BlackjackAction
    class Stand(val id: Int) : BlackjackAction
    object Split : BlackjackAction
    object StandAll : BlackjackAction
}

private enum class GameResults(val display: String, val pointChange: Int) {
    BLACKJACK("블랙잭", PointAmounts.BLACKJACK_BLACKJACK),
    VICTORY("승리", PointAmounts.BLACKJACK_VICTORY),
    PUSH("푸시", 0),
    DEFEAT("패배", -100),
}