package com.example.letterature

import com.example.letterature.model.Letter
import com.example.letterature.model.LetterSerializer
import org.junit.Assert.assertEquals
import org.junit.Test

class LetterSerializerTest {

    @Test
    fun letterCanBeConvertedToJsonAndBack() {

        val originalLetter = Letter(
            id = "letter-001",
            senderName = "Ana",
            recipientName = "Mia",
            message = "Hello from LETTERature! 💌",
            stationeryId = "floral-01",
            createdAt = 1795500000000L
        )

        val json = LetterSerializer.toJson(originalLetter)

        val restoredLetter = LetterSerializer.fromJson(json)

        assertEquals(originalLetter, restoredLetter)
    }
}
