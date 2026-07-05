package com.aicompanion.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aicompanion.app.data.local.ConversationEntity
import com.aicompanion.app.ui.theme.LocalAppExtras

@Composable
fun ConversationDrawer(
    conversations: List<ConversationEntity>,
    currentId: String?,
    companionName: String,
    avatarEmoji: String,
    onSelect: (String) -> Unit,
    onNew: () -> Unit,
    onDelete: (String) -> Unit,
    onPin: (String, Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenToolbox: () -> Unit
) {
    val extras = LocalAppExtras.current
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.background,
        drawerContentColor = MaterialTheme.colorScheme.onBackground
    ) {
        // 头部
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) { Text("💬", fontSize = 21.sp) }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(companionName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("AI Companion", fontSize = 12.sp, color = extras.textMuted)
            }
        }

        // 操作按钮
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onNew,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp)); Text("新对话", fontSize = 13.sp)
            }
            OutlinedButton(onClick = onOpenToolbox, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp)); Text("工具箱", fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        // 对话列表
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            if (conversations.isEmpty()) {
                item {
                    Text(
                        "还没有对话\n点击「新对话」开始",
                        fontSize = 12.sp, color = extras.textMuted,
                        modifier = Modifier.padding(24.dp), lineHeight = 20.sp
                    )
                }
            } else {
                val pinned = conversations.filter { it.pinned }
                val others = conversations.filter { !it.pinned }
                if (pinned.isNotEmpty()) {
                    item { SectionLabel("📌 置顶") }
                    items(pinned) { c ->
                        ConversationItem(c, currentId, avatarEmoji, onSelect, onDelete, onPin)
                    }
                }
                if (others.isNotEmpty()) {
                    item { SectionLabel("对话") }
                    items(others) { c ->
                        ConversationItem(c, currentId, avatarEmoji, onSelect, onDelete, onPin)
                    }
                }
            }
        }

        // 底部设置按钮
        Surface(
            color = extras.glass,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSettings)
        ) {
            Row(
                modifier = Modifier.padding(14.dp).navigationBarsPadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = extras.textMuted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("设置", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = LocalAppExtras.current.textMuted,
        modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun ConversationItem(
    conv: ConversationEntity,
    currentId: String?,
    avatarEmoji: String,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit,
    onPin: (String, Boolean) -> Unit
) {
    val extras = LocalAppExtras.current
    val isActive = conv.id == currentId
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) extras.glassActive else androidx.compose.ui.graphics.Color.Transparent)
            .clickable { onSelect(conv.id) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(extras.glassActive),
            contentAlignment = Alignment.Center
        ) { Text(avatarEmoji, fontSize = 19.sp) }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(conv.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                java.text.SimpleDateFormat("MM/dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(conv.updatedAt)),
                fontSize = 12.sp, color = extras.textMuted
            )
        }
        IconButton(onClick = { onPin(conv.id, !conv.pinned) }, modifier = Modifier.size(28.dp)) {
            Icon(
                if (conv.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = "置顶",
                tint = if (conv.pinned) MaterialTheme.colorScheme.primary else extras.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
        IconButton(onClick = { onDelete(conv.id) }, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "删除", tint = extras.textMuted, modifier = Modifier.size(16.dp))
        }
    }
}
