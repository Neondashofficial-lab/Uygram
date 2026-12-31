package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatFolder
import com.example.data.CreateEntityType
import com.example.data.EmailVerificationRequiredException
import com.example.data.FirebaseAccountProfile
import com.example.data.FirebaseAccountRepository
import com.example.data.firebaseAuthErrorMessage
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

private const val TAG = "UygramViewModel"

data class UygramUiState(
    val currentUser: UygramUser? = null,
    val authUid: String? = null,
    val authLoading: Boolean = true,
    val authBusy: Boolean = false,
    val authMessage: String? = null,
    val authNeedsProfileSetup: Boolean = false,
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
    private val accountRepository = FirebaseAccountRepository()
    private val aiRepository = GeminiAiRepository()

    private val _uiState = MutableStateFlow(UygramUiState())
    val uiState: StateFlow<UygramUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                accountRepository.currentProfile()?.let { openAccount(it) }
            } catch (e: com.example.data.ProfileSetupRequiredException) {
                _uiState.update {
                    it.copy(authNeedsProfileSetup = true, authMessage = e.message)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to restore Firebase account", e)
                _uiState.update { it.copy(authMessage = authErrorMessage(e)) }
            }
            _uiState.update { it.copy(authLoading = false) }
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
        val authUid = s.authUid ?: return
        if (s.currentUser == null) return
        storage.save(
            authUid,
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

    fun registerWithEmail(
        email: String,
        password: String,
        name: String,
        username: String,
        avatar: String,
        badge: String,
    ) = runAuthRequest {
        accountRepository.registerWithEmail(email, password, name, username, avatar, badge)
    }

    fun signInWithEmail(email: String, password: String) = runAuthRequest {
        openAccount(accountRepository.signInWithEmail(email, password))
    }

    fun signInWithGoogle(
        idToken: String,
        name: String,
        username: String,
        avatar: String,
        badge: String,
    ) = runAuthRequest {
        openAccount(accountRepository.signInWithGoogle(idToken, name, username, avatar, badge))
    }

    fun completeEmailProfile(name: String, username: String, avatar: String, badge: String) = runAuthRequest {
        openAccount(accountRepository.completeEmailProfile(name, username, avatar, badge))
    }

    fun sendPasswordReset(email: String) = runAuthRequest {
        accountRepository.sendPasswordReset(email)
        _uiState.update { it.copy(authBusy = false, authMessage = "Ссылка для сброса пароля отправлена на почту.") }
    }

    fun setAuthMessage(message: String) {
        _uiState.update { it.copy(authMessage = message) }
    }

    private fun runAuthRequest(action: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authMessage = null) }
            try {
                action()
            } catch (e: EmailVerificationRequiredException) {
                _uiState.update { it.copy(authBusy = false, authMessage = e.message) }
            } catch (e: com.example.data.ProfileSetupRequiredException) {
                _uiState.update {
                    it.copy(authBusy = false, authNeedsProfileSetup = true, authMessage = e.message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase account operation failed", e)
                _uiState.update { it.copy(authBusy = false, authMessage = authErrorMessage(e)) }
            }
        }
    }

    private suspend fun openAccount(profile: FirebaseAccountProfile) {
        val persisted = storage.load(profile.uid)
        val user = (persisted?.currentUser ?: UygramUser(
            name = profile.name,
            username = profile.username,
            avatar = profile.avatar,
            badge = profile.badge,
            premium = false,
            stars = 0,
        )).copy(
            name = profile.name,
            username = profile.username,
            avatar = profile.avatar,
            badge = profile.badge,
            premium = false,
        )
        val (seededChats, seededMessages) = ensureSeedData(
            persisted?.chats.orEmpty(),
            persisted?.messages.orEmpty(),
        )
        _uiState.value = UygramUiState(
            currentUser = user,
            authUid = profile.uid,
            authLoading = false,
            authBusy = false,
            authNeedsProfileSetup = false,
            activeChatId = persisted?.activeChatId?.takeIf(seededChats::containsKey) ?: "ai_nova",
            chats = seededChats,
            messages = seededMessages,
            settings = persisted?.settings ?: UygramSettings(),
        )
        persistCurrentState()
    }

    fun signOut() {
        accountRepository.signOut()
        _uiState.value = UygramUiState(authLoading = false)
    }

    private fun authErrorMessage(error: Exception): String = when (error) {
        is com.google.firebase.firestore.FirebaseFirestoreException -> {
            if (error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                "Доступ к базе Firebase запрещён. Проверьте, что правила Firestore опубликованы."
            } else {
                error.localizedMessage ?: "Не удалось связаться с Firebase."
            }
        }
        else -> firebaseAuthErrorMessage(error)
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
        if (user.stars < giftTemplate.price) {
            showToast("⭐", "Недостаточно звёзд для этого подарка.")
            return
        }
        val giftObj = GiftItem(
            id = "${giftTemplate.id}_${System.currentTimeMillis()}",
            emoji = giftTemplate.emoji,
            name = giftTemplate.name,
            price = giftTemplate.price,
            from = user.name,
            comment = "Отправлено в чате",
        )
        val updatedUser = user.copy(
            stars = user.stars - giftTemplate.price,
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
            last.gift?.let { "🎁 ${it.name}" }.orEmpty()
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
        val state = _uiState.value
        val uid = state.authUid ?: return
        storage.clear(uid)
        val (seededChats, seededMessages) = ensureSeedData(emptyMap(), emptyMap())
        _uiState.value = state.copy(
            activeChatId = "ai_nova",
            chats = seededChats,
            messages = seededMessages,
            settings = UygramSettings(),
        )
        persistCurrentState()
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
            r.text.ifBlank { r.gift?.name.orEmpty() }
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
                val preview = if (last.gift != null) "🎁 ${last.gift.name}" else last.text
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

    private fun scheduleAiResponse(chatId: String, userMsg: UygramMessage) {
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
            val wantsGift = _uiState.value.settings.autoGifts && (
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
                val result = aiRepository.streamReply(
                    chat = chat,
                    recentHistory = historyBeforeLatest,
                    latestUserMessage = userMsg.text,
                    giftSent = giftObj,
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
