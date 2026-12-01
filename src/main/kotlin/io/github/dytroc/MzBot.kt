package io.github.dytroc

import io.github.dytroc.data.DatabaseHandler
import io.github.dytroc.features.ChatToPoints
import io.github.dytroc.features.KommandSystem
import io.github.dytroc.features.Recommendation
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

suspend fun main() {
    DatabaseHandler.initTable()

    val bot = KordWrapper(TOKEN).apply {
        addFeatures(
            ChatToPoints,
            KommandSystem,
            Recommendation
        )
    }

    bot.login {
        presence {
            state = "L을 가져가 챌린지 방송중"
        }
    }
}

