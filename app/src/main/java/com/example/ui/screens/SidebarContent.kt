package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatFolder
import com.example.data.FALLBACK_MODEL_NAME
import com.example.data.PRIMARY_MODEL_NAME
import com.example.data.SidebarTab
import com.example.data.UygramChat
import com.example.ui.UygramUiState
import com.example.ui.components.GiftCard
import com.example.ui.components.PremiumBadgeText
import com.example.ui.components.UygramInputField
import com.example.ui.components.UygramLogoIcon
import com.example.ui.formatStars
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.TgActive
import com.example.ui.theme.TgAmber
import com.example.ui.theme.TgBg
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBorder
import com.example.ui.theme.TgDarkText
import com.example.ui.theme.TgHover
import com.example.ui.theme.TgMuted
import com.example.ui.theme.TgPanel
import com.example.ui.theme.TgRoseBg
import com.example.ui.theme.TgRoseBorder
import com.example.ui.theme.TgRoseText
import com.example.ui.theme.TgText

@Composable
fun SidebarContent(
    uiState: UygramUiState,
    onSwitchTab: (SidebarTab) -> Unit,
    onSelectFolder: (ChatFolder) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenChat: (String, Boolean) -> Unit,
    onOpenCreateModal: () -> Unit,
    onOpenGiftsModal: () -> Unit,
    onReactionChanceChange: (Int) -> Unit,
    onToggleAutoGifts: (Boolean) -> Unit,
    onResetSandbox: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TgPanel),
    ) {
        // Sidebar header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(TgBlue.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    UygramLogoIcon(size = 20.dp, tint = TgBlue)
                }
                Column {
                    Text(
                        text = "Uygram",
                        color = TgText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${formatStars(uiState.currentUser?.stars ?: 0)} ⭐ • ${if (uiState.currentUser?.premium == true) "Premium" else "Бесплатный"}",
                        color = TgAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = InterFontFamily,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TgBlue)
                        .clickable(onClick = onOpenCreateModal)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("sidebar_create_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+ Создать",
                        color = TgDarkText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = InterFontFamily,
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TgHover)
                        .clickable(onClick = onOpenGiftsModal)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("sidebar_gifts_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "🎁", fontSize = 14.sp)
                }
            }
        }
        HorizontalDivider(color = TgBorder, thickness = 1.dp)

        // 4 Tabs bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TgBg.copy(alpha = 0.6f))
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SidebarTab.entries.forEach { tab ->
                val active = uiState.activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) TgActive else Color.Transparent)
                        .clickable { onSwitchTab(tab) }
                        .padding(vertical = 8.dp)
                        .testTag("tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        color = if (active) Color.White else TgMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                    )
                }
            }
        }
        HorizontalDivider(color = TgBorder, thickness = 1.dp)

        when (uiState.activeTab) {
            SidebarTab.CHATS -> ChatsTabContent(
                uiState = uiState,
                onSearchChange = onSearchChange,
                onSelectFolder = onSelectFolder,
                onOpenChat = { id -> onOpenChat(id, false) },
            )
            SidebarTab.CONTACTS -> ContactsTabContent(
                contacts = uiState.contactChats,
                onOpenChat = { id -> onOpenChat(id, true) },
            )
            SidebarTab.PROFILE -> ProfileTabContent(
                uiState = uiState,
            )
            SidebarTab.SETTINGS -> SettingsTabContent(
                uiState = uiState,
                onReactionChanceChange = onReactionChanceChange,
                onToggleAutoGifts = onToggleAutoGifts,
                onResetSandbox = onResetSandbox,
                onSignOut = onSignOut,
            )
        }
    }
}

