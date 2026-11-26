package com.example.notesapp.ui.lock

import android.content.Context

object PinStore {
    private const val PREFS = "pin_prefs"
    private const val KEY_PIN = "pin"

    fun getPin(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PIN, "1234") ?: "1234"
    }

    fun setPin(context: Context, newPin: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PIN, newPin)
            .apply()
    }
}

