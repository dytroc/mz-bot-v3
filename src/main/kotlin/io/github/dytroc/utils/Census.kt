package io.github.dytroc.utils

import dev.kord.core.entity.Member
import kotlinx.coroutines.flow.toList

object Census {
    suspend fun Member.getTopRole() = roles.toList().maxOrNull()
}