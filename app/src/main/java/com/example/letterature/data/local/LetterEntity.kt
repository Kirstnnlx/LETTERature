package com.example.letterature.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "letters")
data class LetterEntity(
    @PrimaryKey
    val id: String,

    val senderName: String,

    val recipientName: String,

    val message: String,

    val stationeryId: String,

    val createdAt: Long,

    val isReceived: Boolean
)