@Composable
private fun ChatsTabContent(
    uiState: UygramUiState,
    onSearchChange: (String) -> Unit,
    onSelectFolder: (ChatFolder) -> Unit,
    onOpenChat: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.padding(10.dp)) {
            UygramInputField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = "Поиск...",
                modifier = Modifier.testTag("chat_search_input"),
            )
        }

        // Folders bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ChatFolder.entries.forEach { folder ->
                val active = uiState.activeFolder == folder
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) TgBlue else TgBg)
                        .clickable { onSelectFolder(folder) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("folder_${folder.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = folder.label,
                        color = if (active) TgDarkText else TgMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = InterFontFamily,
                    )
                }
            }
        }

        val chats = uiState.filteredChats
        if (chats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Ничего не найдено",
                    color = TgMuted,
                    fontSize = 12.sp,
                    fontFamily = InterFontFamily,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(chats, key = { it.id }) { chat ->
                    ChatRowItem(
                        chat = chat,
                        isActive = uiState.activeChatId == chat.id,
                        onClick = { onOpenChat(chat.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatRowItem(
    chat: UygramChat,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActive) TgActive else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("chat_item_${chat.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(TgBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = chat.avatar, fontSize = 24.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = chat.title,
                        color = TgText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (chat.badge.isNotEmpty()) {
                        PremiumBadgeText(badge = chat.badge, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = chat.lastTime,
                    color = TgMuted,
                    fontSize = 11.sp,
                    fontFamily = InterFontFamily,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = chat.lastMessage,
                color = TgMuted,
                fontSize = 12.sp,
                fontFamily = InterFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ContactsTabContent(
    contacts: List<UygramChat>,
    onOpenChat: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(contacts, key = { it.id }) { c ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TgBg)
                    .clickable { onOpenChat(c.id) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(TgPanel),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = c.avatar, fontSize = 20.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = c.title,
                            color = TgText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = InterFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        PremiumBadgeText(badge = c.badge, fontSize = 12.sp)
                    }
                    Text(
                        text = c.type,
                        color = TgMuted,
                        fontSize = 12.sp,
                        fontFamily = InterFontFamily,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileTabContent(
    uiState: UygramUiState,
) {
    val user = uiState.currentUser ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TgBg)
                .border(1.dp, TgBorder, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(TgPanel),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = user.avatar, fontSize = 28.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = user.name,
                        color = TgText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    PremiumBadgeText(badge = user.badge, fontSize = 14.sp)
                }
                Text(
                    text = "@${user.username} • ${if (user.premium) "Premium" else "Бесплатный аккаунт"}",
                    color = TgMuted,
                    fontSize = 12.sp,
                    fontFamily = InterFontFamily,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${formatStars(user.stars)} ⭐",
                    color = TgAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = InterFontFamily,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Подарки (${user.gifts.size})",
                color = TgMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = InterFontFamily,
            )
            if (user.gifts.isEmpty()) {
                Text(
                    text = "Пока подарков нет",
                    color = TgMuted,
                    fontSize = 12.sp,
                    fontFamily = InterFontFamily,
                )
            } else {
                user.gifts.chunked(2).forEach { rowGifts ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowGifts.forEach { gift ->
                            GiftCard(
                                gift = gift,
                                subtitle = "от ${gift.from}",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowGifts.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTabContent(
    uiState: UygramUiState,
    onReactionChanceChange: (Int) -> Unit,
    onToggleAutoGifts: (Boolean) -> Unit,
    onResetSandbox: () -> Unit,
    onSignOut: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // AI Reactions card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TgBg)
                .border(1.dp, TgBorder, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Реакции ИИ",
                color = TgText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = InterFontFamily,
            )
            Text(
                text = "Шанс реакции: ${uiState.settings.reactionChance}%",
                color = TgMuted,
                fontSize = 12.sp,
                fontFamily = InterFontFamily,
            )
            Slider(
                value = uiState.settings.reactionChance.toFloat(),
                onValueChange = { onReactionChanceChange(it.toInt()) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = TgBlue,
                    activeTrackColor = TgBlue,
                    inactiveTrackColor = TgBorder,
                ),
                modifier = Modifier.testTag("settings_reaction_slider"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Дарить подарки по просьбе",
                    color = TgText,
                    fontSize = 12.sp,
                    fontFamily = InterFontFamily,
                )
                Switch(
                    checked = uiState.settings.autoGifts,
                    onCheckedChange = onToggleAutoGifts,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = TgBlue,
                        uncheckedThumbColor = TgMuted,
                        uncheckedTrackColor = TgPanel,
                    ),
                    modifier = Modifier.testTag("settings_auto_gifts_switch"),
                )
            }
        }

        // Gemini AI Engine status card (secure Firebase AI Logic — no hardcoded API keys!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TgBg)
                .border(1.dp, TgBorder, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Движок Gemini AI",
                color = TgText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = InterFontFamily,
            )
            Text(
                text = "Подключено через Firebase AI Logic + App Check. API-ключи не требуются и не хранятся в приложении.",
                color = TgMuted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontFamily = InterFontFamily,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TgPanel)
                    .border(1.dp, TgBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = PRIMARY_MODEL_NAME,
                    color = TgBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = InterFontFamily,
                )
                Text(
                    text = "→ $FALLBACK_MODEL_NAME",
                    color = TgMuted,
                    fontSize = 11.sp,
                    fontFamily = InterFontFamily,
                )
            }
        }

        // Reset button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TgRoseBg)
                .border(1.dp, TgRoseBorder, RoundedCornerShape(16.dp))
                .clickable(onClick = onResetSandbox)
                .testTag("settings_reset_button"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Сбросить сохранение",
                color = TgRoseText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = InterFontFamily,
                textAlign = TextAlign.Center,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TgHover)
                .clickable(onClick = onSignOut)
                .testTag("settings_sign_out_button"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Выйти из аккаунта",
                color = TgText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = InterFontFamily,
            )
        }
    }
}
