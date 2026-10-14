package com.example.diabetescare.data.repo

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

/** One chat turn in the OpenAI-compatible shape: role is "system", "user" or "assistant". */
@Serializable
data class ChatMessage(val role: String, val content: String)

/** The assistant couldn't answer; the message is ready to show. */
class AssistantException(message: String) : Exception(message)

/**
 * Talks to any OpenAI-compatible `/chat/completions` endpoint (Groq by default; also Gemini's
 * OpenAI endpoint, OpenRouter, Hugging Face), the same way the sumath web project's `chat.py`
 * does. Picking a provider is three values in local.properties: `chat.baseUrl`, `chat.model`
 * and `chat.apiKey`. Nothing is stored: the chat lives in the screen's memory.
 */
class AssistantRepository(
    private val baseUrl: String,
    private val model: String,
    private val apiKey: String,
) {
    val isConfigured: Boolean get() = apiKey.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank()

    /** Sends the conversation (system prompt first) and returns the reply text. */
    suspend fun reply(messages: List<ChatMessage>): String = withContext(Dispatchers.IO) {
        if (!isConfigured) throw AssistantException("The assistant isn’t set up in this version of the app.")
        val conn = URL(baseUrl.trimEnd('/') + "/chat/completions").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.doOutput = true
            conn.setRequestProperty("Authorization", "Bearer $apiKey")
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(json.encodeToString(ChatRequest.serializer(), ChatRequest(model, messages)).toByteArray()) }
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                Log.w(TAG, "Chat request failed: HTTP $code")
                throw AssistantException(messageForStatus(code))
            }
            parseReply(conn.inputStream.bufferedReader().use { it.readText() })
        } catch (e: SocketTimeoutException) {
            throw AssistantException("The assistant took too long to answer. Please try again.")
        } catch (e: IOException) {
            Log.w(TAG, "Chat request failed", e)
            throw AssistantException("No internet connection. Check your connection and try again.")
        } finally {
            conn.disconnect()
        }
    }

    @Serializable
    private data class ChatRequest(
        val model: String,
        val messages: List<ChatMessage>,
        val temperature: Double = 0.3,
        // Reasoning models (e.g. gpt-oss) spend part of this on hidden reasoning, so leave room for the answer.
        @SerialName("max_tokens") val maxTokens: Int = 1024,
    )

    @Serializable
    private data class ChatResponse(val choices: List<Choice> = emptyList())

    @Serializable
    private data class Choice(val message: Reply? = null, @SerialName("finish_reason") val finishReason: String? = null)

    @Serializable
    private data class Reply(val content: String? = null)

    companion object {
        private const val TAG = "Assistant"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 45_000

        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        /** The reply text from a `/chat/completions` response body. */
        internal fun parseReply(body: String): String {
            val choice = try {
                json.decodeFromString(ChatResponse.serializer(), body).choices.firstOrNull()
            } catch (e: Exception) {
                throw AssistantException("The assistant sent an answer the app couldn’t read. Please try again.")
            }
            val text = choice?.message?.content?.trim()
            return when {
                !text.isNullOrEmpty() -> text
                choice?.finishReason == "length" -> throw AssistantException("The answer got cut off. Try a shorter or narrower question.")
                else -> throw AssistantException("The assistant didn’t answer. Please try again.")
            }
        }

        internal fun messageForStatus(code: Int): String = when (code) {
            401, 403 -> "The assistant’s access key was refused, so it can’t answer right now."
            404 -> "The assistant’s service or model wasn’t found, so it can’t answer right now."
            429 -> "The assistant is busy. Try again in a minute."
            else -> "The assistant couldn’t answer (error $code). Please try again."
        }
    }
}
