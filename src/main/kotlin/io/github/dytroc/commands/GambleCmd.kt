package io.github.dytroc.commands

import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import io.github.dytroc.config.SpecialSnowflakes
import io.github.dytroc.data.AltManager.isAlt
import io.github.dytroc.data.points.PointBank.hasVirtual
import io.github.dytroc.features.Casino.gambleInfos
import io.github.dytroc.features.Casino.startGame
import io.github.dytroc.libs.casino.Bet
import io.github.dytroc.libs.kommand.StringChoiceContext
import io.github.dytroc.utils.Mailbox.defaults
import io.github.dytroc.utils.display.InteractionResponse.failure

object GambleCmd : ChatInputKommand {
    override val name = "도박"
    override val description = "포인트 시스템에 관한 명령어입니다."

    private val addChoices: StringChoiceContext.() -> Unit = {
        gambleInfos.forEach { (name, _) ->
            choice(name, name)
        }
    }

    override val context: CtxBuilder = {
        subcommand("시작", "게임을 시작합니다.") {
            string("게임", "시작할 게임", true, addChoices)
            integer("금액", "베팅할 게임", true) {
                minValue = 1_000
                maxValue = 250_000
            }

            executes {
                if (channel.id != SpecialSnowflakes.casinoChannelId)
                    return@executes failure("<#${SpecialSnowflakes.casinoChannelId}>에서만 사용할 수 있습니다.")

                val amount = command.integers["금액"] ?: return@executes

                if (user.isAlt) return@executes failure("부계정은 사용할 수 없습니다.")
                if (!user.hasVirtual(amount)) return@executes failure("포인트가 부족합니다.")

                startGame(
                    gambleInfos[command.strings["게임"]] ?: return@executes,
                    Bet(user, amount), kord
                )

                respondEphemeral {
                    content = "도박 게임을 시작했습니다."
                }
            }
        }

        subcommand("설명", "게임 내용을 설명합니다.") {
            string("게임", "설명할 게임", true, addChoices)
            executes {
                val gambleInfo = gambleInfos[command.strings["게임"]] ?: return@executes
                respondPublic {
                    defaults()
                    components = mutableListOf(gambleInfo.description)
                }
            }
        }
    }
}