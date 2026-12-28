package io.github.kwyrzyk.puzzlevision

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

/** Switches of debug builds, kept across starts and installs. */
object DebugOptions {
    private var preferences: SharedPreferences? = null
    private var grids by mutableStateOf(false)

    /** Runs every parameter grid in the code, e.g. the vision variants on each frame; logged only. */
    var parameterGrids: Boolean
        get() = BuildConfig.DEBUG && grids
        set(value) {
            grids = value
            preferences?.edit { putBoolean(GRIDS, value) }
        }

    fun load(context: Context) {
        if (!BuildConfig.DEBUG) return
        preferences = context.getSharedPreferences("debug_options", Context.MODE_PRIVATE).also {
            grids = it.getBoolean(GRIDS, false)
        }
    }

    private const val GRIDS = "parameter_grids"
}
