package org.quranreviewer.app

import android.app.Application
import org.quranreviewer.app.data.QuranText
import org.quranreviewer.app.data.SessionStore
import org.quranreviewer.app.data.Settings
import org.quranreviewer.app.speech.ModelManager

/** Holds the app-wide objects. */
class QuranApp : Application() {
    val quran: QuranText by lazy { QuranText.load(this) }
    val sessions: SessionStore by lazy { SessionStore(this) }
    val settings: Settings by lazy { Settings(this) }
    val models: ModelManager by lazy { ModelManager(this) }
}
