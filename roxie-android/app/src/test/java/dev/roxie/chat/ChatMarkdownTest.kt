package dev.roxie.chat

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMarkdownTest {
    @Test
    fun `markdown renders bold and web links without allowing raw HTML or images`() {
        val html = renderChatMarkdown(
            "**Hello** [docs](https://example.org) ![avatar](https://example.org/image.png)\n\n" +
                "<img src='https://example.org/raw.png'>\n\n[unsafe](javascript:alert(1))",
        )
        assertTrue(html.contains("<strong>Hello</strong>"))
        assertTrue(html.contains("href=\"https://example.org\""))
        assertTrue(html.contains("avatar"))
        assertFalse(html.contains("<img"))
        assertFalse(html.contains("image.png"))
        assertFalse(html.contains("href=\"javascript:"))
    }
}
