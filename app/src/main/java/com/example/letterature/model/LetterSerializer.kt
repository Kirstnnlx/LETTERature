package com.example.letterature.model

import org.json.JSONObject

object LetterSerializer {

    fun toJson(letter: Letter): String {

        return JSONObject().apply {

            // Basic letter information
            put("id", letter.id)
            put("senderName", letter.senderName)
            put("recipientName", letter.recipientName)
            put("message", letter.message)
            put("stationeryId", letter.stationeryId)
            put("createdAt", letter.createdAt)

            // Paper customization
            put("paperColor", letter.paperColor ?: JSONObject.NULL)
            put("paperTintOpacity", letter.paperTintOpacity)

            // Text customization
            put("textColor", letter.textColor)
            put("textColorChosen", letter.textColorChosen)
            put("fontId", letter.fontId)
            put("fontSize", letter.fontSize)

            // Text formatting
            put("bold", letter.bold)
            put("italic", letter.italic)
            put("underline", letter.underline)
            put("alignment", letter.alignment)

        }.toString()
    }

    fun fromJson(json: String): Letter {

        val obj = JSONObject(json)

        return Letter(

            // Basic letter information
            id = obj.getString("id"),
            senderName = obj.getString("senderName"),
            recipientName = obj.getString("recipientName"),
            message = obj.getString("message"),
            stationeryId = obj.getString("stationeryId"),
            createdAt = obj.getLong("createdAt"),

            // Paper customization
            paperColor = if (obj.isNull("paperColor")) {
                null
            } else {
                obj.getInt("paperColor")
            },

            paperTintOpacity = obj.optInt(
                "paperTintOpacity", 40
            ).coerceIn(0, 100),

            // Text customization
            textColor = obj.optInt(
                "textColor", 0xFF382B25.toInt()
            ),

            textColorChosen = obj.optBoolean(
                "textColorChosen", false
            ),

            fontId = obj.optString(
                "fontId", "builtin/classic"
            ),

            fontSize = obj.optInt(
                "fontSize", 18
            ).coerceIn(10, 48),

            // Text formatting
            bold = obj.optBoolean("bold", false),

            italic = obj.optBoolean("italic", false),

            underline = obj.optBoolean("underline", false),

            alignment = obj.optInt(
                "alignment", 1
            ).coerceIn(0, 2)
        )
    }
}