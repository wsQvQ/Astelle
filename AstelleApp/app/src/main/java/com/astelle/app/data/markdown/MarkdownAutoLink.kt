package com.astelle.app.data.markdown

/**
 * 渲染期的裸网址自动链接（2026-12-07）。
 *
 * 只作用于**渲染前的那份副本**，存进库里的正文一个字节都不改 ——
 * 编辑框里你写什么样还是什么样。
 *
 * 两个职责：
 *  1. 把裸 `https://…` 包成 `[显示文本](原网址)`，否则 Markwon 不会认它
 *  2. 显示文本**去掉协议/www、只留一段路径、超长省略**，免得一条长网址把整行撑爆
 *
 * 必须放过的场合（都有单测）：代码块、行内代码、已经是 `[..](..)` 的、`<https://..>`、
 * 网址后面紧跟中文标点（标点不进链接）。
 */
object MarkdownAutoLink {

    /** 裸网址：http(s) 开头，遇到空白/中英文标点/括号就停 */
    private val URL = Regex("""https?://[^\s<>()\[\]"'，。、；：？！）】」』«»]+""")

    private const val MAX_DISPLAY = 28

    fun apply(markdown: String): String {
        if (!markdown.contains("http")) return markdown
        val out = StringBuilder(markdown.length + 64)
        var inFence = false
        for (line in markdown.lineSequence()) {
            val trimmed = line.trimStart()
            if (trimmed.startsWith("```")) {
                inFence = !inFence
                out.append(line).append('\n')
                continue
            }
            if (inFence) {
                out.append(line).append('\n')
                continue
            }
            out.append(linkifyOutsideCodes(line)).append('\n')
        }
        // lineSequence 会补一个尾换行，去掉它保持原样
        return out.toString().removeSuffix("\n").let {
            if (markdown.endsWith("\n")) it + "\n" else it
        }
    }

    /** 把一行按行内代码切成若干段，只对代码段之外的文字做链接化 */
    private fun linkifyOutsideCodes(line: String): String {
        if (!line.contains("http")) return line
        val sb = StringBuilder(line.length + 64)
        var i = 0
        var code = false
        val plain = StringBuilder()
        while (i < line.length) {
            if (line[i] == '`') {
                sb.append(linkifyPlain(plain.toString()))
                plain.setLength(0)
                sb.append('`')
                code = !code
                i++
                continue
            }
            if (code) sb.append(line[i]) else plain.append(line[i])
            i++
        }
        sb.append(linkifyPlain(plain.toString()))
        return sb.toString()
    }

    private fun linkifyPlain(text: String): String {
        if (!text.contains("http")) return text
        return URL.replace(text) { m ->
            val url = m.value.trimEnd('.', ',', ';', ':', '!', '?')
            val start = m.range.first
            val before = text.substring(maxOf(0, start - 2), start)
            val after = text.getOrNull(m.range.last + 1)
            val alreadyLinked = before == "](" || before.endsWith("<")
            when {
                alreadyLinked -> m.value
                // 括号收尾的链接语法（[x](url)）最后一位是 ')'，这里再多看一眼
                after == ')' && before.endsWith("](") -> m.value
                else -> "[${displayText(url)}]($url)"
            }
        }
    }

    /**
     * 显示文本：`github.com/wsQvQ/Astelle`
     * - 去掉 `https://`、`www.`
     * - 丢掉 query / fragment
     * - 主机后面**最多保留一段路径**
     * - 总长超过 28 → 26 + `…`
     */
    fun displayText(url: String): String {
        var s = url.removePrefix("https://").removePrefix("http://")
        s = s.removePrefix("www.")
        val cut = s.indexOfFirst { it == '?' || it == '#' }
        if (cut > 0) s = s.substring(0, cut)
        val slash = s.indexOf('/')
        if (slash > 0) {
            // 最多保留两段路径（`github.com/wsQvQ/Astelle` 得能看出是哪个仓库），
            // 超长再往下砍 —— 先保语义，再保长度
            val segs = s.substring(slash + 1).trimEnd('/').split('/').filter { it.isNotEmpty() }
            s = s.substring(0, slash) + segs.take(2).joinToString("") { "/$it" }
        }
        return if (s.length > MAX_DISPLAY) s.take(MAX_DISPLAY - 1) + "…" else s
    }
}
