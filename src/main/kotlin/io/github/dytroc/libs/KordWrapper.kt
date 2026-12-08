package io.github.dytroc.libs

import dev.kord.core.Kord
import dev.kord.core.event.Event
import dev.kord.core.on
import dev.kord.gateway.Intent
import dev.kord.gateway.Intents
import dev.kord.gateway.builder.LoginBuilder
import io.github.dytroc.libs.feature.EventHandler
import kotlin.reflect.KClass

class KordWrapper(val kord: Kord) {
    internal val eventHandlers = HashMap<KClass<out Event>, HashSet<EventHandler<*>>>()
    internal val intentBuilder = Intents.Builder()
    suspend fun login(builder: LoginBuilder.() -> Unit) {
        kord.on<Event> {
            val handlers = eventHandlers[this::class] ?: return@on
            handlers.forEach {
                it(kord, this)
            }
        }

        kord.login {
            intents = intentBuilder.build() + Intent.GuildVoiceStates + Intent.Guilds
            builder()
        }
    }
}