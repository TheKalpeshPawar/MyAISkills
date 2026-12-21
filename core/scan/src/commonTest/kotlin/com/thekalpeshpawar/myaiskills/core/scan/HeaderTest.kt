package com.thekalpeshpawar.myaiskills.core.scan

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import kotlin.test.Test

class HeaderTest {
    private fun description(header: String): String? =
        parseMarkdownHeader("---\n$header\n---\nbody")?.get("description")

    @Test
    fun `plain, quoted and multi line values are read`() {
        mapOf(
            "description: Reviews code." to "Reviews code.",
            "description: \"Says \\\"hi\\\" \\u00e9\\\\\"" to "Says \"hi\" é\\",
            "description: 'It''s fine'" to "It's fine",
            "description: Reviews code # note" to "Reviews code",
            "description: Use C# and F#" to "Use C# and F#",
            "description: first\n  second\n  third" to "first second third",
            "description:\n  on the next line" to "on the next line",
            "description: |\n  one\n    two\n\n  three\nname: x" to "one\n  two\n\nthree",
            "description: >-\n  one\n  two\n\n  three" to "one two\nthree",
            "description: \"spans\n  lines\"" to "spans lines",
        ).forEach { (header, expected) ->
            assertThat(description(header), name = header).isEqualTo(expected)
        }
    }

    @Test
    fun `values that are not valid YAML are still read`() {
        assertThat(description("description: Use when: the user asks")).isEqualTo("Use when: the user asks")
        assertThat(description("description: \"never closed")).isEqualTo("never closed")
        assertThat(description("description: \"ends with \\")).isEqualTo("ends with \\")
    }

    @Test
    fun `missing values are not returned`() {
        listOf("description:", "description: ~", "description: null", "name: x", "").forEach { header ->
            assertThat(description(header), name = header).isNull()
        }
    }

    @Test
    fun `nested keys and the body are not mistaken for values`() {
        assertThat(parseMarkdownHeader("---\nmeta:\n  name: inner\nname: outer\n---\nname: body")?.get("name"))
            .isEqualTo("outer")
    }

    @Test
    fun `byte order marks and Windows line ends are accepted`() {
        assertThat(parseMarkdownHeader("\uFEFF---\r\nname: 👩‍💻 x\r\n---\r\n")).isEqualTo(mapOf("name" to "👩‍💻 x"))
    }

    @Test
    fun `a file without a complete header has none`() {
        listOf("", "# Title", "\n---\nname: x\n---", "---\nname: x", "----\nname: x\n----").forEach { text ->
            assertThat(parseMarkdownHeader(text), name = text).isNull()
        }
    }

    @Test
    fun `TOML text values before the first table are read`() {
        val toml = """
            # description = "comment"
            description = "Says \"hi\" # not a comment" # comment
            "name" = 'C:\path'
            prompt = '''
            description = "inside the prompt"
            [not a table]
            '''
            count = 3
            [table]
            name = "inner"
        """.trimIndent()

        assertThat(parseTomlHeader(toml)).isEqualTo(
            mapOf(
                "description" to "Says \"hi\" # not a comment",
                "name" to "C:\\path",
                "prompt" to "description = \"inside the prompt\"\n[not a table]",
            ),
        )
    }

    @Test
    fun `broken TOML does not fail`() {
        assertThat(parseTomlHeader("name = \"open\nother")).isEmpty()
        assertThat(parseTomlHeader("prompt = \"\"\"open")).isEqualTo(mapOf("prompt" to "open"))
        assertThat(parseTomlHeader("")).isEmpty()
    }
}
