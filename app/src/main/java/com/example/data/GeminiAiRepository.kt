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
import com.google.firebase.ai.type.inlineData
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MEDIA_TIMEOUT_MS = 90_000L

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

internal fun buildLatestUserPrompt(
    latestUserMessage: String,
    giftReceived: GiftItem?,
    hasAttachment: Boolean = false,
): String =
    buildString {
        append(
            latestUserMessage.ifBlank {
                when {
                    hasAttachment -> "Посмотри на вложение и отреагируй естественно."
                    giftReceived != null -> "Пользователь отправил тебе подарок."
                    else -> "Пользователь написал тебе."
                }
            }
        )
        giftReceived?.let {
            append("\n\nПользователь только что отправил тебе подарок: ")
            append("${it.emoji} ${it.name}. Отреагируй на этот подарок лично и естественно.")
            if (it.comment.isNotBlank()) append(" Комментарий к подарку: ${it.comment}")
        }
    }

internal fun buildLatestUserContent(
    latestUserMessage: String,
    giftReceived: GiftItem?,
    mediaAttachment: AiMediaAttachment?,
): Content = content("user") {
    text(buildLatestUserPrompt(latestUserMessage, giftReceived, mediaAttachment != null))
    mediaAttachment?.let { inlineData(it.bytes, it.mimeType) }
}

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
        giftReceived: GiftItem? = null,
        mediaAttachment: AiMediaAttachment? = null,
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
                    val giftContext = if (msg.isOut) {
                        "[Пользователь отправил тебе подарок: ${msg.gift.emoji} ${msg.gift.name}]"
                    } else {
                        "[Ты отправил пользователю подарок: ${msg.gift.emoji} ${msg.gift.name}]"
                    }
                    "$giftContext ${msg.text}"
                } else {
                    msg.text
                }.ifBlank { "..." }
                val mediaContext = when {
                    msg.mediaMimeType?.startsWith("video/") == true -> "[Пользователь отправил видео]"
                    msg.mediaMimeType?.startsWith("image/") == true -> "[Пользователь отправил фото]"
                    else -> ""
                }
                content(role) { text(listOf(mediaContext, bodyText).filter { it.isNotBlank() }.joinToString(" ")) }
            }

        val primary = buildModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, systemPrompt)
        val fallback = buildModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, systemPrompt)
        val latestContent = buildLatestUserContent(latestUserMessage, giftReceived, mediaAttachment)
        val primaryTimeout = if (mediaAttachment == null) PRIMARY_TIMEOUT_MS else MEDIA_TIMEOUT_MS
        val fallbackTimeout = if (mediaAttachment == null) FALLBACK_TIMEOUT_MS else MEDIA_TIMEOUT_MS

        return try {
            withTimeout(primaryTimeout) {
                executeStream(primary, PRIMARY_MODEL_NAME, historyContents, latestContent, onChunk)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeout}ms; falling back", e)
            withTimeout(fallbackTimeout) {
                executeStream(fallback, FALLBACK_MODEL_NAME, historyContents, latestContent, onChunk)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
            withTimeout(fallbackTimeout) {
                executeStream(fallback, FALLBACK_MODEL_NAME, historyContents, latestContent, onChunk)
            }
        }
    }

    private suspend fun executeStream(
        model: GenerativeModel,
        modelName: String,
        history: List<Content>,
        latestUserContent: Content,
        onChunk: (partialText: String, modelName: String) -> Unit,
    ): AiStreamResult {
        val chatSession = model.startChat(history = history)
        val buffer = StringBuilder()
        chatSession.sendMessageStream(latestUserContent).collect { chunk ->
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
