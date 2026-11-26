package com.example.notesapp.ui.lock

import android.content.Context

object LockPrefs {
    private const val PREFS = "lock_prefs"
    private const val KEY_UNLOCKED = "unlocked"

    fun isUnlocked(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_UNLOCKED, false)
    }

    fun setUnlocked(context: Context, unlocked: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_UNLOCKED, unlocked)
            .apply()
    }
}
