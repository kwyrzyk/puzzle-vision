package io.github.kwyrzyk.puzzlevision.data.store

import android.content.Context
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.BandPlace
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleBandPlaces

class PreferencesScrambleBandPlaces(context: Context) : ScrambleBandPlaces {
    private val preferences = context.getSharedPreferences("band_places", Context.MODE_PRIVATE)

    override fun get(puzzle: PuzzleId): BandPlace? {
        val top = topKey(puzzle)
        if (!preferences.contains(top)) return null
        return BandPlace(preferences.getFloat(top, 0f), preferences.getFloat(heightKey(puzzle), 0f))
    }

    override fun set(puzzle: PuzzleId, place: BandPlace) = preferences.edit()
        .putFloat(topKey(puzzle), place.top)
        .putFloat(heightKey(puzzle), place.height)
        .apply()

    private fun topKey(puzzle: PuzzleId) = "${puzzle.value}.top"

    private fun heightKey(puzzle: PuzzleId) = "${puzzle.value}.height"
}
