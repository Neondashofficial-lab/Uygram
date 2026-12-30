package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiStreamResult(
    val text: String,
    val modelName: String,
)

class GeminiAiRepository {

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(systemPrompt)
        },
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun streamReply(
        chat: UygramChat,
        recentHistory: List<UygramMessage>,
        latestUserMessage: String,
        giftSent: GiftItem?,
        onChunk: (partialText: String, modelName: String) -> Unit,
    ): AiStreamResult {
        val personaPrompt = chat.prompt.ifBlank { "Общайся живо и кратко на русском." }
        val giftInstruction = if (giftSent != null) {
            " Ты только что отправил пользователю подарок: ${giftSent.emoji} ${giftSent.name}. Подтверди это в ответе."
        } else {
            ""
        }
        val systemPrompt = "Ты ${chat.title} (${chat.type}). $personaPrompt$giftInstruction"

        val historyContents: List<Content> = recentHistory
            .filter { !it.isError && !it.isStreaming }
            .takeLast(8)
            .map { msg ->
                val role = if (msg.isOut) "user" else "model"
                val bodyText = if (msg.gift != null) {
                    "[Подарок: ${msg.gift.name}] ${msg.text}"
                } else {
                    msg.text
                }.ifBlank { "..." }
                content(role) { text(bodyText) }
            }

        val primary = buildModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, systemPrompt)
        val fallback = buildModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, systemPrompt)

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                executeStream(primary, PRIMARY_MODEL_NAME, historyContents, latestUserMessage, onChunk)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                executeStream(fallback, FALLBACK_MODEL_NAME, historyContents, latestUserMessage, onChunk)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                executeStream(fallback, FALLBACK_MODEL_NAME, historyContents, latestUserMessage, onChunk)
            }
        }
    }

    private suspend fun executeStream(
        model: GenerativeModel,
        modelName: String,
        history: List<Content>,
        latestUserMessage: String,
        onChunk: (partialText: String, modelName: String) -> Unit,
    ): AiStreamResult {
        val chatSession = model.startChat(history = history)
        val buffer = StringBuilder()
        chatSession.sendMessageStream(latestUserMessage).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onChunk(buffer.toString(), modelName)
            }
        }
        val finalText = buffer.toString().trim()
        if (finalText.isBlank()) {
            throw IllegalStateException("Модель вернула пустой ответ.")
        }
        return AiStreamResult(text = finalText, modelName = modelName)
    }
}
