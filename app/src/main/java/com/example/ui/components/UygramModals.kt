package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CreateEntityType
import com.example.data.GiftItem
import com.example.data.UygramConstants
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.TgActive
import com.example.ui.theme.TgBg
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBorder
import com.example.ui.theme.TgDarkText
import com.example.ui.theme.TgMuted
import com.example.ui.theme.TgPanel
import com.example.ui.theme.TgText

@Composable
fun CreateEntityModal(
    onDismiss: () -> Unit,
    onCreate: (type: CreateEntityType, title: String, avatar: String, prompt: String) -> Unit,
) {
    var selectedType by remember { mutableStateOf(CreateEntityType.AI) }
    var title by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf("🦊") }
    var prompt by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(TgPanel)
                .border(1.dp, TgBorder, RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Создать в песочнице",
                    color = TgText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = InterFontFamily,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Закрыть",
                        tint = TgMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CreateEntityType.entries.forEach { entityType ->
                    val active = selectedType == entityType
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) TgActive else TgBg)
                            .clickable { selectedType = entityType }
                            .padding(vertical = 8.dp)
                            .testTag("create_type_${entityType.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = entityType.label,
                            color = if (active) Color.White else TgMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = InterFontFamily,
                        )
                    }
                }
            }

            UygramInputField(
                value = title,
                onValueChange = { title = it },
                placeholder = "Название или имя",
                modifier = Modifier.testTag("create_title_input"),
            )

            UygramInputField(
                value = avatar,
                onValueChange = { avatar = it },
                placeholder = "Эмодзи-аватар (например, 🦊)",
                modifier = Modifier.testTag("create_avatar_input"),
            )

            UygramInputField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = "Характер или описание (для ИИ и ботов)",
                singleLine = false,
                minLines = 2,
                modifier = Modifier.testTag("create_prompt_input"),
            )

            Button(
                onClick = { onCreate(selectedType, title, avatar, prompt) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TgBlue,
                    contentColor = TgDarkText,
                    disabledContainerColor = TgBlue.copy(alpha = 0.4f),
                    disabledContentColor = TgDarkText.copy(alpha = 0.6f),
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("create_submit_button"),
            ) {
                Text(
                    text = "Создать",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = InterFontFamily,
                )
            }
        }
    }
}

@Composable
fun GiftsModal(
    onDismiss: () -> Unit,
    onSendGift: (GiftItem) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(TgPanel)
                .border(1.dp, TgBorder, RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "🎁 Магазин подарков",
                    color = TgText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = InterFontFamily,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Закрыть",
                        tint = TgMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                UygramConstants.GIFTS.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { gift ->
                            GiftCard(
                                gift = gift,
                                showPrice = true,
                                onClick = { onSendGift(gift) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gift_card_${gift.id}"),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
