package com.example.letterature.model

data class Letter(
    val id: String,
    val senderName: String,
    val recipientName: String,
    val message: String,
    val stationeryId: String,
    val createdAt: Long = System.currentTimeMillis()
)
