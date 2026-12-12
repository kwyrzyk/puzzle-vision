package io.github.kwyrzyk.puzzlevision

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

class StringsParityTest {
    @Test
    fun polishHasExactlyTheTranslatableKeysOfEnglish() {
        val english = translatableKeys(File("src/main/res/values/strings.xml"))
        val polish = translatableKeys(File("src/main/res/values-pl/strings.xml"))

        assertEquals("missing in values-pl", emptySet<String>(), english - polish)
        assertEquals("only in values-pl", emptySet<String>(), polish - english)
    }

    /** Names of <string> and <plurals> entries, prefixed by tag, without translatable="false". */
    private fun translatableKeys(file: File): Set<String> {
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val root = builder.parse(file).documentElement
        return listOf("string", "plurals").flatMap { tag ->
            val nodes = root.getElementsByTagName(tag)
            (0 until nodes.length)
                .map { nodes.item(it) as Element }
                .filter { it.getAttribute("translatable") != "false" }
                .map { "$tag/${it.getAttribute("name")}" }
        }.toSet()
    }
}
