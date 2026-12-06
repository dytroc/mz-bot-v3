package io.github.dytroc.commands

import dev.kord.core.Kord
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.core.entity.interaction.Interaction
import dev.kord.core.entity.interaction.MessageCommandInteraction
import dev.kord.core.entity.interaction.UserCommandInteraction
import io.github.dytroc.guildId
import io.github.dytroc.libs.kommand.ExecutionMapper
import io.github.dytroc.libs.kommand.GroupableContext
import io.github.dytroc.logger
import io.github.dytroc.utils.SystemHelper.env
import kotlin.reflect.KClass

typealias CtxBuilder = GroupableContext.() -> Unit

interface Kommand<I : Interaction> {
    val name: String
}

sealed interface ChatInputKommand : Kommand<ChatInputCommandInteraction> {
    val description: String
    val context: CtxBuilder
}

sealed interface UserContextKommand : Kommand<UserCommandInteraction> {
    suspend fun executes(interaction: UserCommandInteraction)
}

sealed interface MessageContextKommand : Kommand<MessageCommandInteraction> {
    suspend fun executes(interaction: MessageCommandInteraction)
}

fun <T : Kommand<*>> getCommands(type: KClass<T>) = type.sealedSubclasses.map { requireNotNull(it.objectInstance) }

suspend fun main() {
    val kord = Kord(env("MZ_TOKEN"))

    kord.createGuildApplicationCommands(guildId) {
        getCommands(ChatInputKommand::class).forEach {
            input(it.name, it.description) {
                GroupableContext(ExecutionMapper())
                    .apply { builder = this@input }
                    .apply(it.context)
            }
        }

        getCommands(UserContextKommand::class).forEach {
            user(it.name) {}
        }

        getCommands(MessageContextKommand::class).forEach {
            message(it.name) {}
        }

    }.collect {
        logger.info { "Created command $${it.name}" }
    }
}