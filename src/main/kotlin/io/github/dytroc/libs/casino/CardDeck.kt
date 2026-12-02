package io.github.dytroc.libs.casino

import dev.kord.common.entity.Snowflake

object CardDecks {
    val emojis = hashMapOf(
        "qs" to Snowflake(1508377792176459906),"qh" to Snowflake(1508377793749188618),"qd" to Snowflake(1508377795170926652),"qc" to Snowflake(1508377796664103003),"ks" to Snowflake(1508377798224379955),"kh" to Snowflake(1508377799738523828),"kd" to Snowflake(1508377801391345734),"kc" to Snowflake(1508377804138348656),"js" to Snowflake(1508377805824593980),"jh" to Snowflake(1508377807225360404),"jd" to Snowflake(1508377808261484575),"jc" to Snowflake(1508377810060967987),"as" to Snowflake(1508377811365265458),"ah" to Snowflake(1508377812631814164),"ad" to Snowflake(1508377814162997349),"ac" to Snowflake(1508377815656042557),"10s" to Snowflake(1508377817497337888),"10h" to Snowflake(1508377819246497933),"10d" to Snowflake(1508377820441739355),"10c" to Snowflake(1508377822178050098),"9s" to Snowflake(1508377823604375722),"9h" to Snowflake(1508377825168851114),"9d" to Snowflake(1508377827005825104),"9c" to Snowflake(1508377829002186842),"8s" to Snowflake(1508377830323392682),"8h" to Snowflake(1508377831938457660),"8d" to Snowflake(1508377833406206004),"8c" to Snowflake(1508377834798841947),"7s" to Snowflake(1508377836246011975),"7h" to Snowflake(1508377837856620544),"7d" to Snowflake(1508377839114653826),"7c" to Snowflake(1508377840951885894),"6s" to Snowflake(1508377843019550740),"6h" to Snowflake(1508377844525305876),"6d" to Snowflake(1508377846471463003),"6c" to Snowflake(1508377848233197578),"5s" to Snowflake(1508377855359324241),"5h" to Snowflake(1508377856781193226),"5d" to Snowflake(1508377858291011724),"5c" to Snowflake(1508377859838971931),"4s" to Snowflake(1508377861109579796),"4h" to Snowflake(1508377862447566962),"4d" to Snowflake(1508377864200917112),"4c" to Snowflake(1508377865714929704),"3s" to Snowflake(1508377867090792531),"3h" to Snowflake(1508377868588023919),"3d" to Snowflake(1508377870072811612),"3c" to Snowflake(1508377871423635598),"2s" to Snowflake(1508377872912482365),"2h" to Snowflake(1508377874388881498),"2d" to Snowflake(1508377875823202325),"2c" to Snowflake(1508377877299597432)
    )
}

class CardDeck {
    companion object {
        private val numbers = (2..9).map { CardValue.Number(it) }
        private val faces = CardFace.entries.map { CardValue.Face(it) }
    }

    val pile = CardSuit.entries.flatMap { suit ->
        numbers.map { PlayingCard(
            it, suit
        ) } + faces.map { PlayingCard(it, suit)} + PlayingCard(
            CardValue.Ace, suit
        )
    }.toMutableSet()

    fun draw() = pile.random().also { pile.remove(it) }

    operator fun minus(value: Collection<PlayingCard>): CardDeck {
        pile.removeAll(value.toSet())
        return this
    }

    operator fun plusAssign(card: PlayingCard) {
        pile.add(card)
    }
}

data class PlayingCard(val value: CardValue, val suit: CardSuit) {
    override fun toString() = "$value${suit.id}"
    fun getEmoji() = "<:card_$this:${CardDecks.emojis[toString()]}>"
}

enum class CardSuit(val id: String) {
    DIAMONDS("d"),
    HEARTS("h"),
    CLUBS("c"),
    SPADES("s")
}

enum class CardFace(val id: String) {
    JACK("j"),
    QUEEN("q"),
    KING("k"),
}

sealed interface CardValue {
    class Number(val id: Int) : CardValue {
        override fun toString() = id.toString()
        override fun hashCode() = id
        override fun equals(other: Any?) = (other as? Number)?.id == id
        override val asNumber = id
    }
    class Face(val face: CardFace) : CardValue {
        override fun toString() = face.id
        override fun equals(other: Any?) = (other as? Face)?.face == face
        override fun hashCode() = face.id.hashCode()
        override val asNumber = 10
    }
    object Ace : CardValue {
        override fun toString() = "a"

        override val asNumber = 11
    }

    val asNumber: Int
}