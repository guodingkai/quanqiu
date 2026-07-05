package com.aicompanion.app.net

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** 一次流式响应的事件 */
sealed class StreamEvent {
    /** AI 内容增量 */
    data class Delta(val text: String) : StreamEvent()
    /** 思考过程增量 */
    data class Thinking(val text: String) : StreamEvent()
    /** 本次请求的 token 用量 (出现于流的末尾) */
    data class Usage(val prompt: Long, val completion: Long, val total: Long) : StreamEvent()
    /** 流结束 (正常或异常) */
    data class Error(val message: String) : StreamEvent()
    data object Done : StreamEvent()
}

/**
 * OpenAI 兼容 API 客户端，使用 OkHttp 直接处理 SSE 流。
 * 支持任意兼容 OpenAI 格式的服务 (DeepSeek / 通义千问 / 硅基流动 / Kimi 等)。
 */
class OpenAIClient(
    private val client: OkHttpClient = defaultClient()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false }

    /**
     * 发起一次流式对话请求，返回事件流。
     * 调用方 collect 即可拿到逐 token 的增量。
     */
    fun streamChat(
        apiUrl: String,
        apiKey: String,
        request: ChatRequest
    ): Flow<StreamEvent> = callbackFlow {
        val body = json.encodeToString(ChatRequest.serializer(), request)
            .toRequestBody("application/json".toMediaType())

        val req = Request.Builder()
            .url(apiUrl)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
            .post(body)
            .build()

        val call = client.newCall(req)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                trySend(StreamEvent.Error(e.message ?: "网络请求失败"))
                close()
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { resp ->
                    if (!resp.isSuccessful) {
                        val errBody = resp.body?.string() ?: ""
                        val msg = parseErrorMessage(resp.code, errBody)
                        trySend(StreamEvent.Error(msg))
                        close()
                        return
                    }
                    val reader = BufferedReader(
                        InputStreamReader(resp.body?.byteStream() ?: return, Charsets.UTF_8)
                    )
                    try {
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            if (!isActive) break
                            val tr = line?.trim() ?: continue
                            if (tr.isEmpty() || !tr.startsWith("data:")) continue
                            val data = tr.removePrefix("data:").trim()
                            if (data == "[DONE]") {
                                trySend(StreamEvent.Done)
                                break
                            }
                            try {
                                val chunk = json.decodeFromString(ChatStreamChunk.serializer(), data)
                                chunk.choices.firstOrNull()?.delta?.let { d ->
                                    d.content?.takeIf { it.isNotEmpty() }?.let { trySend(StreamEvent.Delta(it)) }
                                    (d.reasoningContent ?: d.thinking)?.takeIf { it.isNotEmpty() }
                                        ?.let { trySend(StreamEvent.Thinking(it)) }
                                }
                                chunk.usage?.let { u ->
                                    trySend(StreamEvent.Usage(u.promptTokens, u.completionTokens, u.totalTokens))
                                }
                            } catch (_: Exception) { /* 跳过无法解析的行 */ }
                        }
                        trySend(StreamEvent.Done)
                    } catch (e: Exception) {
                        if (!isActive) return
                        trySend(StreamEvent.Error(e.message ?: "读取流失败"))
                    } finally {
                        close()
                    }
                }
            }
        })

        awaitClose { call.cancel() }
    }

    /** 同步测试 API 连接，返回成功与否和耗时(ms) */
    suspend fun testConnection(apiUrl: String, apiKey: String, model: String): TestResult {
        val start = System.currentTimeMillis()
        return try {
            val body = json.encodeToString(
                ChatRequest.serializer(),
                ChatRequest(model, listOf(ChatMessage("user", "Hi")), 0.7f, 5, stream = false)
            ).toRequestBody("application/json".toMediaType())

            val req = Request.Builder()
                .url(apiUrl)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(body)
                .build()

            val resp = suspendCancellableCoroutine<Response> { cont ->
                val call = client.newCall(req)
                cont.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(c: Call, e: IOException) { cont.resumeWithException(e) }
                    override fun onResponse(c: Call, r: Response) { cont.resume(r) }
                })
            }
            resp.use {
                val time = System.currentTimeMillis() - start
                if (it.isSuccessful) TestResult(true, "连接成功！响应时间 ${time}ms", time)
                else {
                    val err = it.body?.string() ?: ""
                    TestResult(false, "失败：${parseErrorMessage(it.code, err)} ($time ms)", time)
                }
            }
        } catch (e: Exception) {
            TestResult(false, "错误：${e.message} (${System.currentTimeMillis() - start} ms)", System.currentTimeMillis() - start)
        }
    }

    data class TestResult(val success: Boolean, val message: String, val timeMs: Long)

    private fun parseErrorMessage(code: Int, body: String): String {
        return try {
            val obj = json.parseToJsonElement(body).let { it.toString() }
            // 简单解析：尝试提取 "message":"..." 字段
            val regex = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"")
            regex.find(obj)?.groupValues?.getOrNull(1) ?: "HTTP $code"
        } catch (_: Exception) {
            "HTTP $code"
        }
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
