package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.UygramViewModel
import com.example.ui.components.CreateEntityModal
import com.example.ui.components.GiftsModal
import com.example.ui.components.UygramToast
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatPane
import com.example.ui.screens.SidebarContent
import com.example.ui.theme.TgBg
import com.example.ui.theme.TgBorder
import com.example.ui.theme.UygramTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            UygramTheme {
                UygramApp()
            }
        }
    }
}

@Composable
fun UygramApp(viewModel: UygramViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TgBg),
    ) {
        if (!uiState.isRegistered) {
            AuthScreen(
                loading = uiState.authLoading,
                busy = uiState.authBusy,
                profileSetupRequired = uiState.authNeedsProfileSetup,
                message = uiState.authMessage,
                onRegister = viewModel::registerWithEmail,
                onSignIn = viewModel::signInWithEmail,
                onGoogleSignIn = viewModel::signInWithGoogle,
                onCompleteProfile = viewModel::completeEmailProfile,
                onPasswordReset = viewModel::sendPasswordReset,
                onMessage = viewModel::setAuthMessage,
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                val isWideScreen = maxWidth >= 768.dp

                if (isWideScreen) {
                    // Desktop / Tablet split-view matching HTML md:w-[370px] layout
                    Row(modifier = Modifier.fillMaxSize()) {
                        SidebarContent(
                            uiState = uiState,
                            onSwitchTab = viewModel::switchTab,
                            onSelectFolder = viewModel::setFolder,
                            onSearchChange = viewModel::updateSearchQuery,
                            onOpenChat = viewModel::openChat,
                            onOpenCreateModal = { viewModel.setShowCreateModal(true) },
                            onOpenGiftsModal = { viewModel.setShowGiftsModal(true) },
                            onReactionChanceChange = viewModel::updateReactionChance,
                            onToggleAutoGifts = viewModel::toggleAutoGifts,
                            onResetSandbox = viewModel::resetSandbox,
                            onSignOut = viewModel::signOut,
                            modifier = Modifier
                                .width(370.dp)
                                .fillMaxHeight(),
                        )
                        VerticalDivider(color = TgBorder, thickness = 1.dp)
                        ChatPane(
                            uiState = uiState,
                            showBackButton = false,
                            onBack = viewModel::closeChatMobile,
                            onOpenGiftsModal = { viewModel.setShowGiftsModal(true) },
                            onPinLastMessage = viewModel::pinLastMessage,
                            onClearPinned = viewModel::clearPinned,
                            onToggleReaction = viewModel::toggleReaction,
                            onSetReply = viewModel::setReplyTo,
                            onToggleStickersBar = viewModel::toggleStickersBar,
                            onSendSticker = viewModel::sendSticker,
                            onSendMessage = viewModel::sendMessage,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                } else {
                    if (uiState.isCompactChatOpen) {
                        BackHandler(onBack = viewModel::closeChatMobile)
                        ChatPane(
                            uiState = uiState,
                            showBackButton = true,
                            onBack = viewModel::closeChatMobile,
                            onOpenGiftsModal = { viewModel.setShowGiftsModal(true) },
                            onPinLastMessage = viewModel::pinLastMessage,
                            onClearPinned = viewModel::clearPinned,
                            onToggleReaction = viewModel::toggleReaction,
                            onSetReply = viewModel::setReplyTo,
                            onToggleStickersBar = viewModel::toggleStickersBar,
                            onSendSticker = viewModel::sendSticker,
                            onSendMessage = viewModel::sendMessage,
                        )
                    } else {
                        SidebarContent(
                            uiState = uiState,
                            onSwitchTab = viewModel::switchTab,
                            onSelectFolder = viewModel::setFolder,
                            onSearchChange = viewModel::updateSearchQuery,
                            onOpenChat = viewModel::openChat,
                            onOpenCreateModal = { viewModel.setShowCreateModal(true) },
                            onOpenGiftsModal = { viewModel.setShowGiftsModal(true) },
                            onReactionChanceChange = viewModel::updateReactionChance,
                            onToggleAutoGifts = viewModel::toggleAutoGifts,
                            onResetSandbox = viewModel::resetSandbox,
                            onSignOut = viewModel::signOut,
                        )
                    }
                }
            }
        }

        if (uiState.showCreateModal) {
            CreateEntityModal(
                onDismiss = { viewModel.setShowCreateModal(false) },
                onCreate = viewModel::createEntity,
            )
        }

        if (uiState.showGiftsModal) {
            GiftsModal(
                onDismiss = { viewModel.setShowGiftsModal(false) },
                onSendGift = viewModel::sendGift,
            )
        }

        UygramToast(
            toast = uiState.toast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
        )
    }
}
