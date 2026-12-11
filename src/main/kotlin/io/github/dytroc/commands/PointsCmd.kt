package io.github.dytroc.commands

import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.SeparatorSpacingSize
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.builder.components.emoji
import dev.kord.core.entity.ReactionEmoji
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.rest.builder.component.ContainerBuilder
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.component.section
import dev.kord.rest.builder.message.container
import io.github.dytroc.config.PointAmounts
import io.github.dytroc.data.AltManager.asMember
import io.github.dytroc.data.DatabaseHandler.runDb
import io.github.dytroc.data.points.PointBank
import io.github.dytroc.data.points.PointBank.getRecentTransactions
import io.github.dytroc.data.tables.Users
import io.github.dytroc.utils.Census.getTopRole
import io.github.dytroc.utils.Mailbox.defaults
import io.github.dytroc.utils.Timekeeper.startOfDay
import io.github.dytroc.utils.Timekeeper.startOfMonth
import io.github.dytroc.utils.Timekeeper.startOfWeek
import io.github.dytroc.utils.display.MzColors
import io.github.dytroc.utils.display.NumberParser.comma
import io.github.dytroc.utils.display.TimestampType
import kotlinx.coroutines.flow.fold
import org.jetbrains.exposed.v1.core.SortOrder
import kotlin.math.abs
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private interface DateFactory {
    fun startDate(): Instant
}

private sealed class Filters(val name: String) {
    object AllTime : Filters("전체")
    object Monthly : Filters("월간"), DateFactory {
        override fun startDate() = startOfMonth
    }

    object Weekly : Filters("주간"), DateFactory {
        override fun startDate() = startOfWeek
    }

    object Daily : Filters("일간"), DateFactory {
        override fun startDate() = startOfDay
    }
}

private val filters: Map<String, Filters> = Filters::class.sealedSubclasses.mapNotNull {
    it.objectInstance
}.associateBy { it.name }

object PointsCmd : ChatInputKommand {
    override val name = "포인트"
    override val description = "포인트 시스템에 관한 명령어입니다."

    override val context: CtxBuilder = {
        subcommand("자산", "한 사람의 포인트 관련 정보를 조회합니다") {
            user("대상", "만약에 안 입력한다면, 자신의 자산을 조회합니다.")

            executes(ChatInputCommandInteraction::showPoints)
        }

        subcommand("순위", "포인트 순위를 확인합니다") {
            string("시간", "어떤 기준으로 순위표를 볼지 결정합니다.", false) {
                filters.forEach { (name, _) -> choice(name, name) }
            }
            executes(ChatInputCommandInteraction::showLeaderboard)
        }
    }
}

suspend fun ChatInputCommandInteraction.showPoints() {
    val target = (command.members["대상"] ?: user).asMember()
    val (rank, points) = runDb {
        PointBank.getMyRank(target.id)
    }

    val (recentChange, remainingUntil) = runDb {
        getRecentTransactions(target.id, 7.days).fold(0L) { acc, current ->
            acc + current.points
        } to PointBank.getTransactionsAfter(
            target.id, startOfDay, "vce"
        ).fold(0L) { acc, current ->
            acc + current.points
        }
    }

    val embed = ContainerBuilder().apply {
        accentColor = target.getTopRole()?.color ?: MzColors.PRIMARY

        section {
            textDisplay("## :money_with_wings: 포인트 자산 :money_with_wings: ")
            textDisplay("**통화방 획득량:** `${remainingUntil}`/`${PointAmounts.VOICE_CHAT_EARN_DAILY_CAP}` 포인트")
            textDisplay("""
                **현재 보유량**
                `${points.comma}` 포인트 (${rank}등)
                
                **주간 추세**
                최근 7일간 ${
                    if (recentChange == 0L) "포인트에 변화가 없었습니다."
                    else "`${abs(recentChange).comma}` 포인트를 ${if (recentChange < 0) "잃었" else "획득했"}습니다."
                } 
            """.trimIndent())

            thumbnailAccessory {
                this.url = ((target.memberAvatar ?: target.avatar ?: target.defaultAvatar).cdnUrl.toUrl())
            }
        }
        separator(SeparatorSpacingSize.Large)

        actionRow {
            interactionButton(ButtonStyle.Primary, "VRP:${target.id}") {
                label = "최근 경향 분석하기"
                emoji(ReactionEmoji.Unicode("\uD83D\uDCCA"))
            }

            linkButton("https://discord.com/users/${target.id}") {
                label = "프로필 조회하기"
            }
        }
        textDisplay("-# 표기는 ${TimestampType.ShortDateTime.format(System.currentTimeMillis() / 1000)} 기준입니다. 자동으로 바뀌지 않습니다.")
    }

    respondPublic {
        defaults()
        components = mutableListOf(embed)
    }
}

suspend fun ChatInputCommandInteraction.showLeaderboard() {
    val filter = filters[command.strings["시간"]] ?: Filters.AllTime
    val date = (filter as? DateFactory)?.startDate()
    respondPublic {
        defaults()

        container {
            textDisplay("## \uD83C\uDFC5 MZ 서버 포인트 순위표 - ${filter.name} \uD83C\uDFC5")
            separator(SeparatorSpacingSize.Small)
            accentColor = MzColors.PRIMARY

            runDb {
                var flag = false
                val (rankExpression, pointExpression, rankTable) = PointBank.createRank(date)

                rankTable
                    .orderBy(rankExpression, SortOrder.ASC)
                    .limit(10)
                    .collect { current ->
                        val userId = current[Users.id]
                        if (userId == user.id.value) flag = true
                        val index = current[rankExpression]

                        textDisplay(
                            "**${
                                when (index) {
                                    1L -> ":first_place:"
                                    2L -> ":second_place:"
                                    3L -> ":third_place:"
                                    else -> ":medal:"
                                }
                            } ${index}위** - ${current[pointExpression].comma} (<@${userId}>)"
                        )
                    }

                if (!flag) {
                    val (ranking, point) = PointBank.getMyRank(user.id, date)

                    textDisplay(
                        "-# * **${ranking}위** - ${point.comma} (<@${user.id}>)"
                    )
                }
            }
        }
    }
}