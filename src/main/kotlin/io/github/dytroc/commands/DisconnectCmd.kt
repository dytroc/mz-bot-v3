package io.github.dytroc.commands

import dev.kord.common.entity.SeparatorSpacingSize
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

object DisconnectCmd : UserContextKommand {
    override val name = "통화방 강퇴 (-${PointAmounts.USER_DISCONNECT.comma} 포인트)"
    override suspend fun executes(interaction: UserCommandInteraction) {
        if (!interaction.user.hasVirtual(PointAmounts.USER_DISCONNECT)) return interaction.failure(
            "포인트가 부족합니다."
        )

        val target = interaction.target.fetchMember(guildId)
        val channel = target.getVoiceStateOrNull()?.channelId ?: return interaction.failure("상대방이 통화방에 있어야합니다.")

        interaction.kord.rest.guild.modifyGuildMember(guildId, target.id) {
            voiceChannelId = null
        }

        val effectiveId = AltManager.resolve(interaction.user.id)
        runDb {
            addPoints(effectiveId, -PointAmounts.USER_DISCONNECT, PointReason.TargetedConsumption("연결 끊기", target.id.value))
        }


        interaction.success("통화방 연결 끊어내는데 성공했습니다!", "연결 끊기")

        interaction.kord.rest.channel.createMessage(SpecialSnowflakes.casinoChannelId) {
            addComp()

            container {
                val time = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
                accentColor = MzColors.PRIMARY
                textDisplay("## 통화방 강퇴 보고")
                textDisplay("금일 ${time.hour}시 ${time.minute}분 통화방 강퇴가 보고되었다.")
                separator(SeparatorSpacingSize.Large)
                textDisplay("""
                    * 피해자는 ${target.mention}(으)로 <#${channel}>에 마지막으로 있었다.
                    * 유력 용의자는 아마도 ||<@${effectiveId}>||(으)로 보인다...
                """.trimIndent())
            }
        }
    }
}