package io.github.kwyrzyk.puzzlevision.ui.settings

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi

/** Languages of the app by tag; null: the system's. */
internal val LANGUAGES = listOf(null, "pl", "en")

/** Per-app language, from Android 13; it also shows in the system settings of the app. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class AppLanguage(context: Context) {
    private val manager = context.getSystemService(LocaleManager::class.java)

    /** The activity is recreated in the new language. */
    var tag: String?
        get() = manager.applicationLocales.takeUnless { it.isEmpty }?.get(0)?.language
        set(value) {
            manager.applicationLocales =
                if (value ==
                    null
                ) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(value)
                }
        }

    /** Named in the language of the app, e.g. "polski". */
    fun systemName(context: Context): String {
        val shown = context.resources.configuration.locales[0]
        return manager.systemLocales[0].getDisplayLanguage(shown)
    }
}
