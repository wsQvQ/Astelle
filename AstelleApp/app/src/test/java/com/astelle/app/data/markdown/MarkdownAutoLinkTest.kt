package com.astelle.app.data.markdown

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownAutoLinkTest {

    @Test fun `裸网址被包成链接`() {
        assertEquals(
            "看这里 [github.com/wsQvQ/Astelle](https://github.com/wsQvQ/Astelle) 就行",
            MarkdownAutoLink.apply("看这里 https://github.com/wsQvQ/Astelle 就行"),
        )
    }

    @Test fun `已经是 markdown 链接的不重复处理`() {
        val src = "[仓库](https://github.com/wsQvQ/Astelle)"
        assertEquals(src, MarkdownAutoLink.apply(src))
    }

    @Test fun `行内代码里的网址不动`() {
        val src = "写法是 `https://example.com` 这样"
        assertEquals(src, MarkdownAutoLink.apply(src))
    }

    @Test fun `代码块整块跳过`() {
        val src = "```\nhttps://example.com\n```"
        assertEquals(src, MarkdownAutoLink.apply(src))
    }

    @Test fun `网址后紧跟中文标点 标点不进链接`() {
        val out = MarkdownAutoLink.apply("去 https://x.com，然后回来")
        assertEquals("去 [x.com](https://x.com)，然后回来", out)
    }

    @Test fun `显示文本 去协议去www 最多两段路径 超长省略`() {
        assertEquals("github.com/wsQvQ/Astelle", MarkdownAutoLink.displayText("https://github.com/wsQvQ/Astelle"))
        assertEquals("example.com/a/b", MarkdownAutoLink.displayText("https://www.example.com/a/b/c?x=1"))
        assertEquals("x.com", MarkdownAutoLink.displayText("https://x.com"))
        val long = MarkdownAutoLink.displayText("https://very-long-domain-name-example.com/path")
        assertEquals(28, long.length)
        assertEquals('…', long.last())
    }

    @Test fun `没有网址时原样返回`() {
        val src = "# 标题\n\n正文一段。"
        assertEquals(src, MarkdownAutoLink.apply(src))
    }
}
