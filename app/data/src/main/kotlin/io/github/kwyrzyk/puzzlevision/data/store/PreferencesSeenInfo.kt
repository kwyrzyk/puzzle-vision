package io.github.kwyrzyk.puzzlevision.data.store

import android.content.Context
import io.github.kwyrzyk.puzzlevision.core.store.SeenInfo

class PreferencesSeenInfo(context: Context) : SeenInfo {
    private val preferences = context.getSharedPreferences("seen_info", Context.MODE_PRIVATE)

    override fun contains(screen: String) = preferences.getBoolean(screen, false)

    override fun add(screen: String) = preferences.edit().putBoolean(screen, true).apply()
}
