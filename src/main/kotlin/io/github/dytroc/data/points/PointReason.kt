package io.github.dytroc.data.points

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.Serial

@Serializable
sealed interface PointReason {
    val display: String
    val id: String

    @Serializable
    @SerialName("???")
    data object Unset : PointReason {
        override val display = "이유 불명"
        override val id = "???"
    }

    @Serializable
    @SerialName("rec")
    data class Recommendation(val messageId: ULong) : PointReason {
        override val display = "개념글"
        override val id = "rec"
    }

    @Serializable
    @SerialName("cte")
    data class ChatToEarn(val messageId: ULong) : PointReason {
        override val display = "채팅"
        override val id = "cte"
    }

    @Serializable
    @SerialName("dly")
    data class DailyCheck(val year: Int, val month: Int, val day: Int) : PointReason {
        override val display = "출석체크"
        override val id = "dly"
    }

    @Serializable
    @SerialName("bjk")
    data class Blackjack(val message: String) : PointReason {
        override val display = "블랙잭"
        override val id = "bjk"
    }

    @Serializable
    @SerialName("tco")
    data class TargetedConsumption(val category: String, val targetId: ULong) : PointReason {
        override val display = "목표형 소비"
        override val id = "tco"
    }

    @Serializable
    @SerialName("vce")
    data class VoiceChatEarn(val channelId: ULong) : PointReason {
        override val display = "음성 채널"
        override val id = "vce"
    }
}