package com.example.letterature.model

object LetterProtocol {

    private const val LETTER_PREFIX = "LETTERATURE_LETTER:"

    fun encode(letter: Letter): String {
        return LETTER_PREFIX + LetterSerializer.toJson(letter)
    }

    fun decode(message: String): Letter? {
        if (!message.startsWith(LETTER_PREFIX)) {
            return null
        }

        val json = message.removePrefix(LETTER_PREFIX)

        return try {
            LetterSerializer.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }
}
