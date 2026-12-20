package com.joyflickx.app.model

enum class MessageType {
    TEXT,
    MEDIA,
    SNAP,
    POLL,
    CALL_EVENT
}

data class PollOption(
    val id: String,
    val text: String,
    val votes: Int = 0,
    val votedByMe: Boolean = false
)

data class GroupPoll(
    val id: Long,
    val question: String,
    val options: List<PollOption>,
    val totalVotes: Int = 0
)

data class ChatMessageItem(
    val id: Long,
    val conversationId: Long,
    val senderId: Long,
    val senderName: String,
    val senderAvatar: String?,
    val text: String,
    val timestamp: String = "12:45 PM",
    val isMe: Boolean = false,
    val messageType: MessageType = MessageType.TEXT,
    val mediaUrl: String? = null,
    val poll: GroupPoll? = null,
    val isRead: Boolean = true
)

data class ConversationItem(
    val id: Long,
    val isGroup: Boolean = false,
    val groupTitle: String? = null,
    val peerUser: AuthorSummary,
    val lastMessage: String,
    val lastTimestamp: String = "2m ago",
    val unreadCount: Int = 0,
    val isOnline: Boolean = true,
    val activeCallRoomId: String? = null
)

data class CallRoomItem(
    val roomId: String,
    val callType: String = "video", // audio or video
    val peerLabel: String,
    val peerAvatar: String?,
    val isConnected: Boolean = true,
    val isMuted: Boolean = false,
    val isVideoDisabled: Boolean = false,
    val durationSeconds: Int = 12
)
