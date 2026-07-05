package com.aicompanion.app.ui.toolbox

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aicompanion.app.data.local.MoodEntity
import com.aicompanion.app.data.repo.AppRepository
import com.aicompanion.app.ui.theme.LocalAppExtras
import com.aicompanion.app.util.Moods
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolboxScreen(
    repo: AppRepository,
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("🫁 呼吸", "😊 心情", "📊 统计")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🧰 工具箱") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                tabs.forEachIndexed { i, t ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t, fontSize = 13.sp) })
                }
            }
            when (tab) {
                0 -> BreathingTab()
                1 -> MoodTab(repo)
                2 -> StatsTab(repo)
            }
        }
    }
}

// ===== 呼吸练习 =====
private data class BreathPhase(val label: String, val durationSec: Int, val scaleTarget: Float) {
    companion object {
        val INHALE = BreathPhase("吸气", 4, 1.6f)
        val HOLD = BreathPhase("屏息", 7, 1.6f)
        val EXHALE = BreathPhase("呼气", 8, 1.0f)
    }
}

@Composable
private fun BreathingTab() {
    var mode by remember { mutableStateOf("478") }
    var running by remember { mutableStateOf(false) }
    var phaseIdx by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(0) }
    var cycle by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val phases: List<BreathPhase> = when (mode) {
        "478" -> listOf(BreathPhase.INHALE.copy(durationSec = 4), BreathPhase.HOLD.copy(durationSec = 7), BreathPhase.EXHALE.copy(durationSec = 8))
        "box" -> listOf(BreathPhase.INHALE.copy(durationSec = 4), BreathPhase.HOLD.copy(durationSec = 4), BreathPhase.EXHALE.copy(durationSec = 4), BreathPhase.HOLD.copy(durationSec = 4))
        else -> listOf(BreathPhase.INHALE.copy(durationSec = 4), BreathPhase.EXHALE.copy(durationSec = 6))
    }
    val current: BreathPhase = if (phaseIdx in phases.indices) phases[phaseIdx] else phases[0]
    val scale by animateFloatAsState(targetValue = current.scaleTarget, animationSpec = tween(current.durationSec * 1000), label = "breath")

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier.size(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .scale(if (running) scale else 1f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (running) current.label else "准备开始", color = androidx.compose.ui.graphics.Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    if (running && countdown > 0) Text("$countdown", color = androidx.compose.ui.graphics.Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (running) "${modeLabel(mode)} · 第 ${cycle + 1} 轮" else modeLabel(mode),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("478" to "4-7-8 助眠", "box" to "箱式 4-4-4-4", "calm" to "舒缓 4-6").forEach { (m, label) ->
                FilterChip(selected = mode == m, onClick = { mode = m; running = false }, label = { Text(label, fontSize = 12.sp) })
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    if (!running) {
                        running = true; phaseIdx = 0; cycle = 0
                        scope.launch {
                            while (running) {
                                val p = phases[phaseIdx % phases.size]
                                for (c in p.durationSec downTo 1) {
                                    if (!running) break
                                    countdown = c
                                    delay(1000)
                                }
                                if (!running) break
                                phaseIdx++
                                if (phaseIdx % phases.size == 0) cycle++
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) { Text("开始") }
            OutlinedButton(onClick = { running = false }, shape = RoundedCornerShape(12.dp)) { Text("停止") }
        }
    }
}

private fun modeLabel(mode: String) = when (mode) {
    "478" -> "4-7-8 呼吸法：吸气4秒，屏息7秒，呼气8秒"
    "box" -> "箱式呼吸：4-4-4-4"
    else -> "舒缓呼吸：吸气4秒，呼气6秒"
}

// ===== 心情记录 =====
@Composable
private fun MoodTab(repo: AppRepository) {
    val moods by repo.observeMoods().collectAsState(initial = emptyList())
    var selected by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("今天心情如何？", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Moods.ALL.forEach { m ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected == m.value) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .clickable { selected = m.value }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(m.emoji, fontSize = 26.sp)
                    Text(m.label, fontSize = 10.sp, color = LocalAppExtras.current.textMuted)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = note, onValueChange = { note = it },
            label = { Text("心情笔记（可选）") },
            modifier = Modifier.fillMaxWidth(), minLines = 2
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                if (selected > 0) {
                    scope.launch {
                        repo.addMood(selected, note.trim())
                        note = ""; selected = 0
                    }
                }
            },
            enabled = selected > 0,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) { Text("记录心情") }
        Spacer(Modifier.height(20.dp))
        Text("历史记录", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        LazyColumn {
            items(moods) { m ->
                val mood = Moods.byValue(m.value)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(mood.emoji, fontSize = 20.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(m.note.ifEmpty { mood.label }, fontSize = 12.5.sp, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        java.text.SimpleDateFormat("MM/dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(m.ts)),
                        fontSize = 11.sp, color = LocalAppExtras.current.textMuted
                    )
                }
                HorizontalDivider()
            }
        }
    }
}

// ===== 统计 =====
@Composable
private fun StatsTab(repo: AppRepository) {
    val conversations by repo.observeConversations().collectAsState(initial = emptyList())
    val moods by repo.observeMoods().collectAsState(initial = emptyList())
    val extras = LocalAppExtras.current

    val totalConv = conversations.size
    val totalTokens = conversations.sumOf { it.totalTokens }
    val avgMood = if (moods.isNotEmpty()) moods.map { it.value }.average().toFloat() else 0f

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("对话总数", totalConv.toString(), Modifier.weight(1f))
            StatCard("Token 总量", if (totalTokens > 1000) "${"%.1f".format(totalTokens / 1000f)}k" else totalTokens.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("置顶对话", conversations.count { it.pinned }.toString(), Modifier.weight(1f))
            StatCard("平均心情", if (moods.isNotEmpty()) "%.1f".format(avgMood) else "-", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        StatCard("心情记录数", moods.size.toString(), Modifier.fillMaxWidth())
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = LocalAppExtras.current.glass,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, fontSize = 12.sp, color = LocalAppExtras.current.textMuted)
        }
    }
}
