package io.github.dytroc.features

import dev.kord.common.entity.SeparatorSpacingSize
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.behavior.execute
import dev.kord.core.entity.Member
import dev.kord.core.entity.Message
import dev.kord.core.entity.ReactionEmoji
import dev.kord.core.entity.channel.thread.ThreadChannel
import dev.kord.core.entity.effectiveName
import dev.kord.core.event.message.ReactionAddEvent
import dev.kord.rest.builder.component.ContainerBuilder
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.component.file
import dev.kord.rest.builder.component.mediaGallery
import dev.kord.rest.builder.message.container
import io.github.dytroc.config.PointAmounts
import io.github.dytroc.config.Timings
import io.github.dytroc.data.DatabaseHandler.runDb
import io.github.dytroc.data.points.PointBank
import io.github.dytroc.data.points.PointReason
import io.github.dytroc.guildId
import io.github.dytroc.libs.feature.Feature
import io.github.dytroc.utils.Mailbox.addComp
import io.github.dytroc.utils.Mailbox.isCross
import io.github.dytroc.utils.Mailbox.noMentions
import io.github.dytroc.utils.Mailbox.url
import io.github.dytroc.utils.Snowstorm.match
import io.github.dytroc.utils.Snowstorm.snow
import io.github.dytroc.utils.SystemHelper.env
import kotlinx.coroutines.flow.count

object Recommendation : Feature("recommendation") {
    private val recommendationCache = HashSet<Snowflake>()
    private val recommendationEmoji = 1508323247970717838_UL
    private val lastRecommendation = HashMap<Snowflake, Long>()

    private const val NEEDED_RECOMMENDATIONS = 3

    override fun onAdd(kord: Kord) {
        on<ReactionAddEvent>({
            val emoji = emoji
            emoji is ReactionEmoji.Custom && emoji.id.match(recommendationEmoji)
        }) {
            val message = getMessage()

            if (message.embeds.isNotEmpty()) return@on
            if (message.isNSFWDangerous()) return@on
            if (message.isCross) return@on

            if (message.reactions.any { it.selfReacted }) return@on

            val authorMember = message.getAuthorAsMemberOrNull()
            if (authorMember?.isBot == true) return@on

            val current = message.getReactors(emoji).count()
            if (current < NEEDED_RECOMMENDATIONS) return@on

            if (!recommendationCache.add(message.id)) return@on
            val authorId = messageAuthorId ?: return@on

            kord.writeWebhook(message, authorMember, authorId)
            message.addReaction(ReactionEmoji.Unicode("✅"))

            if (System.currentTimeMillis() <= (lastRecommendation[authorId] ?: 0)) return@on
            lastRecommendation[authorId] = System.currentTimeMillis() + Timings.RECOMMENDATION_COOLDOWN
            runDb {
                PointBank.addPoints(
                    authorId, PointAmounts.RECOMMENDATION,
                    PointReason.Recommendation(message.id.value)
                )
            }
        }
    }

    private suspend fun Message.isNSFWDangerous(): Boolean {
        if (attachments.isEmpty()) return false

        val channel = getChannel()
        return channel.data.nsfw.discordBoolean || channel is ThreadChannel && channel.parent.asChannel().data.nsfw.discordBoolean
    }

    val RECOMMENDATION_WEBHOOK_ID = env("MZ_RECOMMENDATION_WEBHOOK_ID").snow
    val RECOMMENDATION_WEBHOOK_TOKEN = env("MZ_RECOMMENDATION_WEBHOOK_TOKEN")

    suspend fun Kord.writeWebhook(message: Message, author: Member?, id: Snowflake) {
        val webhook = getWebhookOrNull(RECOMMENDATION_WEBHOOK_ID) ?: return
        webhook.execute(RECOMMENDATION_WEBHOOK_TOKEN, withComponents = true) {
            noMentions()
            addComp()

            container {
                if (message.content.isNotBlank()) textDisplay(message.content)
                addMedia(message)

                separator(SeparatorSpacingSize.Large)
                actionRow {
                    linkButton(message.url(guildId)) {
                        label = "메세지로 이동"
                    }

                    linkButton("https://discord.com/users/$id") {
                        label = "작성자 확인"
                    }
                }
            }

            avatarUrl =
                ((author?.memberAvatar ?: message.author?.avatar ?: message.author?.defaultAvatar)?.cdnUrl?.toUrl())
            username = (author?.effectiveName ?: message.author?.effectiveName)
        }
    }

    fun ContainerBuilder.addStickers(message: Message) {
        message.stickers.forEach {
            mediaGallery {
                item(it.asset.cdnUrl.toUrl())
            }
        }
    }

    fun ContainerBuilder.addMedia(message: Message) {
        addStickers(message)

        val (media, nonMedia) = message.attachments.partition { file ->
            val type = file.contentType ?: return@partition false
            type.startsWith("video/") || type.startsWith("image/")
        }

        nonMedia.forEach { file ->
            file {
                spoiler = file.isSpoiler
                url = file.url
            }
        }

        if (media.isNotEmpty()) mediaGallery {
            media.forEach { file ->
                item(file.url) {
                    spoiler = file.isSpoiler
                    description = file.description
                }
            }
        }
    }
}