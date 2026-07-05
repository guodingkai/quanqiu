package com.aicompanion.app.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aicompanion.app.data.local.MessageEntity
import com.aicompanion.app.ui.theme.LocalAppExtras
import com.aicompanion.app.util.MarkdownBlock
import com.aicompanion.app.util.MarkdownRenderer

/** 消息时间格式化 */
private fun formatTime(ts: Long): String {
    val d = java.util.Date(ts)
    val h = d.hours.toString().padStart(2, '0')
    val m = d.minutes.toString().padStart(2, '0')
    return "$h:$m"
}

@Composable
fun MessageBubble(
    message: MessageEntity,
    companionName: String,
    avatarEmoji: String,
    showTimestamp: Boolean,
    isLast: Boolean,
    onCopy: (String) -> Unit,
    onRegenerate: () -> Unit
) {
    val isUser = message.role == "user"
    val extras = LocalAppExtras.current
    val accent = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val textMuted = extras.textMuted

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape)
                    .background(extras.glassActive),
                contentAlignment = Alignment.Center
            ) { Text(avatarEmoji, fontSize = 16.sp) }
            Spacer(Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            // 元信息 (名字 + 时间)
            if (showTimestamp || !isUser) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    modifier = Modifier.padding(bottom = 4.dp, start = 4.dp, end = 4.dp)
                ) {
                    if (!isUser) {
                        Text(companionName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accent)
                        if (showTimestamp) { Spacer(Modifier.width(6.dp)); Text(formatTime(message.ts), fontSize = 11.sp, color = textMuted) }
                    } else {
                        if (showTimestamp) Text(formatTime(message.ts), fontSize = 11.sp, color = textMuted)
                    }
                }
            }

            // 气泡
            Surface(
                shape = if (isUser) RoundedCornerShape(18.dp, 6.dp, 18.dp, 18.dp)
                        else RoundedCornerShape(6.dp, 18.dp, 18.dp, 18.dp),
                color = if (isUser) extras.bubbleUser else extras.bubbleAI,
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    // 思考过程 (可折叠)
                    message.thinking?.takeIf { it.isNotBlank() }?.let { thinking ->
                        ThinkingBlock(thinking, accent, textMuted)
                        Spacer(Modifier.height(6.dp))
                    }
                    // Markdown 内容
                    if (isUser) {
                        Text(message.content, color = Color.White, fontSize = 15.sp, lineHeight = 22.sp)
                    } else {
                        MarkdownContent(message.content, accent, textMuted, codeBg)
                    }
                }
            }

            // 操作按钮
            if (!isUser) {
                Row(
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ActionChip("复制", Icons.Default.ContentCopy) { onCopy(message.content) }
                    if (isLast) ActionChip("重新生成", Icons.Default.Refresh) { onRegenerate() }
                }
            }
        }
    }
}

@Composable
private fun ActionChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val textMuted = LocalAppExtras.current.textMuted
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(12.dp), tint = textMuted)
        Spacer(Modifier.width(3.dp))
        Text(label, fontSize = 11.sp, color = textMuted)
    }
}

@Composable
private fun ThinkingBlock(text: String, accent: Color, textMuted: Color) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable { expanded = !expanded }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("💭 思考过程", fontSize = 12.sp, color = accent, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(4.dp))
            Text(if (expanded) "▼" else "▶", fontSize = 9.sp, color = textMuted)
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(text, fontSize = 12.sp, color = textMuted, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
fun MarkdownContent(text: String, accent: Color, textMuted: Color, codeBg: Color) {
    val blocks = remember(text) { MarkdownRenderer.parse(text, accent, textMuted, codeBg) }
    Column {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = codeBg,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(
                            block.code,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is MarkdownBlock.Header -> {
                    val size = when (block.level) { 1 -> 18.sp; 2 -> 16.sp; else -> 14.5.sp }
                    Text(
                        block.text,
                        fontSize = size,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 6.dp, bottom = 3.dp)
                    )
                }
                is MarkdownBlock.Quote -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(vertical = 3.dp)
                    ) {
                        Text(block.text, fontSize = 13.sp, color = textMuted, modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 8.dp))
                    }
                }
                is MarkdownBlock.ListItem -> {
                    Row(modifier = Modifier.padding(vertical = 1.dp)) {
                        Text(if (block.ordered) "${block.index}. " else "• ", fontSize = 14.sp, color = accent)
                        Text(block.content, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                is MarkdownBlock.Paragraph -> {
                    Text(
                        block.content,
                        fontSize = 14.5.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is MarkdownBlock.HorizontalRule -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(1.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            .padding(vertical = 4.dp)
                    )
                }
                is MarkdownBlock.Empty -> Spacer(Modifier.height(4.dp))
            }
        }
    }
}

/** 流式输出时的"正在输入"动画 */
@Composable
fun TypingIndicator(avatarEmoji: String) {
    val extras = LocalAppExtras.current
    val transition = rememberInfiniteTransition(label = "typing")
    val offsets = listOf(
        transition.animateFloat(0f, -10f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "o1"),
        transition.animateFloat(0f, -10f, infiniteRepeatable(tween(600, 200), RepeatMode.Reverse), label = "o2"),
        transition.animateFloat(0f, -10f, infiniteRepeatable(tween(600, 400), RepeatMode.Reverse), label = "o3")
    )

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(extras.glassActive),
            contentAlignment = Alignment.Center
        ) { Text(avatarEmoji, fontSize = 16.sp) }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(6.dp, 18.dp, 18.dp, 18.dp),
            color = extras.bubbleAI
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                offsets.forEach { anim ->
                    Box(
                        modifier = Modifier.size(9.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

/** 把文本复制到系统剪贴板 */
fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("AI Companion", text))
}
