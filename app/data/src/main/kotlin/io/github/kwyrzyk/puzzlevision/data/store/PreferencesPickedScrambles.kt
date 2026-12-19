package io.github.kwyrzyk.puzzlevision.data.store

import android.content.Context
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.PickedScrambles

/** In shared preferences: one id per puzzle, small and read once. */
class PreferencesPickedScrambles(context: Context) : PickedScrambles {
    private val preferences = context.getSharedPreferences("picked_scrambles", Context.MODE_PRIVATE)

    override fun picked(puzzle: PuzzleId): Long? =
        if (preferences.contains(puzzle.value)) preferences.getLong(puzzle.value, 0) else null

    override fun pick(puzzle: PuzzleId, id: Long?) {
        val editor = preferences.edit()
        if (id == null) editor.remove(puzzle.value) else editor.putLong(puzzle.value, id)
        editor.apply()
    }
}
