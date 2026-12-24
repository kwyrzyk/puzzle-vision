package io.github.kwyrzyk.puzzlevision.data.store

import android.content.Context
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleLengths

class PreferencesScrambleLengths(context: Context) : ScrambleLengths {
    private val preferences = context.getSharedPreferences("scramble_lengths", Context.MODE_PRIVATE)

    override fun get(puzzle: PuzzleId): IntRange? {
        val first = firstKey(puzzle)
        if (!preferences.contains(first)) return null
        return preferences.getInt(first, 0)..preferences.getInt(lastKey(puzzle), 0)
    }

    override fun set(puzzle: PuzzleId, lengths: IntRange?) {
        val edit = preferences.edit()
        if (lengths == null) {
            edit.remove(firstKey(puzzle)).remove(lastKey(puzzle))
        } else {
            edit.putInt(firstKey(puzzle), lengths.first).putInt(lastKey(puzzle), lengths.last)
        }
        edit.apply()
    }

    private fun firstKey(puzzle: PuzzleId) = "${puzzle.value}.first"

    private fun lastKey(puzzle: PuzzleId) = "${puzzle.value}.last"
}
