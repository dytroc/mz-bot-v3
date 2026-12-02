package io.github.dytroc.libs.casino

import dev.kord.rest.builder.component.ContainerBuilder

sealed interface GameMode {
    object Singleplayer : GameMode
    data class Multiplayer(val minPlayers: Int, val maxPlayers: Int) : GameMode
}

interface GambleInfo {
    val gameMode: GameMode
    val name: String
    val description: ContainerBuilder

    fun start(params: GambleParams, bets: MutableList<Bet>): Gamble
}