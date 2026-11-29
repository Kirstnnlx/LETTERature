package com.example.letterature.data.local

import android.content.Context

class UserPreferences(context: Context) {

    companion object {

        private const val PREFS_NAME =
            "letterature_preferences"

        private const val KEY_PEN_NAME =
            "pen_name"

        const val MAX_PEN_NAME_LENGTH = 40
    }

    private val preferences =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    // GET SAVED PEN NAME

    fun getPenName(): String {

        return preferences
            .getString(KEY_PEN_NAME, "")
            .orEmpty()
    }

    // SAVE PEN NAME

    fun savePenName(name: String) {

        val cleanedName = name
            .trim()
            .take(MAX_PEN_NAME_LENGTH)

        preferences.edit()
            .putString(
                KEY_PEN_NAME,
                cleanedName
            )
            .apply()
    }

    // CHECK IF USER HAS A PEN NAME

    fun hasPenName(): Boolean {

        return getPenName().isNotBlank()
    }

    // REMOVE SAVED PEN NAME

    fun clearPenName() {

        preferences.edit()
            .remove(KEY_PEN_NAME)
            .apply()
    }
}
