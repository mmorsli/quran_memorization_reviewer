package org.quranreviewer.app.data

import android.content.Context
import org.quranreviewer.matcher.MatchSettings

class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var strictPronunciation: Boolean
        get() = prefs.getBoolean("strict", false)
        set(value) = prefs.edit().putBoolean("strict", value).apply()

    fun matchSettings() = MatchSettings(strictPronunciation = strictPronunciation)
}
