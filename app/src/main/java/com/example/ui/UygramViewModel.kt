package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatFolder
import com.example.data.CreateEntityType
import com.example.data.AiMediaAttachment
import com.example.data.GeminiAiRepository
import com.example.data.GiftItem
import com.example.data.SidebarTab
import com.example.data.ToastMessage
import com.example.data.UygramChat
import com.example.data.UygramConstants
import com.example.data.UygramMessage
import com.example.data.UygramPersistedState
import com.example.data.UygramSettings
import com.example.data.UygramStorage
import com.example.data.UygramUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

private const val TAG = "UygramViewModel"

data class UygramUiState(
    val currentUser: UygramUser? = null,
    val activeChatId: String = "ai_nova",
    val activeTab: SidebarTab = SidebarTab.CHATS,
    val activeFolder: ChatFolder = ChatFolder.ALL,
    val searchQuery: String = "",
    val chats: Map<String, UygramChat> = emptyMap(),
    val messages: Map<String, List<UygramMessage>> = emptyMap(),
    val settings: UygramSettings = UygramSettings(),
    val replyTo: UygramMessage? = null,
    val showStickersBar: Boolean = false,
    val showCreateModal: Boolean = false,
    val showGiftsModal: Boolean = false,
    val isCompactChatOpen: Boolean = false,
    val chatStatusById: Map<String, String> = emptyMap(),
    val toast: ToastMessage? = null,
) {
    val activeChat: UygramChat? get() = chats[activeChatId]
    val activeMessages: List<UygramMessage> get() = messages[activeChatId].orEmpty()
    val isRegistered: Boolean get() = currentUser != null

    val filteredChats: List<UygramChat>
        get() {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            return chats.values.filter { c ->
                val matchFolder = activeFolder == ChatFolder.ALL ||
                    c.id == "saved" ||
                    c.folder == activeFolder.id
                val matchQuery = q.isEmpty() ||
                    c.title.lowercase(Locale.getDefault()).contains(q) ||
                    c.lastMessage.lowercase(Locale.getDefault()).contains(q)
                matchFolder && matchQuery
            }
        }

    val contactChats: List<UygramChat>
        get() = chats.values.filter { it.id != "saved" }
}

fun formatStars(value: Int): String {
    val formatter = NumberFormat.getIntegerInstance(Locale.forLanguageTag("ru-RU"))
    return formatter.format(value)
}

