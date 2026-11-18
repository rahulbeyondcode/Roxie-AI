package dev.roxie.chat

import java.net.URI
import java.net.URISyntaxException
import org.commonmark.node.Image
import org.commonmark.node.Node
import org.commonmark.parser.Parser
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.html.UrlSanitizer

private val markdownParser = Parser.builder().build()
private val markdownRenderer = HtmlRenderer.builder()
    .escapeHtml(true)
    .softbreak("<br>\n")
    .sanitizeUrls(true)
    .urlSanitizer(object : UrlSanitizer {
        override fun sanitizeLinkUrl(url: String): String {
            val uri = try {
                URI(url)
            } catch (_: URISyntaxException) {
                return ""
            }
            return if (uri.scheme in setOf("http", "https") && uri.host != null && uri.userInfo == null) url else ""
        }

        override fun sanitizeImageUrl(url: String) = ""
    })
    .nodeRendererFactory { context ->
        object : NodeRenderer {
            override fun getNodeTypes(): Set<Class<out Node>> = setOf(Image::class.java)

            override fun render(node: Node) {
                var child = node.firstChild
                while (child != null) {
                    context.render(child)
                    child = child.next
                }
            }
        }
    }
    .build()

internal fun renderChatMarkdown(text: String): String = markdownRenderer.render(markdownParser.parse(text))
