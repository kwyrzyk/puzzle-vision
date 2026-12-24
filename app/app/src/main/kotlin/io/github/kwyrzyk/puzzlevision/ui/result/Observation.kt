package io.github.kwyrzyk.puzzlevision.ui.result

import androidx.annotation.StringRes
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScanIssue

/** What the user reads: a title and what to check or do. */
data class Observation(
    @get:StringRes val title: Int,
    @get:StringRes val details: List<Int> = emptyList()
)

/** The issue that rules out the scramble gives the title, else the first one. */
internal fun Set<ScanIssue>.observation() =
    Observation(minBy { it.sameScramble }.title, map { it.detail })

private val ScanIssue.title
    get() = when (this) {
        ScanIssue.SCAN_TURNED -> R.string.verdict_probable_match
        ScanIssue.COLOR_SCHEME_OR_ORIENTATION, ScanIssue.SCAN_FROM_BACK -> R.string.verdict_warning
        ScanIssue.WRONG_ORIENTATION -> R.string.verdict_mismatch
    }

private val ScanIssue.detail
    get() = when (this) {
        ScanIssue.COLOR_SCHEME_OR_ORIENTATION -> R.string.issue_color_scheme_or_orientation
        ScanIssue.SCAN_TURNED -> R.string.issue_scan_turned
        ScanIssue.SCAN_FROM_BACK -> R.string.issue_scan_from_back
        ScanIssue.WRONG_ORIENTATION -> R.string.issue_wrong_orientation
    }
