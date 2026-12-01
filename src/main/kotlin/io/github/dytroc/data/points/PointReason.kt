package io.github.dytroc.data.points

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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

}