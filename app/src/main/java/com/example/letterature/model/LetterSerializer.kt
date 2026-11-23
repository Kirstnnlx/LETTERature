package com.example.letterature.model

import org.json.JSONObject

object LetterSerializer {

    fun toJson(letter: Letter): String {
        return JSONObject().apply {
            put("id", letter.id)
            put("senderName", letter.senderName)
            put("recipientName", letter.recipientName)
            put("message", letter.message)
            put("stationeryId", letter.stationeryId)
            put("createdAt", letter.createdAt)
        }.toString()
    }

    fun fromJson(json: String): Letter {
        val obj = JSONObject(json)

        return Letter(
            id = obj.getString("id"),
            senderName = obj.getString("senderName"),
            recipientName = obj.getString("recipientName"),
            message = obj.getString("message"),
            stationeryId = obj.getString("stationeryId"),
            createdAt = obj.getLong("createdAt")
        )
    }
}
