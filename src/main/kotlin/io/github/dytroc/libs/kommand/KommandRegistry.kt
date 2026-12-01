package io.github.dytroc.libs.kommand

import dev.kord.core.entity.interaction.UserCommandInteraction
import io.github.dytroc.commands.ChatInputKommand
import io.github.dytroc.commands.UserContextKommand
import io.github.dytroc.commands.getCommands

object KommandRegistry {
    val mappers = HashMap<String, ExecutionMapper>()
    val userMap = HashMap<String, suspend (UserCommandInteraction) -> Unit>()

    fun initialize() {
        getCommands(ChatInputKommand::class).forEach {
            val mapper = ExecutionMapper()
            GroupableContext(mapper).apply(it.context)
            mappers[it.name] = mapper
        }

        getCommands(UserContextKommand::class).forEach { userMap[it.name] = it::executes }
    }
}