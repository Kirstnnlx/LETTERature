package com.example.letterature.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_letters")
data class PendingLetterEntity(

    @PrimaryKey
    val id: String,

    val encodedLetter: String,

    val senderAddress: String,

    val receivedAt: Long
)
