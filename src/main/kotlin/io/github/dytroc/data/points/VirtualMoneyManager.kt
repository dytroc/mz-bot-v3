package io.github.dytroc.data.points

import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.UserBehavior

object VirtualMoneyManager {
    internal val carriers = HashMap<Snowflake, VirtualMoneyCarrier>()

    val UserBehavior.carrier
        get() = id.carrier

    private val Snowflake.carrier
        get() = carriers.getOrPut(this) { VirtualMoneyCarrier() }

    val UserBehavior.virtual
        get() = id.virtual

    val Snowflake.virtual
        get() = carrier.sum

    fun UserBehavior.addVirtual(key: String, value: Long) = addVirtual(id, key, value)
    fun addVirtual(id: Snowflake, key: String, value: Long) = id.carrier.add(key, value)
    fun UserBehavior.removeVirtual(key: String) = carrier.remove(key)

    fun UserBehavior.getVirtual(key: String) = getVirtual(id, key)
    fun getVirtual(id: Snowflake, key: String) = id.carrier.get(key)
}

class VirtualMoneyCarrier {
    private val map = mutableMapOf<String, Long>()
    var sum = 0L
        private set

    fun add(key: String, value: Long) {
        map[key] = get(key) + value
        sum += value
    }

    fun remove(key: String) {
        map.remove(key)?.let { sum -= it }
    }

    fun get(key: String) = map[key] ?: 0
}