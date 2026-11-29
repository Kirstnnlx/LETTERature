package com.example.letterature.model

import com.example.letterature.StickerState
import org.json.JSONArray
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

            // Sticker customization
            put("stickers", stickersToJson(letter.stickers))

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
            ).coerceIn(0, 2),

            // Sticker customization
            stickers = stickersFromJson(
                obj.optJSONArray("stickers")
            )
        )
    }

    fun stickersToJson(
        stickers: List<StickerState>
    ): JSONArray {

        return JSONArray().apply {

            stickers.forEach { sticker ->

                put(
                    JSONObject().apply {

                        put("filename", sticker.filename)
                        put("centerX", sticker.centerX.toDouble())
                        put("centerY", sticker.centerY.toDouble())
                        put("size", sticker.size.toDouble())
                        put("rotation", sticker.rotation.toDouble())
                    }
                )
            }
        }
    }

    fun stickersFromJson(
        array: JSONArray?
    ): List<StickerState> {

        if (array == null) return emptyList()

        val stickers = mutableListOf<StickerState>()

        for (index in 0 until array.length()) {

            val obj = array.optJSONObject(index) ?: continue

            val filename = obj.optString("filename", "")

            if (!filename.matches(Regex("[0-9]+\\.png"))) {
                continue
            }

            val centerX = obj.optDouble("centerX", 0.5).toFloat()
            val centerY = obj.optDouble("centerY", 0.5).toFloat()
            val size = obj.optDouble("size", 0.25).toFloat()
            val rotation = obj.optDouble("rotation", 0.0).toFloat()

            if (
                !centerX.isFinite() ||
                !centerY.isFinite() ||
                !size.isFinite() ||
                !rotation.isFinite()
            ) {
                continue
            }

            stickers.add(
                StickerState(
                    filename = filename,
                    centerX = centerX.coerceIn(0f, 1f),
                    centerY = centerY.coerceIn(0f, 1f),
                    size = size.coerceIn(0.10f, 0.75f),
                    rotation = rotation % 360f
                )
            )
        }

        return stickers
    }
}