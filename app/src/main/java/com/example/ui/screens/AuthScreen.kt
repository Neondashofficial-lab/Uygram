package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UygramConstants
import com.example.ui.components.PremiumBadgeText
import com.example.ui.components.UygramInputField
import com.example.ui.components.UygramLogoIcon
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.TgBg
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBorder
import com.example.ui.theme.TgDarkText
import com.example.ui.theme.TgMuted
import com.example.ui.theme.TgPanel
import com.example.ui.theme.TgText

@Composable
fun AuthScreen(
    onRegister: (name: String, username: String, avatar: String, badge: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var selectedAvatar by remember { mutableStateOf(UygramConstants.AVATARS.first()) }
    var selectedBadge by remember { mutableStateOf(UygramConstants.BADGES.first()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TgBg)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 448.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(TgPanel)
                .border(1.dp, TgBorder, RoundedCornerShape(24.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(TgBlue.copy(alpha = 0.2f))
                        .border(1.dp, TgBlue.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    UygramLogoIcon(size = 24.dp, tint = TgBlue)
                }
                Column {
                    Text(
                        text = "Uygram",
                        color = TgText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = InterFontFamily,
                    )
                    Text(
                        text = "Свой сервер • Бесплатный Premium • 5 000 ⭐",
                        color = TgMuted,
                        fontSize = 12.sp,
                        fontFamily = InterFontFamily,
                    )
                }
            }

            // Inner form card matching HTML layout
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(TgPanel)
                    .border(1.dp, TgBorder, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Создать в Uygram",
                    color = TgText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = InterFontFamily,
                )

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "Имя",
                        color = TgMuted,
                        fontSize = 12.sp,
                        fontFamily = InterFontFamily,
                    )
                    UygramInputField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "Как тебя зовут",
                        modifier = Modifier.testTag("auth_name_input"),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "@username",
                        color = TgMuted,
                        fontSize = 12.sp,
                        fontFamily = InterFontFamily,
                    )
                    UygramInputField(
                        value = username,
                        onValueChange = { username = it },
                        placeholder = "alex_sandbox",
                        modifier = Modifier.testTag("auth_username_input"),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Аватар",
                        color = TgMuted,
                        fontSize = 12.sp,
                        fontFamily = InterFontFamily,
                    )
                    EmojiPickerGrid(
                        items = UygramConstants.AVATARS,
                        selected = selectedAvatar,
                        onSelect = { selectedAvatar = it },
                        isBadge = false,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Значок статуса",
                        color = TgMuted,
                        fontSize = 12.sp,
                        fontFamily = InterFontFamily,
                    )
                    EmojiPickerGrid(
                        items = UygramConstants.BADGES,
                        selected = selectedBadge,
                        onSelect = { selectedBadge = it },
                        isBadge = true,
                    )
                }
            }

            Button(
                onClick = { onRegister(name, username, selectedAvatar, selectedBadge) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TgBlue,
                    contentColor = TgDarkText,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("auth_submit_button"),
            ) {
                Text(
                    text = "Создать аккаунт и войти",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = InterFontFamily,
                )
            }
        }
    }
}

@Composable
private fun EmojiPickerGrid(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    isBadge: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(6).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { item ->
                    val isSelected = item == selected
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.06f else 1f,
                        animationSpec = spring(),
                        label = "picker_scale",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .scale(scale)
                            .minimumInteractiveComponentSize()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) TgBlue.copy(alpha = 0.3f) else TgBg)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.dp, TgBlue, RoundedCornerShape(12.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onSelect(item) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isBadge) {
                            PremiumBadgeText(badge = item, fontSize = 16.sp)
                        } else {
                            Text(text = item, fontSize = 20.sp)
                        }
                    }
                }
                repeat(6 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
