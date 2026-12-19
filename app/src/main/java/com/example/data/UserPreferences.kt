package com.example.data

import android.content.Context

class UserPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "").orEmpty()

    fun setUserName(name: String) {
        prefs.edit().putString(KEY_USER_NAME, name.trim()).apply()
    }

    companion object {
        private const val PREFS_NAME = "study_hub_prefs"
        private const val KEY_USER_NAME = "user_display_name"
    }
}
