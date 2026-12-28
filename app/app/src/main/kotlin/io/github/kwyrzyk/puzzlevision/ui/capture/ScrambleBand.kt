package io.github.kwyrzyk.puzzlevision.ui.capture

import io.github.kwyrzyk.puzzlevision.core.store.BandPlace

/** The part of the preview with the scramble, full width; shares of the preview height. */
data class ScrambleBand(val top: Float, val height: Float) {
    val bottom get() = top + height

    val place get() = BandPlace(top, height)

    /** Moved down by [by], within the preview. */
    fun moved(by: Float) = copy(top = (top + by).coerceIn(0f, 1 - height))

    /** The bottom edge moved down by [by]; the top one stays. */
    fun resized(by: Float) =
        copy(height = (height + by).coerceIn(MIN_HEIGHT, maxOf(MIN_HEIGHT, 1 - top)))

    companion object {
        const val MIN_HEIGHT = 0.06f

        /** The whole preview. */
        val WHOLE = ScrambleBand(0f, 1f)

        /** Holds 2 or 3 lines of a printed scramble. */
        private const val DEFAULT_HEIGHT = 0.16f
        private const val DEFAULT_TOP = 0.22f

        /** At [place] as last used, within the preview; null for the default one. */
        fun start(place: BandPlace?) =
            ScrambleBand(place?.top ?: DEFAULT_TOP, place?.height ?: DEFAULT_HEIGHT)
                .resized(0f)
                .moved(0f)
    }
}
