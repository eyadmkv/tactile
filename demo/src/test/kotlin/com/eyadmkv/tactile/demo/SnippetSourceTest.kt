package com.eyadmkv.tactile.demo

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Checks that every code panel prints the source it claims to print.
 *
 * The panels show [Snippets], which is generated from Snippets.kt by tools/extract_snippets.py. If a
 * function in that file changes and the generated text is not refreshed, this test fails, which is
 * the only thing standing between the demo and a panel that documents code nobody runs.
 */
class SnippetSourceTest {

    @Test
    fun everyPanelMatchesItsSource() {
        val source = File(SOURCE).readText()
        val regions = PATTERN.findAll(source).associate { match ->
            match.groupValues[1] to match.groupValues[2].trimEnd('\n')
        }
        val panels = mapOf(
            "capabilities" to Snippets.capabilities,
            "curve" to Snippets.curve,
            "drag" to Snippets.drag,
            "haptic" to Snippets.haptic,
            "lane" to Snippets.lane,
            "overscroll" to Snippets.overscroll,
            "press" to Snippets.press,
            "save" to Snippets.save,
            "segmented" to Snippets.segmented,
            "setup" to Snippets.setup,
            "swipe" to Snippets.swipe,
        )

        assertEquals("the set of snippets changed", regions.keys, panels.keys)
        regions.forEach { (name, code) ->
            assertEquals(
                "the panel for $name does not match Snippets.kt. Run tools/extract_snippets.py.",
                code,
                panels[name],
            )
        }
    }

    private companion object {
        const val SOURCE = "src/main/kotlin/com/eyadmkv/tactile/demo/Snippets.kt"
        val PATTERN = Regex(
            pattern = "^// snippet:(\\w+)\n(.*?)^// end:\\1\n",
            options = setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.MULTILINE),
        )
    }
}
