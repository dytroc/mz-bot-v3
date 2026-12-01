package io.github.dytroc.utils

import dev.kord.common.entity.MessageFlag
import dev.kord.common.entity.Snowflake
import dev.kord.core.entity.Message
import dev.kord.rest.builder.message.AllowedMentionsBuilder
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.messageFlags

object Mailbox {
    val Message.isCross
        get() = data.flags.value?.contains(MessageFlag.IsCrossPost) == true

    fun Message.url(guildId: Snowflake) = "https://discord.com/channels/${guildId}/${channelId}/$id"
    fun MessageBuilder.addComp() = messageFlags { +MessageFlag.IsComponentsV2 }

    private val noMentions = AllowedMentionsBuilder().apply {
        users.clear()
        roles.clear()
    }

    fun MessageBuilder.noMentions() {
        allowedMentions = noMentions
    }

    fun MessageBuilder.defaults() {
        addComp()
        noMentions()
    }
}