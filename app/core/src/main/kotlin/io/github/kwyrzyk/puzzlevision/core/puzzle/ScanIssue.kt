package io.github.kwyrzyk.puzzlevision.core.puzzle

/** What explains a scan that is not exactly the expected state. */
enum class ScanIssue(
    /** The puzzle may still be scrambled right: a warning, not a mismatch. */
    val sameScramble: Boolean
) {
    /** The two cannot be told apart. */
    COLOR_SCHEME_OR_ORIENTATION(true),
    SCAN_TURNED(true),
    SCAN_FROM_BACK(true),

    /** Scrambled held turned, for a puzzle where that gives another scramble. */
    WRONG_ORIENTATION(false)
}
