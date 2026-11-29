package com.example.letterature.model

object LetterAcknowledgment {

    private const val PREFIX = "LETTERATURE_ACK:"

    fun encode(letterId: String): String {
        return "$PREFIX$letterId"
    }

    fun decode(message: String): String? {

        if (!message.startsWith(PREFIX)) {
            return null
        }

        val letterId = message
            .removePrefix(PREFIX)
            .trim()

        return letterId.takeIf {
            it.isNotBlank()
        }
    }

    fun isAcknowledgment(message: String): Boolean {
        return message.startsWith(PREFIX)
    }
}