private fun nowTimeString(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

class UygramViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = UygramStorage(application)
    private val aiRepository = GeminiAiRepository()

    private val _uiState = MutableStateFlow(UygramUiState())
    val uiState: StateFlow<UygramUiState> = _uiState.asStateFlow()

    init {
        val loaded = storage.load()
        if (loaded?.currentUser != null) {
            val (seededChats, seededMessages) = ensureSeedData(loaded.chats, loaded.messages)
            val resolvedActive = if (seededChats.containsKey(loaded.activeChatId)) {
                loaded.activeChatId
            } else {
                "ai_nova"
            }
            _uiState.value = UygramUiState(
                currentUser = loaded.currentUser,
                activeChatId = resolvedActive,
                chats = seededChats,
                messages = seededMessages,
                settings = loaded.settings,
            )
        }
    }

    private fun ensureSeedData(
        existingChats: Map<String, UygramChat>,
        existingMessages: Map<String, List<UygramMessage>>,
    ): Pair<Map<String, UygramChat>, Map<String, List<UygramMessage>>> {
        val chats = existingChats.toMutableMap()
        val messages = existingMessages.toMutableMap()
        UygramConstants.SEED_CHATS.forEach { seed ->
            if (!chats.containsKey(seed.id)) {
                chats[seed.id] = seed
            }
            if (!messages.containsKey(seed.id)) {
                messages[seed.id] = listOf(
                    UygramMessage(
                        id = "init_${seed.id}",
                        senderId = seed.id,
                        senderName = seed.title,
                        text = seed.lastMessage,
                        time = seed.lastTime,
                        isOut = false,
                    )
                )
            }
        }
        return chats to messages
    }

    private fun persistCurrentState() {
        val s = _uiState.value
        if (s.currentUser == null) return
        storage.save(
            UygramPersistedState(
                currentUser = s.currentUser,
                activeChatId = s.activeChatId,
                chats = s.chats,
                messages = s.messages,
                settings = s.settings,
            )
        )
    }

    private fun showToast(icon: String, text: String) {
        val msg = ToastMessage(icon = icon, text = text, id = System.nanoTime())
        _uiState.update { it.copy(toast = msg) }
        viewModelScope.launch {
            delay(2600)
            _uiState.update { current ->
                if (current.toast?.id == msg.id) current.copy(toast = null) else current
            }
        }
    }

    fun registerUser(rawName: String, rawUsername: String, avatar: String, badge: String) {
        val name = rawName.trim().ifEmpty { "Player_${Random.nextInt(100, 1000)}" }
        val sanitizedUsername = rawUsername.trim().replace(Regex("[^a-zA-Z0-9_]"), "")
        val username = sanitizedUsername.ifEmpty { "player_${Random.nextInt(1000, 10000)}" }
        val user = UygramUser(
            name = name,
            username = username,
            avatar = avatar.ifBlank { UygramConstants.AVATARS.first() },
            badge = badge.ifBlank { UygramConstants.BADGES.first() },
            premium = true,
            stars = 5000,
            gifts = listOf(
                GiftItem(
                    id = "bear_init",
                    emoji = "🧸",
                    name = "Плюшевый Мишка",
                    from = "Сервер",
                )
            ),
        )
        val (seededChats, seededMessages) = ensureSeedData(emptyMap(), emptyMap())
        _uiState.value = UygramUiState(
            currentUser = user,
            activeChatId = "ai_nova",
            chats = seededChats,
            messages = seededMessages,
            settings = UygramSettings(),
        )
        persistCurrentState()
        showToast("✨", "Добро пожаловать, $name! +5 000 ⭐")
    }

    fun switchTab(tab: SidebarTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setFolder(folder: ChatFolder) {
        _uiState.update { it.copy(activeFolder = folder) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openChat(chatId: String, switchToChatsTab: Boolean = false) {
        _uiState.update { current ->
            val (chats, messages) = if (current.chats.containsKey(chatId)) {
                current.chats to current.messages
            } else {
                ensureSeedData(current.chats, current.messages)
            }
            if (!chats.containsKey(chatId)) return@update current
            current.copy(
                chats = chats,
                messages = messages,
                activeChatId = chatId,
                activeTab = if (switchToChatsTab) SidebarTab.CHATS else current.activeTab,
                isCompactChatOpen = true,
                replyTo = null,
                showStickersBar = false,
            )
        }
        persistCurrentState()
    }

    fun closeChatMobile() {
        _uiState.update { it.copy(isCompactChatOpen = false, showStickersBar = false) }
    }

    fun setShowCreateModal(show: Boolean) {
        _uiState.update { it.copy(showCreateModal = show) }
    }

    fun setShowGiftsModal(show: Boolean) {
        _uiState.update { it.copy(showGiftsModal = show) }
    }

    fun toggleStickersBar() {
        _uiState.update { it.copy(showStickersBar = !it.showStickersBar) }
    }

    fun setReplyTo(message: UygramMessage?) {
        _uiState.update { it.copy(replyTo = message) }
    }

    fun createEntity(type: CreateEntityType, rawTitle: String, rawAvatar: String, rawPrompt: String) {
        val title = rawTitle.trim()
        if (title.isEmpty()) return
        val avatar = rawAvatar.trim().ifEmpty { "✨" }
        val prompt = rawPrompt.trim()
        val id = "${type.id}_${System.currentTimeMillis()}"
        val time = nowTimeString()

        val newChat = UygramChat(
            id = id,
            type = type.id,
            folder = type.folder,
            title = title,
            avatar = avatar,
            badge = "✦",
            lastMessage = prompt.ifEmpty { "Создано в песочнице" },
            lastTime = time,
            pinned = "",
            prompt = prompt,
        )
        val initMsg = UygramMessage(
            id = "init_$id",
            senderId = id,
            senderName = title,
            text = "Привет! Я $title. Добро пожаловать в Uygram.",
            time = time,
            isOut = false,
        )
        _uiState.update { current ->
            current.copy(
                chats = current.chats + (id to newChat),
                messages = current.messages + (id to listOf(initMsg)),
                activeChatId = id,
                isCompactChatOpen = true,
                showCreateModal = false,
                activeTab = SidebarTab.CHATS,
            )
        }
        persistCurrentState()
        showToast("✨", "Создано в Uygram: $title")
    }

    fun sendGift(giftTemplate: GiftItem) {
        val state = _uiState.value
        val user = state.currentUser ?: return
        val chatId = state.activeChatId
        val chat = state.chats[chatId]
        val newBalanceBase = if (user.stars < giftTemplate.price) user.stars + 5000 else user.stars
        val giftObj = GiftItem(
            id = "${giftTemplate.id}_${System.currentTimeMillis()}",
            emoji = giftTemplate.emoji,
            name = giftTemplate.name,
            price = giftTemplate.price,
            from = user.name,
            comment = "Отправлено в чате",
        )
        val updatedUser = user.copy(
            stars = newBalanceBase - giftTemplate.price,
            gifts = listOf(giftObj) + user.gifts,
        )
        val msg = UygramMessage(
            id = "g_${System.currentTimeMillis()}",
            senderId = "me",
            senderName = user.name,
            text = "Отправил подарок для ${chat?.title ?: "чата"}",
            gift = giftObj,
            time = nowTimeString(),
            isOut = true,
        )
        appendMessage(chatId, msg) { current ->
            current.copy(currentUser = updatedUser, showGiftsModal = false)
        }
        persistCurrentState()
        showToast("🎁", "Отправлен ${giftTemplate.name}")
        if (chatId != "saved") {
            scheduleAiResponse(chatId, msg, giftReceived = giftObj)
        }
    }

    fun addFreeStars() {
        _uiState.update { current ->
            val user = current.currentUser ?: return@update current
            current.copy(currentUser = user.copy(stars = user.stars + 5000))
        }
        persistCurrentState()
        showToast("⭐", "+5 000 звёзд начислено")
    }

    fun toggleReaction(messageId: String, emoji: String) {
        _uiState.update { current ->
            val chatId = current.activeChatId
            val list = current.messages[chatId].orEmpty()
            val updatedList = list.map { m ->
                if (m.id == messageId) {
                    val rx = m.reactions.toMutableMap()
                    rx[emoji] = (rx[emoji] ?: 0) + 1
                    m.copy(reactions = rx)
                } else {
                    m
                }
            }
            current.copy(messages = current.messages + (chatId to updatedList))
        }
        persistCurrentState()
    }

    fun pinLastMessage() {
        val state = _uiState.value
        val chatId = state.activeChatId
        val last = state.messages[chatId]?.lastOrNull() ?: return
        val chat = state.chats[chatId] ?: return
        val pinnedText = last.text.ifBlank {
            last.gift?.let { "🎁 ${it.name}" }
                ?: last.mediaMimeType?.let { if (it.startsWith("video/")) "🎥 Видео" else "📷 Фото" }
                .orEmpty()
        }
        if (pinnedText.isBlank()) return
        _uiState.update { current ->
            current.copy(chats = current.chats + (chatId to chat.copy(pinned = pinnedText)))
        }
        persistCurrentState()
        showToast("📌", "Сообщение закреплено")
    }

    fun clearPinned() {
        _uiState.update { current ->
            val chatId = current.activeChatId
            val chat = current.chats[chatId] ?: return@update current
            current.copy(chats = current.chats + (chatId to chat.copy(pinned = "")))
        }
        persistCurrentState()
    }

    fun updateReactionChance(value: Int) {
        _uiState.update { it.copy(settings = it.settings.copy(reactionChance = value.coerceIn(0, 100))) }
        persistCurrentState()
    }

    fun toggleAutoGifts(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(autoGifts = enabled)) }
        persistCurrentState()
    }

    fun resetSandbox() {
        storage.clear()
        _uiState.value = UygramUiState()
    }

    fun sendSticker(emoji: String) {
        _uiState.update { it.copy(showStickersBar = false) }
        sendMessage(emoji)
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        val state = _uiState.value
        val chatId = state.activeChatId
        val user = state.currentUser ?: return
        if (text.isEmpty() || !state.chats.containsKey(chatId)) return

        val replyText = state.replyTo?.let { r ->
            r.text.ifBlank {
                r.gift?.name
                    ?: r.mediaMimeType?.let { if (it.startsWith("video/")) "Видео" else "Фото" }
                    .orEmpty()
            }
        }.orEmpty()

        val msg = UygramMessage(
            id = "msg_${System.currentTimeMillis()}",
            senderId = "me",
            senderName = user.name,
            text = text,
            replyText = replyText,
            time = nowTimeString(),
            isOut = true,
        )
        appendMessage(chatId, msg) { current ->
            current.copy(replyTo = null, showStickersBar = false)
        }
        persistCurrentState()

        if (chatId != "saved") {
            scheduleAiResponse(chatId, msg)
        }
    }

    fun sendMedia(rawText: String, uri: Uri) {
        val state = _uiState.value
        val chatId = state.activeChatId
        val user = state.currentUser ?: return
        if (!state.chats.containsKey(chatId)) return
        val replyText = state.replyTo?.let { r ->
            r.text.ifBlank {
                r.gift?.name
                    ?: r.mediaMimeType?.let { if (it.startsWith("video/")) "Видео" else "Фото" }
                    .orEmpty()
            }
        }.orEmpty()

        viewModelScope.launch {
            try {
                val storedMedia = withContext(Dispatchers.IO) { storage.importMedia(uri) }
                val currentState = _uiState.value
                val currentUser = currentState.currentUser
                if (currentUser == null || !currentState.chats.containsKey(chatId)) {
                    storage.deleteMedia(storedMedia.path)
                    return@launch
                }
                val message = UygramMessage(
                    id = "media_${System.currentTimeMillis()}",
                    senderId = "me",
                    senderName = currentUser.name,
                    text = rawText.trim(),
                    replyText = replyText,
                    time = nowTimeString(),
                    isOut = true,
                    mediaPath = storedMedia.path,
                    mediaMimeType = storedMedia.mimeType,
                )
                appendMessage(chatId, message) { current ->
                    current.copy(replyTo = null, showStickersBar = false)
                }
                persistCurrentState()
                if (chatId != "saved") {
                    scheduleAiResponse(chatId, message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send media in chat $chatId", e)
                showToast("⚠️", e.localizedMessage ?: "Не удалось прикрепить файл.")
            }
        }
    }

    private fun appendMessage(
        chatId: String,
        message: UygramMessage,
        extraTransform: (UygramUiState) -> UygramUiState = { it },
    ) {
        _uiState.update { current ->
            val list = current.messages[chatId].orEmpty() + message
            val chat = current.chats[chatId]
            val updatedChats = if (chat != null) {
                val preview = when {
                    message.gift != null -> "🎁 ${message.gift.name}"
                    message.mediaMimeType?.startsWith("video/") == true -> "🎥 Видео"
                    message.mediaMimeType?.startsWith("image/") == true -> "📷 Фото"
                    else -> message.text
                }
                current.chats + (chatId to chat.copy(lastMessage = preview, lastTime = message.time))
            } else {
                current.chats
            }
            extraTransform(
                current.copy(
                    chats = updatedChats,
                    messages = current.messages + (chatId to list),
                )
            )
        }
    }

    private fun updateMessage(chatId: String, messageId: String, transform: (UygramMessage) -> UygramMessage) {
        _uiState.update { current ->
            val list = current.messages[chatId].orEmpty()
            val updatedList = list.map { if (it.id == messageId) transform(it) else it }
            val last = updatedList.lastOrNull()
            val chat = current.chats[chatId]
            val updatedChats = if (chat != null && last != null && last.id == messageId && !last.isError) {
                val preview = when {
                    last.gift != null -> "🎁 ${last.gift.name}"
                    last.mediaMimeType?.startsWith("video/") == true -> "🎥 Видео"
                    last.mediaMimeType?.startsWith("image/") == true -> "📷 Фото"
                    else -> last.text
                }
                current.chats + (chatId to chat.copy(lastMessage = preview, lastTime = last.time))
            } else {
                current.chats
            }
            current.copy(
                chats = updatedChats,
                messages = current.messages + (chatId to updatedList),
            )
        }
    }

    private fun scheduleAiResponse(
        chatId: String,
        userMsg: UygramMessage,
        giftReceived: GiftItem? = null,
    ) {
        val snapshot = _uiState.value
        val chat = snapshot.chats[chatId] ?: return

        // Random reaction on user's message based on settings slider
        val chance = snapshot.settings.reactionChance
        if (Random.nextInt(100) < chance) {
            val emoji = UygramConstants.REACTIONS.random()
            _uiState.update { current ->
                val list = current.messages[chatId].orEmpty().map { m ->
                    if (m.id == userMsg.id) {
                        val rx = m.reactions.toMutableMap()
                        rx[emoji] = (rx[emoji] ?: 0) + 1
                        m.copy(reactions = rx)
                    } else {
                        m
                    }
                }
                current.copy(messages = current.messages + (chatId to list))
            }
        }

        _uiState.update { current ->
            current.copy(chatStatusById = current.chatStatusById + (chatId to "печатает..."))
        }

        viewModelScope.launch {
            val lower = userMsg.text.lowercase(Locale.getDefault())
            val wantsGift = giftReceived == null &&
                userMsg.mediaPath == null &&
                _uiState.value.settings.autoGifts && (
                lower.contains("подар") ||
                    lower.contains("мишк") ||
                    lower.contains("скинь") ||
                    lower.contains("хочу")
                )

            var giftObj: GiftItem? = null
            if (wantsGift) {
                val g = UygramConstants.GIFTS.random()
                giftObj = GiftItem(
                    id = "${g.id}_${System.currentTimeMillis()}",
                    emoji = g.emoji,
                    name = g.name,
                    price = g.price,
                    from = chat.title,
                    comment = "Подарок из чата",
                )
                _uiState.update { current ->
                    val user = current.currentUser ?: return@update current
                    current.copy(currentUser = user.copy(gifts = listOf(giftObj) + user.gifts))
                }
            }

            val historyBeforeLatest = _uiState.value.messages[chatId]
                .orEmpty()
                .dropLastWhile { it.id == userMsg.id }
            val placeholderId = "ai_${System.currentTimeMillis()}"
            var placeholderAdded = false

            try {
                val mediaAttachment = userMsg.mediaPath?.let { path ->
                    withContext(Dispatchers.IO) {
                        AiMediaAttachment(
                            mimeType = userMsg.mediaMimeType
                                ?: throw IllegalStateException("Не удалось определить формат вложения."),
                            bytes = storage.readMedia(path),
                        )
                    }
                }
                val result = aiRepository.streamReply(
                    chat = chat,
                    recentHistory = historyBeforeLatest,
                    latestUserMessage = userMsg.text,
                    giftSent = giftObj,
                    giftReceived = giftReceived,
                    mediaAttachment = mediaAttachment,
                ) { partialText, _ ->
                    if (!placeholderAdded) {
                        placeholderAdded = true
                        appendMessage(
                            chatId,
                            UygramMessage(
                                id = placeholderId,
                                senderId = chat.id,
                                senderName = chat.title,
                                text = partialText,
                                gift = giftObj,
                                time = nowTimeString(),
                                isOut = false,
                                isStreaming = true,
                            )
                        )
                    } else {
                        updateMessage(chatId, placeholderId) {
                            it.copy(text = partialText, isStreaming = true)
                        }
                    }
                }

                if (!placeholderAdded) {
                    appendMessage(
                        chatId,
                        UygramMessage(
                            id = placeholderId,
                            senderId = chat.id,
                            senderName = chat.title,
                            text = result.text,
                            gift = giftObj,
                            time = nowTimeString(),
                            isOut = false,
                            isStreaming = false,
                        )
                    )
                } else {
                    updateMessage(chatId, placeholderId) {
                        it.copy(text = result.text, isStreaming = false)
                    }
                }

                _uiState.update { current ->
                    current.copy(
                        chatStatusById = current.chatStatusById + (chatId to "в сети • AI (${result.modelName})")
                    )
                }
                persistCurrentState()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI reply timed out for chat $chatId", e)
                surfaceAiError(chatId, chat, placeholderId, placeholderAdded, giftObj, "Превышено время ожидания ответа от Gemini. Попробуйте ещё раз.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI reply failed for chat $chatId", e)
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Ошибка обращения к Gemini AI."
                surfaceAiError(chatId, chat, placeholderId, placeholderAdded, giftObj, "Ошибка Gemini AI: $msg")
            }
        }
    }

    private fun surfaceAiError(
        chatId: String,
        chat: UygramChat,
        placeholderId: String,
        placeholderAdded: Boolean,
        giftObj: GiftItem?,
        errorText: String,
    ) {
        if (placeholderAdded) {
            updateMessage(chatId, placeholderId) {
                it.copy(text = errorText, isStreaming = false, isError = true)
            }
        } else {
            appendMessage(
                chatId,
                UygramMessage(
                    id = placeholderId,
                    senderId = chat.id,
                    senderName = chat.title,
                    text = errorText,
                    gift = giftObj,
                    time = nowTimeString(),
                    isOut = false,
                    isError = true,
                )
            )
        }
        _uiState.update { current ->
            current.copy(chatStatusById = current.chatStatusById + (chatId to "ошибка AI"))
        }
        showToast("⚠️", errorText)
        persistCurrentState()
    }
}
