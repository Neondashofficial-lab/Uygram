package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GiftItem
import com.example.data.ToastMessage
import com.example.ui.theme.GiftCardBrush
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.PremiumBadgeBrush
import com.example.ui.theme.TgAmber
import com.example.ui.theme.TgBg
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBorder
import com.example.ui.theme.TgMuted
import com.example.ui.theme.TgPanel
import com.example.ui.theme.TgText
import com.example.ui.theme.TgWhiteBorderSubtle

@Composable
fun UygramLogoIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = TgBlue,
) {
    // Exact paper-plane silhouette from the Uygram HTML SVG (viewBox 0 0 24 24)
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        val path = Path().apply {
            moveTo(21.8f * sx, 3.2f * sy)
            cubicTo(21.5f * sx, 3.0f * sy, 21.1f * sx, 2.9f * sy, 20.7f * sx, 3.1f * sy)
            lineTo(2.4f * sx, 10.3f * sy)
            cubicTo(1.9f * sx, 10.5f * sy, 1.6f * sx, 11.0f * sy, 1.7f * sx, 11.5f * sy)
            cubicTo(1.8f * sx, 12.0f * sy, 2.2f * sx, 12.4f * sy, 2.7f * sx, 12.5f * sy)
            lineTo(7.0f * sx, 13.7f * sy)
            lineTo(8.7f * sx, 18.9f * sy)
            cubicTo(8.9f * sx, 19.4f * sy, 9.3f * sx, 19.7f * sy, 9.8f * sx, 19.7f * sy)
            cubicTo(10.1f * sx, 19.7f * sy, 10.4f * sx, 19.6f * sy, 10.7f * sx, 19.4f * sy)
            lineTo(13.2f * sx, 17.4f * sy)
            lineTo(17.6f * sx, 20.6f * sy)
            cubicTo(17.8f * sx, 20.7f * sy, 18.0f * sx, 20.8f * sy, 18.3f * sx, 20.8f * sy)
            cubicTo(18.8f * sx, 20.8f * sy, 19.2f * sx, 20.5f * sy, 19.4f * sx, 20.0f * sy)
            lineTo(22.4f * sx, 4.3f * sy)
            cubicTo(22.5f * sx, 3.8f * sy, 22.3f * sx, 3.3f * sy, 21.8f * sx, 3.2f * sy)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun PremiumBadgeText(
    badge: String,
    fontSize: TextUnit = 12.sp,
    modifier: Modifier = Modifier,
) {
    if (badge.isEmpty()) return
    Text(
        text = badge,
        style = TextStyle(
            brush = PremiumBadgeBrush,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
        ),
        modifier = modifier,
    )
}

@Composable
fun UygramInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    backgroundColor: Color = TgBg,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused) TgBlue else TgBorder

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = TgMuted,
                fontSize = 14.sp,
                fontFamily = InterFontFamily,
                maxLines = if (singleLine) 1 else minLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            cursorBrush = SolidColor(TgBlue),
            textStyle = TextStyle(
                color = TgText,
                fontSize = 14.sp,
                fontFamily = InterFontFamily,
            ),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused },
        )
    }
}

@Composable
fun GiftCard(
    gift: GiftItem,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showPrice: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    val baseModifier = modifier
        .clip(shape)
        .background(GiftCardBrush)
        .border(1.dp, TgWhiteBorderSubtle, shape)
    val clickableModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    Column(
        modifier = clickableModifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = gift.emoji, fontSize = 30.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = gift.name,
            color = TgText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = InterFontFamily,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (showPrice) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${gift.price} ⭐",
                color = TgAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = InterFontFamily,
            )
        } else if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = TgMuted,
                fontSize = 10.sp,
                fontFamily = InterFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun UygramToast(
    toast: ToastMessage?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
        modifier = modifier,
    ) {
        toast?.let {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TgPanel,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 420.dp)
                    .shadow(12.dp, RoundedCornerShape(16.dp))
                    .border(1.dp, TgBorder, RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = it.icon, fontSize = 15.sp)
                    Text(
                        text = it.text,
                        color = TgText,
                        fontSize = 13.sp,
                        fontFamily = InterFontFamily,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
