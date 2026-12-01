package io.github.dytroc.commands

import dev.kord.common.entity.SeparatorSpacingSize
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.MessageChannelBehavior
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.interaction.response.DeferredPublicMessageInteractionResponseBehavior
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.rest.builder.message.container
import io.github.dytroc.config.PointAmounts
import io.github.dytroc.config.SpecialSnowflakes
import io.github.dytroc.data.AltManager
import io.github.dytroc.data.DatabaseHandler.runDb
import io.github.dytroc.data.points.PointBank
import io.github.dytroc.data.points.PointReason
import io.github.dytroc.data.tables.DailyChecks
import io.github.dytroc.isDevMode
import io.github.dytroc.logger
import io.github.dytroc.utils.Mailbox.defaults
import io.github.dytroc.utils.display.InteractionResponse.failure
import io.github.dytroc.utils.display.MzColors
import io.github.dytroc.utils.display.NumberParser.comma
import io.github.dytroc.utils.display.TimestampType
import io.github.dytroc.utils.display.toDiscord
import io.github.dytroc.zone
import kotlinx.coroutines.channels.Channel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.datetime.date
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.upsert
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val checkChannel = Channel<CheckInRequest>(Channel.UNLIMITED)

private data class CheckInRequest(
    val deferred: DeferredPublicMessageInteractionResponseBehavior,
    val userId: Snowflake,
    val timestamp: Instant,
)

private fun handleAllowTime(original: LocalDateTime)
    = if (original.hour in 1..8) 9 to 0 else original.hour to original.minute

private class DailyCheckState {
    var lastDate: LocalDate? = null
    var allowedTime: Instant? = null

    val entries = ArrayList<Pair<ULong, Int>>()
    val seenUserIds = HashSet<ULong>()

    fun resetFor(date: LocalDate) {
        lastDate = date
        allowedTime = null
        entries.clear()
        seenUserIds.clear()
    }

    fun record(userId: ULong, millisOfDay: Int) {
        entries.add(userId to millisOfDay)
        seenUserIds.add(userId)
    }

    suspend fun initialize(kord: Kord) {
        val timestamp = Clock.System.now()
        val dateTime = timestamp.toLocalDateTime(zone)
        lastDate = dateTime.date
        loadCache(dateTime.date)

        if (entries.isEmpty()) {
            val addMinute = (timestamp + 10.minutes).toLocalDateTime(zone)
            val (hour, minutes) = if (addMinute.dayOfYear != dateTime.dayOfYear) 0 to 0
            else handleAllowTime(addMinute)

            val time = LocalDateTime(addMinute.year, addMinute.month, addMinute.day, hour, minutes).toInstant(zone)
            allowedTime = time
            if (!isDevMode) MessageChannelBehavior(
                SpecialSnowflakes.mainChannelId,
                kord
            ).createMessage {
                defaults()

                container {
                    textDisplay("## 출석체크 지연 안내")
                    textDisplay("이번 출석체크는 ${
                        time.toDiscord(TimestampType.ShortTime)
                    }부터 가능합니다.\n\n* **기간:** ${
                        time.toDiscord(TimestampType.RelativeTime)
                    }")
                }
            }
        }
    }

    suspend fun loadCache(date: LocalDate) = runDb {
        DailyChecks.selectAll()
            .where { DailyChecks.lastChecked.date().eq(date) }
            .orderBy(DailyChecks.lastChecked, SortOrder.ASC)
            .collect {
                record(it[DailyChecks.userId], it[DailyChecks.lastChecked].time.toMillisecondOfDay())
            }
    }

    operator fun contains(userId: ULong) = userId in seenUserIds

    fun leaderboard(): String {
        var i = 0
        return entries.joinToString("\n") { (id, millis) ->
            "* ${
                when (i) {
                    0 -> ":first_place:"
                    1 -> ":second_place:"
                    2 -> ":third_place:"
                    else -> ":medal:"
                }
            } <@$id> - ${millis / 60_000}m ${(millis / 1000) % 60}s ${millis % 1000}ms (+${PointAmounts.dailyCheck(i++).comma} 포인트)"
        }
    }
}

object DailyCheck : ChatInputKommand {
    override val name = "출석체크"
    override val description = "매일 출석체크으로 포인트를 얻을 수가 있습니다."
    override val context: CtxBuilder = {
        executes {
            val timestamp = Clock.System.now()
            checkChannel.send(CheckInRequest(deferPublicResponse(), user.id, timestamp))
        }
    }
}

suspend fun handleDailyChecks(kord: Kord) {
    val state = DailyCheckState()
    state.initialize(kord)

    while (true) try {
        val (response, userId, timestamp) = checkChannel.receive()
        val time = timestamp.toLocalDateTime(zone)
        val date = time.date
        if (state.lastDate != date) state.resetFor(date)

        val effectiveId = AltManager.resolve(userId)

        if (state.entries.isEmpty()) state.loadCache(date)

        val allowedTime = state.allowedTime
        if (allowedTime != null && allowedTime > timestamp) {
            response.failure("출석체크 가능한 시각이 지연된 상태입니다!\n\n나중에 다시 시도해주세요: ${
                allowedTime.toDiscord(TimestampType.RelativeTime)
            }")
            continue
        }

        if (effectiveId.value in state) {
            response.failure("이미 출석 체크하셨습니다!")
            continue
        }

        runDb {
            PointBank.addPoints(
                effectiveId, PointAmounts.dailyCheck(state.entries.size),
                PointReason.DailyCheck(
                    date.year, date.month.number, date.day
                )
            )

            DailyChecks.upsert(DailyChecks.userId) {
                it[DailyChecks.userId] = effectiveId.value
                it[DailyChecks.lastChecked] = time
            }
        }

        state.record(effectiveId.value, time.time.toMillisecondOfDay())

        response.respond {
            defaults()
            container {
                accentColor = MzColors.PRIMARY
                textDisplay("## \uD83D\uDDD3\uFE0F MZ서버 출석체크 \uD83D\uDDD3\uFE0F")
                separator(SeparatorSpacingSize.Small)
                textDisplay(state.leaderboard())
                textDisplay("-# ${date.year}년 ${date.month.number}월 ${date.day}일 출석체크")
            }
        }
    } catch (e: Exception) {
        logger.error(e) { "Error while checking daily check" }
    }
}
