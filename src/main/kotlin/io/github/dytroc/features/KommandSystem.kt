package io.github.dytroc.features

import dev.kord.core.Kord
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.core.entity.interaction.GroupCommand
import dev.kord.core.entity.interaction.RootCommand
import dev.kord.core.entity.interaction.SubCommand
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.GuildMessageCommandInteractionCreateEvent
import dev.kord.core.event.interaction.GuildUserCommandInteractionCreateEvent
import io.github.dytroc.libs.feature.Feature
import io.github.dytroc.libs.kommand.KommandRegistry

object KommandSystem : Feature("kommand") {
    override fun onAdd(kord: Kord) {
        KommandRegistry.initialize()
        on<GuildChatInputCommandInteractionCreateEvent> {
            val mapper = KommandRegistry.mappers[interaction.invokedCommandName] ?: return@on
            mapper[interaction.names]?.invoke(interaction)
        }

        on<GuildUserCommandInteractionCreateEvent> {
            KommandRegistry.userMap[interaction.invokedCommandName]?.invoke(interaction)
        }

        on<GuildMessageCommandInteractionCreateEvent> {
            KommandRegistry.messageMap[interaction.invokedCommandName]?.invoke(interaction)
        }
    }

    private val ChatInputCommandInteraction.names: Pair<String, String>
        get() {
            val command = command

            val groupName = when (command) {
                is RootCommand, is SubCommand -> ""
                is GroupCommand -> command.groupName
            }

            val subcommandName = when (command) {
                is RootCommand -> ""
                is GroupCommand -> command.name
                is SubCommand -> command.name
            }

            return Pair(groupName, subcommandName)
        }
}