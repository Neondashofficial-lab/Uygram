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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.launch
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
    loading: Boolean,
    busy: Boolean,
    profileSetupRequired: Boolean,
    message: String?,
    onRegister: (email: String, password: String, name: String, username: String, avatar: String, badge: String) -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onGoogleSignIn: (idToken: String, name: String, username: String, avatar: String, badge: String) -> Unit,
    onCompleteProfile: (name: String, username: String, avatar: String, badge: String) -> Unit,
    onPasswordReset: (email: String) -> Unit,
    onMessage: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isCreatingAccount by remember { mutableStateOf(true) }
    var selectedAvatar by remember { mutableStateOf(UygramConstants.AVATARS.first()) }
    var selectedBadge by remember { mutableStateOf(UygramConstants.BADGES.first()) }
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TgBg)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = TgBlue)
        } else Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 448.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(TgPanel)
                .border(1.dp, TgBorder, RoundedCornerShape(24.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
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
                        text = "Безопасный вход • Облачный профиль",
                        color = TgMuted,
                        fontSize = 12.sp,
                        fontFamily = InterFontFamily,
                    )
                }
            }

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
                    text = when {
                        profileSetupRequired -> "Завершить профиль"
                        isCreatingAccount -> "Создать аккаунт"
                        else -> "Войти в аккаунт"
                    },
                    color = TgText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = InterFontFamily,
                )

                if (isCreatingAccount || profileSetupRequired) {
                    AuthTextField("Имя", name, { name = it }, "Как тебя зовут", "auth_name_input")
                    AuthTextField("@username", username, { username = it }, "alex_123", "auth_username_input")
                }

                if (!profileSetupRequired) {
                    AuthTextField("Электронная почта", email, { email = it }, "name@example.com", "auth_email_input")
                    AuthTextField(
                        "Пароль",
                        password,
                        { password = it },
                        "Не менее 8 символов",
                        "auth_password_input",
                        keyboardType = KeyboardType.Password,
                        hideText = true,
                    )
                }

                if (isCreatingAccount || profileSetupRequired) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Аватар", color = TgMuted, fontSize = 12.sp, fontFamily = InterFontFamily)
                        EmojiPickerGrid(
                            items = UygramConstants.AVATARS,
                            selected = selectedAvatar,
                            onSelect = { selectedAvatar = it },
                            isBadge = false,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Значок", color = TgMuted, fontSize = 12.sp, fontFamily = InterFontFamily)
                        EmojiPickerGrid(
                            items = UygramConstants.BADGES,
                            selected = selectedBadge,
                            onSelect = { selectedBadge = it },
                            isBadge = true,
                        )
                    }
                }
            }

            message?.let {
                Text(
                    text = it,
                    color = if (it.startsWith("Ссылка для сброса")) TgBlue else com.example.ui.theme.TgRoseText,
                    fontSize = 13.sp,
                    fontFamily = InterFontFamily,
                    modifier = Modifier.testTag("auth_message"),
                )
            }

            Button(
                onClick = {
                    if (profileSetupRequired) {
                        onCompleteProfile(name, username, selectedAvatar, selectedBadge)
                    } else if (isCreatingAccount) {
                        onRegister(email, password, name, username, selectedAvatar, selectedBadge)
                    } else {
                        onSignIn(email, password)
                    }
                },
                enabled = !loading && !busy,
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
                if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = TgDarkText)
                else Text(
                    text = when {
                        profileSetupRequired -> "Сохранить профиль"
                        isCreatingAccount -> "Создать аккаунт"
                        else -> "Войти"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = InterFontFamily,
                )
            }

            if (!profileSetupRequired) Button(
                onClick = {
                    coroutineScope.launch {
                        try {
                            val clientIdResource = context.resources.getIdentifier(
                                "default_web_client_id",
                                "string",
                                context.packageName,
                            )
                            if (clientIdResource == 0) {
                                onMessage("В Firebase не настроен Google Sign-In. Добавьте Web client ID.")
                                return@launch
                            }
                            val googleOption = GetGoogleIdOption.Builder()
                                .setFilterByAuthorizedAccounts(false)
                                .setServerClientId(context.getString(clientIdResource))
                                .setAutoSelectEnabled(false)
                                .build()
                            val request = GetCredentialRequest.Builder()
                                .addCredentialOption(googleOption)
                                .build()
                            val response = credentialManager.getCredential(context, request)
                            val credential = response.credential
                            if (
                                credential !is CustomCredential ||
                                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                            ) {
                                onMessage("Не удалось получить учётную запись Google.")
                                return@launch
                            }
                            val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                            onGoogleSignIn(
                                googleCredential.idToken,
                                name,
                                username,
                                selectedAvatar,
                                selectedBadge,
                            )
                        } catch (e: GetCredentialException) {
                            onMessage(e.localizedMessage ?: "Не удалось выполнить вход через Google.")
                        } catch (e: GoogleIdTokenParsingException) {
                            onMessage(e.localizedMessage ?: "Не удалось проверить учётную запись Google.")
                        }
                    }
                },
                enabled = !loading && !busy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TgPanel,
                    contentColor = TgText,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("auth_google_button"),
            ) {
                Text("Продолжить с Google", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }

            if (!isCreatingAccount && !profileSetupRequired) {
                Text(
                    text = "Забыли пароль? Отправить ссылку на почту",
                    color = TgBlue,
                    fontSize = 13.sp,
                    fontFamily = InterFontFamily,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable(enabled = !busy) { onPasswordReset(email) }
                        .testTag("auth_reset_password"),
                )
            }

            Text(
                text = if (isCreatingAccount) "Уже есть аккаунт? Войти" else "Нет аккаунта? Создать",
                color = TgBlue,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = InterFontFamily,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable(enabled = !busy) {
                        isCreatingAccount = !isCreatingAccount
                    }
                    .testTag("auth_toggle_mode"),
            )
        }
    }
}

@Composable
private fun AuthTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    hideText: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = TgMuted, fontSize = 12.sp, fontFamily = InterFontFamily)
        UygramInputField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (hideText) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            modifier = Modifier.testTag(testTag),
        )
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
