package com.anon.hubplay.data

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("hubplay_prefs", Context.MODE_PRIVATE)

    var shortcutsSeeded: Boolean
        get() = sp.getBoolean("shortcuts_seeded", false)
        set(value) {
            sp.edit().putBoolean("shortcuts_seeded", value).apply()
        }
}
