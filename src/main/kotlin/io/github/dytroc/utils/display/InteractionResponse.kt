package io.github.dytroc.utils.display

import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.response.DeferredMessageInteractionResponseBehavior
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.ActionInteraction
import dev.kord.rest.builder.message.container
import io.github.dytroc.utils.Mailbox.defaults

object InteractionResponse {
    suspend fun DeferredMessageInteractionResponseBehavior.failure(message: String) {
        respond {
            defaults()
            container {
                accentColor = MzColors.FAILURE
                textDisplay("## 명령어 실패")
                textDisplay(message)
            }
        }
    }

    suspend fun ActionInteraction.failure(message: String) {
        respondEphemeral {
            defaults()
            container {
                accentColor = MzColors.FAILURE
                textDisplay("## 명령어 실패")
                textDisplay(message)
            }
        }
    }

    suspend fun ActionInteraction.success(message: String, title: String = "명령어 성공") {
        respondEphemeral {
            defaults()
            container {
                accentColor = MzColors.SUCCESS
                textDisplay("## $title")
                textDisplay(message)
            }
        }
    }
}