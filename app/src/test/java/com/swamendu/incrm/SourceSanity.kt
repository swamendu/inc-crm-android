package com.swamendu.incrm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Cheap guards against the mistakes that reached the phone this week: a brace
 * added without removing the old one, and a screen that ends up with two scroll
 * containers (which silently kills scrolling).
 */
class SourceSanity {

    private fun sources(): List<File> {
        val roots = listOf("src/main/java", "app/src/main/java")
        for (r in roots) {
            val f = File(r)
            if (f.isDirectory) return f.walk().filter { it.extension == "kt" }.toList()
        }
        return emptyList()
    }

    @Test
    fun everySourceFileHasBalancedBraces() {
        val files = sources()
        assertTrue("no source files found - check the working directory", files.isNotEmpty())
        val bad = files.filter {
            val t = it.readText()
            t.count { c -> c == '{' } != t.count { c -> c == '}' }
        }
        assertEquals("unbalanced braces in: " + bad.joinToString { it.name }, emptyList<File>(), bad)
    }

    @Test
    fun theCardScreenHasExactlyOneScrollContainer() {
        val pane = sources().firstOrNull { it.name == "CardPane.kt" } ?: return
        val scrolls = Regex("verticalScroll\\(").findAll(pane.readText()).count()
        assertEquals("CardPane must have exactly one verticalScroll", 1, scrolls)
    }

    @Test
    fun theLayoutPickerIsNotInsideTheCaptionBlock() {
        val pane = sources().firstOrNull { it.name == "CardPane.kt" } ?: return
        val text = pane.readText()
        val caption = text.indexOf("Touching: ")
        val layout = text.indexOf("\"LAYOUT\"")
        assertTrue("both markers must exist", caption > 0 && layout > 0)
        // the if-block that shows the caption must close before the layout row
        val closeAfterCaption = text.indexOf("\n            }\n", caption)
        assertTrue(
            "the LAYOUT row must not sit inside the caption's if-block",
            closeAfterCaption in caption..layout
        )
    }
}
