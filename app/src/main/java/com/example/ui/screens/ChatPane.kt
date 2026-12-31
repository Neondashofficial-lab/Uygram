package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.UygramConstants
import com.example.data.UygramMessage
import com.example.ui.UygramUiState
import com.example.ui.components.GiftCard
import com.example.ui.components.PremiumBadgeText
import com.example.ui.components.UygramInputField
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.TgBg
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBorder
import com.example.ui.theme.TgDarkText
import com.example.ui.theme.TgHover
import com.example.ui.theme.TgIn
import com.example.ui.theme.TgMuted
import com.example.ui.theme.TgOut
import com.example.ui.theme.TgPanel
import com.example.ui.theme.TgReplyAccent
import com.example.ui.theme.TgRoseBg
import com.example.ui.theme.TgRoseBorder
import com.example.ui.theme.TgRoseText
import com.example.ui.theme.TgText

@Composable
fun ChatPane(
    uiState: UygramUiState,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenGiftsModal: () -> Unit,
    onPinLastMessage: () -> Unit,
    onClearPinned: () -> Unit,
    onToggleReaction: (messageId: String, emoji: String) -> Unit,
    onSetReply: (UygramMessage?) -> Unit,
    onToggleStickersBar: () -> Unit,
    onSendSticker: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onSendMedia: (String, Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chat = uiState.activeChat
    val messages = uiState.activeMessages
    val listState = rememberLazyListState()
    var inputText by remember(uiState.activeChatId) { mutableStateOf("") }
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let {
            onSendMedia(inputText, it)
            inputText = ""
        }
    }

    val statusText = chat?.let {
        uiState.chatStatusById[it.id] ?: if (it.type == "saved") "личное хранилище" else "в сети"
    } ?: "в сети"

    LaunchedEffect(uiState.activeChatId, messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TgBg),
    ) {
        // Chat header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(TgPanel)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад к чатам",
                            tint = TgText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(TgBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = chat?.avatar ?: "🤖", fontSize = 20.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = chat?.title ?: "Выберите чат",
                            color = TgText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = InterFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (!chat?.badge.isNullOrEmpty()) {
                            PremiumBadgeText(badge = chat?.badge.orEmpty(), fontSize = 12.sp)
                        }
                    }
                    Text(
                        text = statusText,
                        color = if (statusText == "печатает...") TgBlue else TgMuted,
                        fontSize = 11.sp,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TgHover)
                        .clickable(onClick = onOpenGiftsModal)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("chat_gift_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "🎁 Подарить",
                        color = TgText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = InterFontFamily,
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TgHover)
                        .clickable(onClick = onPinLastMessage)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("chat_pin_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "📌", fontSize = 13.sp)
                }
            }
        }
        HorizontalDivider(color = TgBorder, thickness = 1.dp)

        // Pinned bar
        AnimatedVisibility(visible = !chat?.pinned.isNullOrBlank()) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TgPanel.copy(alpha = 0.85f))
                        .padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "📌 ${chat?.pinned.orEmpty()}",
                        color = TgText,
                        fontSize = 12.sp,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onClearPinned) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Открепить",
                            tint = TgMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                HorizontalDivider(color = TgBorder, thickness = 1.dp)
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages, key = { it.id }) { message ->
                MessageBubbleRow(
                    message = message,
                    onDoubleTap = { onToggleReaction(message.id, "❤️") },
                    onToggleReaction = { emoji -> onToggleReaction(message.id, emoji) },
                    onReply = { onSetReply(message) },
                )
            }
        }

        // Reply bar
        AnimatedVisibility(visible = uiState.replyTo != null) {
            Column {
                HorizontalDivider(color = TgBorder, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TgPanel)
                        .padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val replyPreview = uiState.replyTo?.let {
                        it.text.ifBlank { it.gift?.name.orEmpty() }
                    }.orEmpty()
                    Text(
                        text = "↩️ $replyPreview",
                        color = TgMuted,
                        fontSize = 12.sp,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onSetReply(null) }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Отменить ответ",
                            tint = TgMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // Stickers bar
        AnimatedVisibility(visible = uiState.showStickersBar) {
            Column {
                HorizontalDivider(color = TgBorder, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TgPanel)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UygramConstants.STICKERS.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSendSticker(emoji) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = emoji, fontSize = 24.sp)
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = TgBorder, thickness = 1.dp)

        // Input form
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TgPanel)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TgHover)
                    .clickable(onClick = onToggleStickersBar)
                    .testTag("chat_stickers_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "😊", fontSize = 18.sp)
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TgHover)
                    .clickable {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                    .testTag("chat_media_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "📎", fontSize = 18.sp)
            }

            UygramInputField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = "Написать сообщение...",
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input"),
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TgBlue)
                    .clickable {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 11.dp)
                    .testTag("chat_send_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "➤",
                    color = TgDarkText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageBubbleRow(
    message: UygramMessage,
    onDoubleTap: () -> Unit,
    onToggleReaction: (String) -> Unit,
    onReply: () -> Unit,
) {
    val bubbleColor = when {
        message.isError -> TgRoseBg
        message.isOut -> TgOut
        else -> TgIn
    }
    val textColor = when {
        message.isError -> TgRoseText
        message.isOut -> Color.White
        else -> TgText
    }
    val bubbleShape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isOut) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .shadow(2.dp, bubbleShape)
                .clip(bubbleShape)
                .background(bubbleColor)
                .then(
                    if (message.isError) Modifier.border(1.dp, TgRoseBorder, bubbleShape)
                    else Modifier
                )
                .pointerInput(message.id) {
                    detectTapGestures(onDoubleTap = { onDoubleTap() })
                }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (message.replyText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .border(width = 0.dp, color = Color.Transparent)
                        .padding(bottom = 2.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(16.dp)
                                .background(TgBlue),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = message.replyText,
                            color = TgReplyAccent,
                            fontSize = 11.sp,
                            fontFamily = InterFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (message.gift != null) {
                GiftCard(
                    gift = message.gift,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                )
            }

            if (message.mediaPath != null && message.mediaMimeType != null) {
                MediaAttachmentPreview(
                    path = message.mediaPath,
                    mimeType = message.mediaMimeType,
                )
            }

            if (message.text.isNotBlank()) {
                Text(
                    text = message.text + if (message.isStreaming) " ▌" else "",
                    color = textColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontFamily = InterFontFamily,
                )
            }

            Row(
                modifier = Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onReply),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "↩️", fontSize = 11.sp)
                }
                Text(
                    text = message.time,
                    color = TgMuted,
                    fontSize = 10.sp,
                    fontFamily = InterFontFamily,
                )
            }

            if (message.reactions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    message.reactions.forEach { (emoji, count) ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(TgPanel.copy(alpha = 0.9f))
                                .border(1.dp, TgBorder, CircleShape)
                                .clickable { onToggleReaction(emoji) }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$emoji $count",
                                color = TgText,
                                fontSize = 12.sp,
                                fontFamily = InterFontFamily,
                            )
                        }
                    }

                    @Composable
                    private fun MediaAttachmentPreview(path: String, mimeType: String) {
                        val bitmap by produceState<Bitmap?>(initialValue = null, path, mimeType) {
                            value = withContext(Dispatchers.IO) { decodeMediaPreview(path, mimeType) }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp, max = 220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TgPanel),
                            contentAlignment = Alignment.Center,
                        ) {
                            bitmap?.let {
                                Image(
                                    bitmap = it.asImageBitmap(),
                                    contentDescription = if (mimeType.startsWith("video/")) "Видео" else "Фото",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } ?: Text(
                                text = if (mimeType.startsWith("video/")) "🎥 Видео" else "📷 Фото",
                                color = TgMuted,
                                fontSize = 14.sp,
                            )

                            if (mimeType.startsWith("video/")) {
                                Text(
                                    text = "▶",
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    private fun decodeMediaPreview(path: String, mimeType: String): Bitmap? {
                        if (!mimeType.startsWith("video/")) return BitmapFactory.decodeFile(path)

                        val retriever = MediaMetadataRetriever()
                        return try {
                            retriever.setDataSource(path)
                            retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        } finally {
                            retriever.release()
                        }
                    }
                }
            }
        }
    }
}
