package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GiftItem(
    val id: String,
    val emoji: String,
    val name: String,
    val price: Int = 0,
    val from: String = "",
    val comment: String = "",
)

@JsonClass(generateAdapter = true)
data class UygramUser(
    val name: String,
    val username: String,
    val avatar: String,
    val badge: String,
    val premium: Boolean = true,
    val stars: Int = 5000,
    val gifts: List<GiftItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class UygramChat(
    val id: String,
    val type: String,
    val folder: String,
    val title: String,
    val avatar: String,
    val badge: String = "",
    val lastMessage: String = "",
    val lastTime: String = "",
    val pinned: String = "",
    val prompt: String = "",
)

@JsonClass(generateAdapter = true)
data class UygramMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val text: String = "",
    val replyText: String = "",
    val gift: GiftItem? = null,
    val time: String = "",
    val isOut: Boolean = false,
    val reactions: Map<String, Int> = emptyMap(),
    val isError: Boolean = false,
    val isStreaming: Boolean = false,
    val mediaPath: String? = null,
    val mediaMimeType: String? = null,
)

data class AiMediaAttachment(
    val mimeType: String,
    val bytes: ByteArray,
)

@JsonClass(generateAdapter = true)
data class UygramSettings(
    val reactionChance: Int = 45,
    val autoGifts: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class UygramPersistedState(
    val currentUser: UygramUser? = null,
    val activeChatId: String = "ai_nova",
    val chats: Map<String, UygramChat> = emptyMap(),
    val messages: Map<String, List<UygramMessage>> = emptyMap(),
    val settings: UygramSettings = UygramSettings(),
)

enum class SidebarTab(val label: String) {
    CHATS("Чаты"),
    CONTACTS("Люди"),
    PROFILE("Профиль"),
    SETTINGS("Опции"),
}

enum class ChatFolder(val id: String, val label: String) {
    ALL("all", "Все"),
    AI("ai", "ИИ"),
    BOTS("bots", "Боты"),
    GROUPS("groups", "Группы"),
    CHANNELS("channels", "Ленты"),
}

enum class CreateEntityType(val id: String, val label: String, val folder: String) {
    AI("ai", "ИИ", "ai"),
    GROUP("group", "Группа", "groups"),
    CHANNEL("channel", "Лента", "channels"),
    BOT("bot", "Бот", "bots"),
}

data class ToastMessage(
    val icon: String,
    val text: String,
    val id: Long = System.currentTimeMillis(),
)
