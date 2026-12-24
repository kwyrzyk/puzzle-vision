package io.github.kwyrzyk.puzzlevision

import android.util.Log

/** Logcat of debug builds; in release the calls are dropped, messages not even built. */
object DebugLog {
    inline fun d(area: String, message: () -> String) {
        if (BuildConfig.DEBUG) Log.d("DisMiss.$area", message())
    }

    /** One line read by the test analysis: `key=value` separated by ` | `. */
    fun fields(vararg fields: Pair<String, Any?>) =
        fields.joinToString(" | ") { (key, value) -> "$key=$value" }
}
