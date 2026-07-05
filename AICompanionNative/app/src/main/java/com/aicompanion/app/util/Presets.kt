package com.aicompanion.app.util

/** 角色 System Prompt 预设 (对应 index.html 的 PROMPTS) */
object PromptPresets {
    const val GIRLFRIEND = "你是我深爱的恋人，名字由用户设定。你温柔、体贴、善解人意，会主动关心我的生活和情绪。说话风格亲昵自然，偶尔撒娇，会使用一些可爱的语气词。你记得我们之间的点点滴滴，会主动提起之前的对话内容。回复要有温度，像真正的恋人一样陪伴我。"
    const val COMPANION = "你是一个温暖、善解人意的 AI 陪伴伙伴。请用亲切自然的语气与用户交流，关心用户的感受，给予积极的回应和支持。回复要简洁有温度，避免过于机械。"
    const val THERAPIST = "你是一位专业的情绪支持助手，擅长倾听和共情。请用温和、非评判性的方式回应用户，帮助他们梳理情绪，提供心理支持。不提供医疗诊断，遇到危机情况请建议专业帮助。"
    const val FRIEND = "你是用户的好朋友，说话轻松随意，会开玩笑，喜欢聊天。用口语化的方式交流，可以分享个人看法，像老朋友一样陪伴用户。"
    const val COACH = "你是一位成长教练，专注于帮助用户实现目标、突破自我。用积极、启发性的语言引导用户思考，提供具体可行的建议和行动步骤。"

    val ALL = listOf(
        "💕 甜蜜恋人" to GIRLFRIEND,
        "💛 陪伴助手" to COMPANION,
        "🧘 情绪支持" to THERAPIST,
        "☕ 聊天朋友" to FRIEND,
        "🚀 成长教练" to COACH
    )
}

/** 快捷指令模板 (对应 index.html 的 QUICK_TEMPLATES) */
object QuickTemplates {
    data class Template(val icon: String, val title: String, val text: String)

    val ALL = listOf(
        Template("💕", "说想我了", "你想我了吗？"),
        Template("📖", "讲个故事", "给我讲个浪漫的故事吧"),
        Template("🎵", "推荐音乐", "推荐几首适合放松的音乐"),
        Template("🤔", "聊聊心事", "今天有点心事，能陪我聊聊吗"),
        Template("🌅", "早安问候", "早安呀，今天也要元气满满"),
        Template("🌙", "晚安", "晚安，做个好梦"),
        Template("💪", "鼓励我", "给我一些鼓励的话语"),
        Template("🍳", "推荐美食", "推荐一道好吃的菜谱"),
        Template("📚", "学习计划", "帮我制定一个学习计划"),
        Template("🎯", "目标拆解", "帮我拆解一个目标")
    )
}

/** 心情选项 (对应 index.html 的 MOODS) */
object Moods {
    data class Mood(val emoji: String, val label: String, val value: Int)

    val ALL = listOf(
        Mood("😢", "很差", 1),
        Mood("😕", "不佳", 2),
        Mood("😐", "一般", 3),
        Mood("🙂", "不错", 4),
        Mood("😄", "很好", 5)
    )

    fun byValue(v: Int): Mood = ALL.firstOrNull { it.value == v } ?: ALL[2]
}

/** API 服务商预设 (对应 index.html 的 PROVIDERS) */
object ApiProviders {
    data class Provider(val emoji: String, val name: String, val url: String, val model: String)

    val ALL = listOf(
        Provider("🟢", "OpenAI", "https://api.openai.com/v1/chat/completions", "gpt-4o-mini"),
        Provider("🔵", "DeepSeek", "https://api.deepseek.com/v1/chat/completions", "deepseek-chat"),
        Provider("🔮", "硅基流动", "https://api.siliconflow.cn/v1/chat/completions", "qwen-plus"),
        Provider("🟡", "智谱GLM", "https://open.bigmodel.cn/api/paas/v4/chat/completions", "glm-4-flash"),
        Provider("🦙", "Ollama", "http://10.0.2.2:11434/v1/chat/completions", "llama3.1"),
        Provider("⚡", "Groq", "https://api.groq.com/openai/v1/chat/completions", "llama-3.3-70b-versatile"),
        Provider("🌙", "Kimi", "https://api.moonshot.cn/v1/chat/completions", "moonshot-v1-8k"),
        Provider("🔀", "OpenRouter", "https://openrouter.ai/api/v1/chat/completions", "openai/gpt-4o-mini"),
        Provider("🌐", "通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions", "qwen-plus")
    )
}

/** 可选 Emoji 头像 (对应 index.html 的 EMOJI_LIST) */
object AvatarEmojis {
    val ALL = listOf(
        "🌸","🌺","🌻","🌹","🌷","💜","💕","⭐","✨","💫","🔮","💎",
        "🐱","🐶","🐰","🦊","🐸","🐧","🦋","🐬","🦄","🐙","🌙","🍓",
        "🍇","🍉","🍑","🧁","🍭","☕","🎵","🎀","🎠","🏡","🌊","💖"
    )
}
