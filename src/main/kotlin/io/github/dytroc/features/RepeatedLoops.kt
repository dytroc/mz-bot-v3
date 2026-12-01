package io.github.dytroc.features

import dev.kord.core.Kord
import io.github.dytroc.commands.handleDailyChecks
import io.github.dytroc.libs.feature.Feature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object RepeatedLoops : Feature("repeated_loops") {
    override fun onAdd(kord: Kord) {
        kord.launch(Dispatchers.Default) { handleDailyChecks(kord) }
    }
}