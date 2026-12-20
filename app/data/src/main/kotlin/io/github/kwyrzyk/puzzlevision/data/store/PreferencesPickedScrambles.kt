package io.github.kwyrzyk.puzzlevision.data.store

import android.content.Context
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.PickedScrambles

/** In shared preferences: the puzzle and one scramble id per puzzle, small and read once. */
class PreferencesPickedScrambles(context: Context) : PickedScrambles {
    private val preferences = context.getSharedPreferences("picked_scrambles", Context.MODE_PRIVATE)

    override var puzzle: PuzzleId?
        get() = preferences.getString(PUZZLE, null)?.let(::PuzzleId)
        set(value) = preferences.edit().putString(PUZZLE, value?.value).apply()

    override fun picked(puzzle: PuzzleId): Long? =
        if (preferences.contains(puzzle.value)) preferences.getLong(puzzle.value, 0) else null

    override fun pick(puzzle: PuzzleId, id: Long?) {
        val editor = preferences.edit()
        if (id == null) editor.remove(puzzle.value) else editor.putLong(puzzle.value, id)
        editor.apply()
    }

    private companion object {
        /** Not a puzzle id. */
        const val PUZZLE = "picked puzzle"
    }
}
