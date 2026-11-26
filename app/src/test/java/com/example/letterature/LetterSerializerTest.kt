package com.example.letterature

import com.example.letterature.model.Letter
import com.example.letterature.model.LetterMapper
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

    @Test
    fun customizedLetterPreservesAllEditorProperties() {

        val originalState = EditorState(
            message = "A little note for you! 💌",
            template = "ruffle/ruffle_lavender.png",
            paperColor = 0xFFEBC7CD.toInt(),
            paperTintOpacity = 65,
            textColor = 0xFF795548.toInt(),
            textColorChosen = true,
            fontId = "builtin/modern",
            fontSize = 28,
            bold = true,
            italic = true,
            underline = true,
            alignment = 2
        )

        val originalLetter = LetterMapper.fromEditorState(
            state = originalState,
            senderName = "Ana",
            recipientName = "Mia"
        )

        val json = LetterSerializer.toJson(originalLetter)

        val restoredLetter = LetterSerializer.fromJson(json)

        val restoredState = LetterMapper.toEditorState(
            restoredLetter
        )

        assertEquals(originalLetter, restoredLetter)
        assertEquals(originalState, restoredState)
    }
}