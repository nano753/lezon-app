package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.ConversationSummary
import com.example.data.local.MessageEntity
import com.example.data.local.UserEntity
import com.example.ui.components.LezonDimens
import com.example.ui.components.LezonEmptyIllustration
import com.example.ui.components.LezonEmptyState
import com.example.ui.components.LezonIconCircleButton
import com.example.ui.components.LezonPageHeader
import com.example.ui.components.MessagesLoadingSkeleton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPink
import com.example.ui.theme.LezonPurple
import com.example.ui.viewmodel.LezonUiState

@Composable
fun MessagesScreen(
    uiState: LezonUiState,
    onOpenChat: (partnerId: String) -> Unit,
    onCloseChat: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePartnerId = uiState.activePartnerId
    var showNewChatDialog by rememberSaveable { mutableStateOf(false) }

    if (!activePartnerId.isNullOrBlank()) {
        BackHandler { onCloseChat() }
        val partner = uiState.userById(activePartnerId)
        val chatMessages = remember(uiState.messages, activePartnerId, uiState.currentUserId) {
            uiState.messages.filter {
                (it.senderId == uiState.currentUserId && it.receiverId == activePartnerId) ||
                    (it.senderId == activePartnerId && it.receiverId == uiState.currentUserId)
            }
        }
        ChatDetailView(
            partner = partner,
            messages = chatMessages,
            currentUserId = uiState.currentUserId,
            onBack = onCloseChat,
            onRefresh = onRefresh,
            onSend = onSendMessage,
            modifier = modifier
        )
    } else {
        val showSkeleton = (uiState.isInitialSyncing || uiState.isRefreshing) &&
            uiState.messages.isEmpty() &&
            uiState.users.isEmpty()
        if (showSkeleton) {
            MessagesLoadingSkeleton(modifier = modifier)
            return
        }

        val conversations = remember(uiState.messages, uiState.users, uiState.currentUserId) {
            uiState.conversations
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(LezonBg)
                .statusBarsPadding()
                .padding(
                    horizontal = LezonDimens.ScreenHorizontalPadding,
                    vertical = LezonDimens.ScreenVerticalPadding
                )
        ) {
            LezonPageHeader(
                eyebrow = "MENSAGENS",
                title = "Conversas",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LezonIconCircleButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Atualizar conversas",
                            onClick = onRefresh,
                            size = 44.dp
                        )
                        LezonIconCircleButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Nova conversa",
                            onClick = { showNewChatDialog = true },
                            containerColor = LezonLime,
                            iconTint = LezonDarkText,
                            size = 44.dp,
                            modifier = Modifier.testTag("new_chat_button")
                        )
                    }
                }
            )

            if (conversations.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    LezonEmptyState(
                        illustration = LezonEmptyIllustration.MESSAGES,
                        title = "Suas conversas aparecem aqui",
                        subtitle = "Chame alguém de Portel para trocar uma ideia sobre um vídeo.",
                        primaryActionLabel = "Nova conversa",
                        onPrimaryAction = { showNewChatDialog = true },
                        primaryActionTestTag = "empty_new_chat_button"
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(conversations, key = { it.partnerId }) { summary ->
                        ConversationRow(
                            summary = summary,
                            onClick = { onOpenChat(summary.partnerId) }
                        )
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        val otherUsers = remember(uiState.users, uiState.currentUserId) {
            uiState.users.filter { it.id != uiState.currentUserId && !it.blocked }
        }
        Dialog(onDismissRequest = { showNewChatDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Nova conversa",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    if (otherUsers.isEmpty()) {
                        LezonEmptyState(
                            illustration = LezonEmptyIllustration.USERS,
                            title = "Sem pessoas disponíveis",
                            subtitle = "Ainda não há outras contas cadastradas para iniciar conversa."
                        )
                    } else {
                        LazyColumn {
                            items(otherUsers, key = { it.id }) { person ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showNewChatDialog = false
                                            onOpenChat(person.id)
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    UserAvatar(user = person, size = 44.dp, fontSize = 14.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = person.name,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (person.verified) {
                                                VerifiedBadge(size = 15.dp)
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "@${person.username}",
                                                color = LezonMuted,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (person.verified) {
                                                VerifiedBadge(size = 13.dp)
                                            }
                                            Text(
                                                text = "• ${person.city}",
                                                color = LezonMuted,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = LezonLine)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(
    summary: ConversationSummary,
    onClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 14.dp, horizontal = 2.dp)
                .testTag("conversation_${summary.partnerId}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(user = summary.partner, size = 52.dp, fontSize = 16.sp)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = summary.partner.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (summary.partner.verified) {
                        VerifiedBadge(size = 15.dp)
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = summary.lastMessageText,
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (summary.unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(LezonPink),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = summary.unreadCount.toString(),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
            }
        }
        HorizontalDivider(color = LezonLine)
    }
}

@Composable
private fun ChatDetailView(
    partner: UserEntity,
    messages: List<MessageEntity>,
    currentUserId: String,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var input by rememberSaveable(partner.id) { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(LezonPanel2)
                    .testTag("chat_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    tint = Color.White
                )
            }
            UserAvatar(user = partner, size = 42.dp, fontSize = 14.sp)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = partner.name,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (partner.verified) {
                        VerifiedBadge(size = 16.dp)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "@${partner.username}",
                        color = LezonLime,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (partner.verified) {
                        VerifiedBadge(size = 14.dp)
                    }
                }
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(LezonPanel2)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Atualizar mensagens",
                    tint = Color.White
                )
            }
        }
        HorizontalDivider(color = LezonLine)

        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                LezonEmptyState(
                    illustration = LezonEmptyIllustration.CHAT,
                    title = "Comece a conversa",
                    subtitle = "Envie a primeira mensagem para @${partner.username}."
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    val isMine = message.senderId == currentUserId
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isMine) LezonPurple else LezonPanel2,
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Text(
                                text = message.text,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = LezonLine)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LezonBg)
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Escreva uma mensagem...", color = LezonMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LezonLime,
                    unfocusedBorderColor = LezonLine,
                    focusedContainerColor = LezonPanel,
                    unfocusedContainerColor = LezonPanel,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = LezonLime
                ),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            Button(
                onClick = {
                    if (input.isNotBlank()) {
                        onSend(input)
                        input = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LezonLime,
                    contentColor = LezonDarkText
                ),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("chat_send_button")
            ) {
                Text("Enviar", fontWeight = FontWeight.Black)
            }
        }
    }
}
