package io.github.kwyrzyk.puzzlevision.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoxLinesTest {
    private fun box(left: Int, top: Int, height: Int = 10) =
        Box(left.toDouble(), left + 40.0, top.toDouble(), (top + height).toDouble())

    @Test
    fun boxesAtOneHeightAreOneLine() {
        val found = boxLines(listOf(box(100, 13), box(0, 10), box(50, 30)))!!
        assertEquals(listOf(0.0 to 140.0, 50.0 to 90.0), found.lines.map { it.left to it.right })
        assertEquals(listOf(16.5, 35.0), found.lines.map { it.y })
    }

    @Test
    fun aBoxOverSeveralLinesIsDivided() {
        val single = listOf(box(0, 0), box(0, 20), box(0, 40))
        val found = boxLines(single + box(60, 0, height = 50))!!
        assertEquals(3, found.lines.size)
        assertEquals(List(3) { 100.0 }, found.lines.map { it.right })
    }

    @Test
    fun noBoxesNoLines() = assertNull(boxLines(emptyList()))
}
