package com.joyflickx.app.ui.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joyflickx.app.data.JoyflickxRepository
import com.joyflickx.app.model.*
import com.joyflickx.app.ui.components.ClayButton
import com.joyflickx.app.ui.components.ClayCard
import com.joyflickx.app.ui.components.UserAvatar
import com.joyflickx.app.ui.components.VerificationBadge
import com.joyflickx.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen() {
    val conversations by JoyflickxRepository.conversations.collectAsState()
    val activeCallRoom by JoyflickxRepository.activeCallRoom.collectAsState()
    var selectedConversationId by remember { mutableStateOf<Long?>(null) }

    if (activeCallRoom != null) {
        ActiveCallOverlay(call = activeCallRoom!!)
        return
    }

    if (selectedConversationId != null) {
        BackHandler {
            selectedConversationId = null
        }
        val conv = conversations.find { it.id == selectedConversationId }
        if (conv != null) {
            ConversationDetailScreen(
                conversation = conv,
                onBack = { selectedConversationId = null },
                onStartCall = { type ->
                    JoyflickxRepository.startCall(conv.peerUser, type)
                }
            )
        } else {
            selectedConversationId = null
        }
        return
    }

    // Conversations List Screen
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("chat_conversations_screen")
    ) {
        // Chat Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Messages & Calls",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { /* New Group */ }) {
                    Icon(imageVector = Icons.Default.GroupAdd, contentDescription = "New Group", tint = JoyElectricBlue)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            items(conversations, key = { it.id }) { conv ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedConversationId = conv.id }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        avatarUrl = conv.peerUser.avatarUrl,
                        fullName = conv.groupTitle ?: conv.peerUser.fullName,
                        size = 50.dp,
                        showOnlineDot = !conv.isGroup,
                        isOnline = conv.isOnline
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = conv.groupTitle ?: conv.peerUser.fullName,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            if (!conv.isGroup) {
                                VerificationBadge(type = conv.peerUser.verificationBadge)
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = conv.lastMessage,
                            color = if (conv.unreadCount > 0) MaterialTheme.colorScheme.onSurface else JoySlate,
                            fontWeight = if (conv.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = conv.lastTimestamp,
                            color = JoySlate,
                            fontSize = 11.sp
                        )
                        if (conv.unreadCount > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(JoyElectricBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = conv.unreadCount.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationDetailScreen(
    conversation: ConversationItem,
    onBack: () -> Unit,
    onStartCall: (String) -> Unit
) {
    val messages by JoyflickxRepository.getChatMessages(conversation.id).collectAsState()
    var inputText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UserAvatar(
                            avatarUrl = conversation.peerUser.avatarUrl,
                            fullName = conversation.groupTitle ?: conversation.peerUser.fullName,
                            size = 36.dp
                        )
                        Column {
                            Text(
                                text = conversation.groupTitle ?: conversation.peerUser.fullName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (conversation.isOnline) "Active Now" else "Offline",
                                color = if (conversation.isOnline) JoyEmeraldGreen else JoySlate,
                                fontSize = 10.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onStartCall("audio") }) {
                        Icon(imageVector = Icons.Default.Phone, contentDescription = "Voice Call", tint = JoyElectricBlue)
                    }
                    IconButton(onClick = { onStartCall("video") }) {
                        Icon(imageVector = Icons.Default.Videocam, contentDescription = "Video Call", tint = JoyElectricBlue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Messages List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onVotePoll = { optId ->
                            if (msg.poll != null) {
                                JoyflickxRepository.votePoll(conversation.id, msg.poll.id, optId)
                            }
                        }
                    )
                }
            }

            // Input bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .navigationBarsPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Send a message...", fontSize = 13.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = JoyElectricBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            JoyflickxRepository.sendChatMessage(conversation.id, inputText.trim())
                            inputText = ""
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (inputText.isNotBlank()) JoyElectricBlue else MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (inputText.isNotBlank()) Color.White else JoySlate,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageItem,
    onVotePoll: (String) -> Unit
) {
    val isMe = message.isMe
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        if (message.messageType == MessageType.POLL && message.poll != null) {
            // Interactive Group Poll Card
            ClayCard(
                modifier = Modifier.widthIn(max = 280.dp),
                backgroundColor = JoyCharcoal,
                borderColor = JoyDarkBorder
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Poll, contentDescription = null, tint = JoyElectricBlue, modifier = Modifier.size(16.dp))
                    Text("GROUP POLL", color = JoyElectricBlue, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(message.poll.question, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))

                message.poll.options.forEach { opt ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (opt.votedByMe) JoyElectricBlue.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onVotePoll(opt.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(opt.text, color = Color.White, fontSize = 12.sp)
                            Text("${opt.votes} votes", color = JoySilver, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Total Votes: ${message.poll.totalVotes}", color = JoySlate, fontSize = 10.sp)
            }
        } else {
            // Standard Text Bubble
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isMe) 16.dp else 4.dp,
                    bottomEnd = if (isMe) 4.dp else 16.dp
                ),
                color = if (isMe) JoyElectricBlue else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.widthIn(max = 280.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = message.text,
                        color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = message.timestamp,
                        color = if (isMe) Color.White.copy(alpha = 0.7f) else JoySlate,
                        fontSize = 9.sp,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveCallOverlay(call: CallRoomItem) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .testTag("active_call_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            UserAvatar(avatarUrl = call.peerAvatar, fullName = call.peerLabel, size = 110.dp)
            Text(text = call.peerLabel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(text = "Connected · ${call.callType.uppercase()} CALL", color = JoyEmeraldGreen, fontSize = 13.sp)

            Spacer(modifier = Modifier.height(40.dp))

            // Action row: Mute, End Call, Video Toggle
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { JoyflickxRepository.toggleMuteCall() },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (call.isMuted) Color.White else Color.White.copy(alpha = 0.2f))
                ) {
                    Icon(
                        imageVector = if (call.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mute",
                        tint = if (call.isMuted) Color.Black else Color.White
                    )
                }

                // End call big red button
                IconButton(
                    onClick = { JoyflickxRepository.endCall() },
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(JoyCoralPink)
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "End Call",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                IconButton(
                    onClick = { JoyflickxRepository.toggleVideoCall() },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (call.isVideoDisabled) Color.White else Color.White.copy(alpha = 0.2f))
                ) {
                    Icon(
                        imageVector = if (call.isVideoDisabled) Icons.Default.VideocamOff else Icons.Default.Videocam,
                        contentDescription = "Video Toggle",
                        tint = if (call.isVideoDisabled) Color.Black else Color.White
                    )
                }
            }
        }
    }
}
