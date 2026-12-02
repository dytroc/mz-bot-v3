package io.github.dytroc

import dev.kord.common.entity.PresenceStatus
import dev.kord.core.Kord
import io.github.dytroc.data.DatabaseHandler
import io.github.dytroc.features.Casino
import io.github.dytroc.features.ChatToPoints
import io.github.dytroc.features.KommandSystem
import io.github.dytroc.features.Recommendation
import io.github.dytroc.features.RepeatedLoops
import io.github.dytroc.libs.KordWrapper
import io.github.dytroc.libs.feature.addFeatures
import io.github.dytroc.utils.Snowstorm.snow
import io.github.dytroc.utils.SystemHelper.env
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.datetime.TimeZone

private val TOKEN = env("MZ_TOKEN")

val logger = KotlinLogging.logger {}
val guildId = env("MZ_GUILD_ID").snow
val zone = TimeZone.currentSystemDefault()

val isDevMode = env("MZ_MODE") == "dev"

suspend fun main() {
    DatabaseHandler.initTable()

    val bot = KordWrapper(Kord(TOKEN)).apply {
        addFeatures(
            Casino,
            ChatToPoints,
            KommandSystem,
            RepeatedLoops,
            Recommendation
        )
    }

    bot.login {
        presence {
            status = if (isDevMode) PresenceStatus.Idle else PresenceStatus.Online
            state = "L을 가져가 챌린지 방송중"
        }
    }
}

