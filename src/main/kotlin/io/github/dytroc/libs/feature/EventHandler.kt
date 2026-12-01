package io.github.dytroc.libs.feature

import dev.kord.core.event.Event
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.reflect.KClass

class EventHandler<E : Event>(
    val type: KClass<E>, val conditions: E.() -> Boolean, val handler: suspend E.() -> Unit
) {
    @Suppress("UNCHECKED_CAST")
    operator fun invoke(scope: CoroutineScope, event: Event) {
        val casted = event as E
        if (casted.conditions()) scope.launch { casted.handler() }
    }
}