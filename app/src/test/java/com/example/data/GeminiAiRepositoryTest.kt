package com.example.data

import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiAiRepositoryTest {

    @Test
    fun `latest prompt tells Gemini which gift the user sent`() {
        val prompt = buildLatestUserPrompt(
            latestUserMessage = "",
            giftReceived = GiftItem(
                id = "gift-1",
                emoji = "🎁",
                name = "Сюрприз",
                comment = "Для тебя",
            ),
        )

        assertTrue(prompt.contains("Пользователь только что отправил тебе подарок"))
        assertTrue(prompt.contains("🎁 Сюрприз"))
        assertTrue(prompt.contains("Для тебя"))
        assertTrue(!prompt.contains("Посмотри на вложение"))
    }

    @Test
    fun `blank media prompt asks Gemini to inspect the attachment`() {
        val prompt = buildLatestUserPrompt("", null, hasAttachment = true)

        assertTrue(prompt.contains("Посмотри на вложение"))
    }

    @Test
    fun `latest prompt uses caption without inventing gift context`() {
        val prompt = buildLatestUserPrompt("Что на фото?", null)

        assertTrue(prompt.contains("Что на фото?"))
        assertTrue(!prompt.contains("подарок"))
    }
}
