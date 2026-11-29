package com.example.letterature.model

data class IncomingLetter(

    val letter: Letter,

    val senderAddress: String,

    val receivedAt: Long = System.currentTimeMillis()
)
