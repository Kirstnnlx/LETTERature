package com.example.letterature.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "letters")
data class LetterEntity(

    @PrimaryKey
    val id: String,

    // Basic letter information
    val senderName: String,

    val recipientName: String,

    val message: String,

    val stationeryId: String,

    val createdAt: Long,

    val isReceived: Boolean,

    // Paper customization
    val paperColor: Int? = null,

    @ColumnInfo(defaultValue = "40")
    val paperTintOpacity: Int = 40,

    // Text customization
    @ColumnInfo(defaultValue = "-13096155")
    val textColor: Int = 0xFF382B25.toInt(),

    @ColumnInfo(defaultValue = "0")
    val textColorChosen: Boolean = false,

    @ColumnInfo(defaultValue = "'builtin/classic'")
    val fontId: String = "builtin/classic",

    @ColumnInfo(defaultValue = "18")
    val fontSize: Int = 18,

    // Text formatting
    @ColumnInfo(defaultValue = "0")
    val bold: Boolean = false,

    @ColumnInfo(defaultValue = "0")
    val italic: Boolean = false,

    @ColumnInfo(defaultValue = "0")
    val underline: Boolean = false,

    @ColumnInfo(defaultValue = "1")
    val alignment: Int = 1,

    // Letter collection management
    @ColumnInfo(defaultValue = "0")
    val isDraft: Boolean = false,

    @ColumnInfo(defaultValue = "0")
    val isFavorite: Boolean = false,

    // Sticker customization
    @ColumnInfo(defaultValue = "'[]'")
    val stickersJson: String = "[]"
)