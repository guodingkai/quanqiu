package com.aicompanion.app.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.Color

/**
 * 简易 Markdown 渲染器，处理 index.html 中 renderMarkdown 的核心语法。
 * 支持的语法：代码块、行内代码、# 标题、**粗体**、*斜体*、~~删除线~~、
 * [链接](url)、> 引用、- / * 列表、1. 有序列表、普通段落。
 */
sealed class MarkdownBlock {
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock()
    data class Header(val level: Int, val text: String) : MarkdownBlock()
    data class Quote(val text: String) : MarkdownBlock()
    data class ListItem(val ordered: Boolean, val content: AnnotatedString, val index: Int = 0) : MarkdownBlock()
    data class Paragraph(val content: AnnotatedString) : MarkdownBlock()
    data class HorizontalRule(val dummy: Unit = Unit) : MarkdownBlock()
    data class Empty(val dummy: Unit = Unit) : MarkdownBlock()
}

object MarkdownRenderer {

    private val codeBlockRegex = Regex("""```(\w*)\n?([\s\S]*?)```""")
    private val inlineCodeRegex = Regex("`([^`\n]+)`")
    private val headerRegex = Regex("""^(#{1,3})\s+(.+)$""")
    private val boldItalicRegex = Regex("""\*\*\*(.+?)\*\*\*""")
    private val boldRegex = Regex("""\*\*(.+?)\*\*""")
    private val italicRegex = Regex("""\*(.+?)\*""")
    private val strikeRegex = Regex("""~~(.+?)~~""")
    private val linkRegex = Regex("""\[([^\]]+)\]\(([^)]+)\)""")
    private val quoteRegex = Regex("""^&gt;\s*(.+)$|^>\s*(.+)$""")
    private val ulListRegex = Regex("""^[\-\*]\s+(.+)$""")
    private val olListRegex = Regex("""^\d+\.\s+(.+)$""")
    private val hrRegex = Regex("""^---+$""")

    fun parse(text: String, accent: Color, textMuted: Color, codeBg: Color): List<MarkdownBlock> {
        val blocks = mutableListOf<MarkdownBlock>()

        // 1. 先抽取代码块 (用占位符替换避免内部被二次解析)
        val codeBlocks = mutableListOf<Pair<String, String>>()
        var processed = codeBlockRegex.replace(text) { mr ->
            val lang = mr.groupValues[1]
            val code = mr.groupValues[2].trim()
            codeBlocks.add(lang to code)
            "\u0000CODE${codeBlocks.size - 1}\u0000"
        }

        // 2. 按行处理其它语法
        val lines = processed.split("\n")
        var i = 0
        var olIndex = 0
        while (i < lines.size) {
            val line = lines[i]

            // 代码块占位
            val codePlaceholder = Regex("\u0000CODE(\\d+)\u0000").find(line)
            if (codePlaceholder != null) {
                val (lang, code) = codeBlocks[codePlaceholder.groupValues[1].toInt()]
                blocks.add(MarkdownBlock.CodeBlock(lang, code))
                i++; continue
            }

            val trimmed = line.trim()

            if (trimmed.isEmpty()) {
                blocks.add(MarkdownBlock.Empty()); olIndex = 0; i++; continue
            }

            hrRegex.find(trimmed)?.let {
                blocks.add(MarkdownBlock.HorizontalRule()); i++; return@let
            }

            headerRegex.find(trimmed)?.let { mr ->
                val level = mr.groupValues[1].length
                val content = mr.groupValues[2]
                blocks.add(MarkdownBlock.Header(level, content))
                i++; return@let
            }

            quoteRegex.find(trimmed)?.let { mr ->
                val content = mr.groupValues[1].ifEmpty { mr.groupValues[2] }
                blocks.add(MarkdownBlock.Quote(content)); i++; return@let
            }

            ulListRegex.find(trimmed)?.let { mr ->
                blocks.add(MarkdownBlock.ListItem(false, renderInline(mr.groupValues[1], accent, textMuted, codeBg)))
                i++; return@let
            }

            olListRegex.find(trimmed)?.let { mr ->
                olIndex++
                blocks.add(MarkdownBlock.ListItem(true, renderInline(mr.groupValues[1], accent, textMuted, codeBg), olIndex))
                i++; return@let
            }

            // 普通段落
            blocks.add(MarkdownBlock.Paragraph(renderInline(trimmed, accent, textMuted, codeBg)))
            olIndex = 0
            i++
        }

        return blocks
    }

    /** 解析行内格式，返回 AnnotatedString */
    fun renderInline(text: String, accent: Color, textMuted: Color, codeBg: Color): AnnotatedString {
        // 先处理行内代码 (避免内部被其它规则匹配)
        val codeSegments = mutableListOf<String>()
        var s = inlineCodeRegex.replace(text) { mr ->
            codeSegments.add(mr.groupValues[1])
            "\u0001CODE${codeSegments.size - 1}\u0001"
        }

        return buildAnnotatedString {
            var pos = 0
            val pattern = Regex(
                """\*\*\*.+?\*\*\*|\*\*.+?\*\*|\*.+?\*|~~.+?~~|\[[^\]]+\]\([^)]+\)|\u0001CODE\d+\u0001"""
            )
            for (m in pattern.findAll(s)) {
                if (m.range.first > pos) append(s.substring(pos, m.range.first))
                val tok = m.value
                when {
                    tok.startsWith("***") -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                            append(tok.removeSurrounding("***"))
                        }
                    }
                    tok.startsWith("**") -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(tok.removeSurrounding("**"))
                        }
                    }
                    tok.startsWith("*") -> {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(tok.removeSurrounding("*"))
                        }
                    }
                    tok.startsWith("~~") -> {
                        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                            append(tok.removeSurrounding("~~"))
                        }
                    }
                    tok.startsWith("[") -> {
                        val lm = linkRegex.find(tok)
                        if (lm != null) {
                            val label = lm.groupValues[1]
                            val url = lm.groupValues[2]
                            pushStringAnnotation("URL", url)
                            withStyle(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)) {
                                append(label)
                            }
                            pop()
                        } else append(tok)
                    }
                    tok.startsWith("\u0001CODE") -> {
                        val idx = Regex("\\d+").find(tok)?.value?.toInt() ?: 0
                        withStyle(SpanStyle(background = codeBg, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)) {
                            append(codeSegments.getOrElse(idx) { tok })
                        }
                    }
                    else -> append(tok)
                }
                pos = m.range.last + 1
            }
            if (pos < s.length) append(s.substring(pos))
        }
    }
}
