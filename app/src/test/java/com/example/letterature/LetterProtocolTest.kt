package com.example.letterature

import com.example.letterature.model.Letter
import com.example.letterature.model.LetterProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LetterProtocolTest {

    @Test
    fun letterCanBeEncodedAndDecoded() {
        val originalLetter = Letter(
            id = "letter-001",
            senderName = "Ana",
            recipientName = "Mia",
            message = "Hello from LETTERature! 💌",
            stationeryId = "floral-01",
            createdAt = 1795500000000L
        )

        val encoded = LetterProtocol.encode(originalLetter)
        val decoded = LetterProtocol.decode(encoded)

        assertTrue(encoded.startsWith("LETTERATURE_LETTER:"))
        assertEquals(originalLetter, decoded)
    }

    @Test
    fun ordinaryTextIsNotTreatedAsLetter() {
        val message = "Hello! This is a regular message."

        val decoded = LetterProtocol.decode(message)

        assertNull(decoded)
    }

    @Test
    fun invalidLetterJsonDoesNotCrash() {
        val invalidMessage = "LETTERATURE_LETTER:{invalid-json}"

        val decoded = LetterProtocol.decode(invalidMessage)

        assertNull(decoded)
    }
}
