package io.github.dytroc.libs.feature

import dev.kord.core.Kord
import dev.kord.core.enableEvent
import dev.kord.core.event.Event
import io.github.dytroc.libs.KordWrapper
import io.github.dytroc.logger

abstract class Feature(val name: String) {
    val eventHandlers = HashSet<EventHandler<*>>()

    abstract fun onAdd(kord: Kord)

    protected inline fun<reified E : Event> on(
        noinline conditions: E.() -> Boolean = { true }, noinline handler: suspend E.() -> Unit
    ) {
        eventHandlers.add(EventHandler(E::class, conditions, handler))
    }
}

fun KordWrapper.addFeatures(
    vararg features: Feature
) {
    logger.info { "Registering ${features.size} features:" }
    features.forEach {
        it.onAdd(kord)
        logger.info { " - ${it.name}" }

        for (handler in it.eventHandlers) {
            intentBuilder.enableEvent(handler.type)
            eventHandlers.getOrPut(handler.type, { hashSetOf() }).add(handler)
        }
    }
}