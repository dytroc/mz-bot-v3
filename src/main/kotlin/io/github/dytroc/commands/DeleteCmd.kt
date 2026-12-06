package io.github.dytroc.commands

import dev.kord.common.entity.SeparatorSpacingSize
import dev.kord.core.entity.interaction.MessageCommandInteraction
import dev.kord.core.entity.interaction.UserCommandInteraction
import dev.kord.rest.builder.message.container
import io.github.dytroc.config.PointAmounts
import io.github.dytroc.config.SpecialSnowflakes
import io.github.dytroc.data.AltManager
import io.github.dytroc.data.DatabaseHandler.runDb
import io.github.dytroc.data.points.PointBank.addPoints
import io.github.dytroc.data.points.PointBank.hasVirtual
import io.github.dytroc.data.points.PointReason
import io.github.dytroc.guildId
import io.github.dytroc.utils.Mailbox.addComp
import io.github.dytroc.utils.display.InteractionResponse.failure
import io.github.dytroc.utils.display.InteractionResponse.success
import io.github.dytroc.utils.display.MzColors
import io.github.dytroc.utils.display.NumberParser.comma
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.isDistantPast

object DeleteCmd : MessageContextKommand {
    override val name = "메세지 삭제 (-${PointAmounts.MESSAGE_DELETE.comma} 포인트)"
    override suspend fun executes(interaction: MessageCommandInteraction) {
        if (!interaction.user.hasVirtual(PointAmounts.MESSAGE_DELETE)) return interaction.failure(
            "포인트가 부족합니다."
        )

        val target = interaction.target
        val channel = interaction.channelId
        if (channel != SpecialSnowflakes.mainChannelId) return interaction.failure(
            "<#${SpecialSnowflakes.mainChannelId}>에 있는 메세지만 삭제 가능합니다!"
        )

        val messageValue = interaction.data.message.value ?: return interaction.failure(
            "메세지를 찾을 수가 없습니다...."
        )

        if (Clock.System.now() - messageValue.timestamp > 1.hours) return interaction.failure(
            "1시간 이내로만 메세지를 삭제할 수 있습니다."
        )

        val effectiveId = AltManager.resolve(interaction.user.id)
        runDb {
            addPoints(effectiveId, -PointAmounts.MESSAGE_DELETE, PointReason.TargetedConsumption("메세지 삭제", target.id.value))
        }

        interaction.success("페메 메세지를 삭제하는데 성공했습니다!", "메세지 삭제")

        interaction.kord.rest.channel.createMessage(SpecialSnowflakes.casinoChannelId) {
            addComp()

            container {
                val time = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
                accentColor = MzColors.PRIMARY
                textDisplay("## 메세지 삭제 보고")
                textDisplay("금일 ${time.hour}시 ${time.minute}분 메세지 삭제가 보고되었다.")
                separator(SeparatorSpacingSize.Large)
                textDisplay("""
                    * 삭제된 메세지는 <@${messageValue.author.id}>이(가) 남긴 메세지로 추정된다.
                    * 유력 용의자는 아마도 ||<@${effectiveId}>||(으)로 보인다...
                """.trimIndent())
            }
        }
    }
}