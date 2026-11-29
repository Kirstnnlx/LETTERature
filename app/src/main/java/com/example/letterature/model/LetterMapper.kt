package com.example.letterature.model

import com.example.letterature.EditorState
import java.util.UUID

object LetterMapper {

    private const val BLANK_STATIONERY = "blank"

    fun fromEditorState(
        state: EditorState,
        senderName: String,
        recipientName: String,
        id: String = UUID.randomUUID().toString(),
        createdAt: Long = System.currentTimeMillis()
    ): Letter {

        return Letter(
            id = id,
            senderName = senderName,
            recipientName = recipientName,
            message = state.message,
            stationeryId = state.template ?: BLANK_STATIONERY,
            createdAt = createdAt,

            // Paper customization
            paperColor = state.paperColor,
            paperTintOpacity = state.paperTintOpacity,

            // Text customization
            textColor = state.textColor,
            textColorChosen = state.textColorChosen,
            fontId = state.fontId,
            fontSize = state.fontSize,

            // Text formatting
            bold = state.bold,
            italic = state.italic,
            underline = state.underline,
            alignment = state.alignment,

            // Sticker customization
            stickers = state.stickers
        )
    }

    fun toEditorState(letter: Letter): EditorState {

        return EditorState(
            message = letter.message,

            template = letter.stationeryId.takeUnless {
                it == BLANK_STATIONERY || it.isBlank()
            },

            paperColor = letter.paperColor,
            paperTintOpacity = letter.paperTintOpacity,
            textColor = letter.textColor,
            textColorChosen = letter.textColorChosen,
            fontId = letter.fontId,
            fontSize = letter.fontSize,
            bold = letter.bold,
            italic = letter.italic,
            underline = letter.underline,
            alignment = letter.alignment,

            // Sticker customization
            stickers = letter.stickers
        )
    }
}