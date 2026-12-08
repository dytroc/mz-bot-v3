package io.github.dytroc.data

import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.UserBehavior
import dev.kord.core.entity.Member
import io.github.dytroc.guildId
import io.github.dytroc.utils.Snowstorm.snow
import io.github.dytroc.utils.SystemHelper.env
import java.io.File

object AltManager {
    private val altCache = File(env("ALT_CACHE_PATH")).useLines { lines ->
        lines.associate {
            it.substringBefore("=").snow to it.substringAfter("=").snow
        }
    }

    val UserBehavior.isAlt
        get() = id in altCache.keys

    val UserBehavior.alts
        get() = altCache.filterValues { it == id }.keys

    suspend fun UserBehavior.asMember(): Member
            = altCache[id]?.let { kord.getUser(it)?.fetchMember(guildId) } ?: (this as? Member ?: fetchMember(guildId))

    fun resolve(user: Snowflake) = altCache[user] ?: user
}