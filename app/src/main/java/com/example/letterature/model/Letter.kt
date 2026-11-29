package com.example.letterature.model

import com.example.letterature.StickerState

data class Letter(
    val id: String,
    val senderName: String,
    val recipientName: String,
    val message: String,
    val stationeryId: String,
    val createdAt: Long = System.currentTimeMillis(),

    // Paper customization
    val paperColor: Int? = null,
    val paperTintOpacity: Int = 40,

    // Text customization
    val textColor: Int = 0xFF382B25.toInt(),
    val textColorChosen: Boolean = false,
    val fontId: String = "builtin/classic",
    val fontSize: Int = 18,

    // Text formatting
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val alignment: Int = 1,

    // Sticker customization
    val stickers: List<StickerState> = emptyList()
)