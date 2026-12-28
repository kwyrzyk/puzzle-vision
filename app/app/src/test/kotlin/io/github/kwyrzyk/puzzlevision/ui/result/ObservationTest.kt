package io.github.kwyrzyk.puzzlevision.ui.result

import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScanIssue
import org.junit.Assert.assertEquals
import org.junit.Test

class ObservationTest {
    @Test
    fun `a scramble ruled out gives the title, every issue its detail`() {
        val issues = linkedSetOf(ScanIssue.SCAN_TURNED, ScanIssue.SCAN_FROM_BACK)
        val details = listOf(R.string.issue_scan_turned, R.string.issue_scan_from_back)
        assertEquals(Observation(R.string.verdict_probable_match, details), issues.observation())
        assertEquals(
            Observation(R.string.verdict_mismatch, details + R.string.issue_wrong_orientation),
            (issues + ScanIssue.WRONG_ORIENTATION).observation()
        )
    }
}
