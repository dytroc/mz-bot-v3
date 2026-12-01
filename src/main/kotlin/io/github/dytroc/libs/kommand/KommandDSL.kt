package io.github.dytroc.libs.kommand

import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.rest.builder.interaction.*

typealias Execution = suspend ChatInputCommandInteraction.() -> Unit
typealias MapKey = Pair<String, String>

@DslMarker
annotation class KommandDslMarker

abstract class ArgumentContext<T : BaseInputChatBuilder>(internal val mapper: ExecutionMapper, internal val mapKey: MapKey) {
    internal var builder: T? = null

    fun user(name: String, description: String, required: Boolean = false) {
        builder?.user(name, description) { this.required = required }
    }

    fun string(name: String, description: String, required: Boolean = false, choiceContext: StringChoiceContext.() -> Unit = {}) {
        builder?.string(name, description) {
            this.required = required
            StringChoiceContext().apply(choiceContext).choices.forEach { (key, value) ->
                choice(value, key)
            }
        }
    }

    fun number(name: String, description: String, required: Boolean = false, option: NumberOptionBuilder.() -> Unit = {}) {
        builder?.number(name, description) {
            this.required = required
            option()
        }
    }

    fun integer(name: String, description: String, required: Boolean = false, option: IntegerOptionBuilder.() -> Unit = {}) {
        builder?.integer(name, description) {
            this.required = required
            option()
        }
    }

    fun executes(execution: Execution) {
        mapper[mapKey] = execution
    }
}

class StringChoiceContext {
    internal val choices = HashSet<Pair<String, String>>()

    fun choice(name: String, value: String) {
        choices.add(Pair(name, value))
    }
}

private interface Subcommandable {
    fun subcommand(name: String, description: String, inner: StrictArgumentContext.() -> Unit)
}

@KommandDslMarker
class StrictArgumentContext(executionMapper: ExecutionMapper, mapKey: MapKey) : ArgumentContext<BaseInputChatBuilder>(executionMapper, mapKey)

@KommandDslMarker
class SubcommandArgumentContext(val mapper: ExecutionMapper, val group: String) : Subcommandable {
    var builder: GroupCommandBuilder? = null

    override fun subcommand(name: String, description: String, inner: StrictArgumentContext.() -> Unit) {
        val context = StrictArgumentContext(mapper, group to name)

        builder?.subCommand(name, description) {
            context.builder = this
        }

        context.apply(inner)
    }
}

@KommandDslMarker
class GroupableContext(mapper: ExecutionMapper)
    : ArgumentContext<ChatInputCreateBuilder>(mapper, "" to ""), Subcommandable {
    fun group(name: String, description: String, inner: SubcommandArgumentContext.() -> Unit) {
        val context = SubcommandArgumentContext(mapper, name)
        builder?.group(name, description) { context.builder = this }
        context.apply(inner)
    }

    override fun subcommand(name: String, description: String, inner: StrictArgumentContext.() -> Unit) {
        val context = StrictArgumentContext(mapper, "" to name)
        builder?.subCommand(name, description) { context.builder = this }
        context.apply(inner)
    }
}

class ExecutionMapper : MutableMap<MapKey, Execution> by HashMap()