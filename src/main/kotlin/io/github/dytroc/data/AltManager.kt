package io.github.dytroc.data

import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.UserBehavior
import dev.kord.core.entity.Member
import io.github.dytroc.guildId

object AltManager {
    private val altCache = HashMap<Snowflake, Snowflake>()

    val UserBehavior.isAlt
        get() = id in altCache.keys

    val UserBehavior.alts
        get() = altCache.filterValues { it == id }.keys

    suspend fun UserBehavior.asMember(): Member
            = altCache[id]?.let { kord.getUser(it)?.fetchMember(guildId) } ?: (this as? Member ?: fetchMember(guildId))

    fun resolve(user: Snowflake) = altCache[user] ?: user
}