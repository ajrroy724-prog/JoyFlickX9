package com.joyflickx.app.data

import com.joyflickx.app.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object JoyflickxRepository {

    private val sampleVideoUrl = "file:///android_asset/video/VN20261211_185638_acf1db4b.mp4"
    private val sampleAvatar1 = "file:///android_asset/images/greeting_morning_coffee_flowers_1795749690068.jpg"
    private val sampleAvatar2 = "file:///android_asset/images/greeting_morning_rose_garden_1795749691725.jpg"
    private val sampleAvatar3 = "file:///android_asset/images/greeting_afternoon_sunshine_1795749686607.jpg"
    private val sampleImage1 = "file:///android_asset/images/greeting_evening_sunset_1795749687817.jpg"
    private val sampleImage2 = "file:///android_asset/images/greeting_night_starry_sky_1795749700117.jpg"
    private val sampleImage3 = "file:///android_asset/images/greeting_afternoon_luxury_tea_1795749692861.jpg"

    val currentAuthor = AuthorSummary(
        id = 1L,
        username = "alex_creator",
        fullName = "Alex Vance",
        avatarUrl = sampleAvatar1,
        isVerified = true,
        verificationBadge = VerificationBadgeType.PROFESSIONAL_BLUE,
        followersCount = 14200
    )

    val creatorElena = AuthorSummary(
        id = 2L,
        username = "elena_flick",
        fullName = "Elena Rostova",
        avatarUrl = sampleAvatar2,
        isVerified = true,
        verificationBadge = VerificationBadgeType.OFFICIAL_GREEN,
        followersCount = 89400
    )

    val creatorMarcus = AuthorSummary(
        id = 3L,
        username = "marcus_drift",
        fullName = "Marcus Cole",
        avatarUrl = sampleAvatar3,
        isVerified = false,
        verificationBadge = VerificationBadgeType.NONE,
        followersCount = 5230
    )

    private val _currentUser = MutableStateFlow(
        User(
            id = 1L,
            uid = "user_001_alex",
            email = "alex@joyflickx.com",
            username = "alex_creator",
            fullName = "Alex Vance",
            avatarUrl = sampleAvatar1,
            role = "creator",
            isOwner = false,
            isVerified = true,
            verificationBadge = VerificationBadgeType.PROFESSIONAL_BLUE
        )
    )
    val currentUser: StateFlow<User> = _currentUser.asStateFlow()

    private val _userProfile = MutableStateFlow(
        UserProfile(
            bio = "Visual storyteller, AR creator & mobile gamer. Welcome to my Flick Tales space! 🎬✨",
            avatarUrl = sampleAvatar1,
            coverUrl = sampleImage1,
            website = "https://joyflickx.ai.studio/@alex_creator",
            isVerified = true,
            verificationBadge = VerificationBadgeType.PROFESSIONAL_BLUE,
            followersCount = 14200,
            followingCount = 384,
            postsCount = 28
        )
    )
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _stories = MutableStateFlow(
        listOf(
            StoryItem(
                id = 101L,
                postId = 101L,
                author = currentAuthor,
                mediaUrl = sampleImage1,
                caption = "Sunset glow in the city 🌇 #vibes",
                viewed = false,
                viewsCount = 134,
                liked = true,
                likesCount = 24
            ),
            StoryItem(
                id = 102L,
                postId = 102L,
                author = creatorElena,
                mediaUrl = sampleImage2,
                caption = "Testing the new 3D Starlight Lens 🌌💫",
                viewed = false,
                viewsCount = 840,
                liked = false,
                likesCount = 92
            ),
            StoryItem(
                id = 103L,
                postId = 103L,
                author = creatorMarcus,
                mediaUrl = sampleImage3,
                caption = "Chilling after racing session 🏎️☕",
                viewed = true,
                viewsCount = 240,
                liked = true,
                likesCount = 18
            )
        )
    )
    val stories: StateFlow<List<StoryItem>> = _stories.asStateFlow()

    private val _shorts = MutableStateFlow(
        listOf(
            ShortItem(
                id = 201L,
                postId = 201L,
                title = "Cyberpunk Night Drive",
                caption = "Cruising through the illuminated downtown highway with custom AR tint! 🌆⚡ #joyflickx #cyber #shorts",
                hashtags = "#joyflickx #cyber #nightdrive",
                category = "Lifestyle & Travel",
                soundTitle = "Synthwave Neon - Joyflickx Records",
                durationSec = 14.5,
                mediaUrl = sampleVideoUrl,
                thumbnailUrl = sampleImage1,
                likesCount = 1845,
                commentsCount = 142,
                sharesCount = 68,
                viewsCount = 24500,
                liked = true,
                saved = false,
                following = true,
                author = creatorElena
            ),
            ShortItem(
                id = 202L,
                postId = 202L,
                title = "Speed Run in Neon Rush!",
                caption = "Hit 25,000 score in Neon Rush Runner without taking a hit! Can you beat my high score? 🎮🔥 #gaming #runner",
                hashtags = "#gaming #neonrush #gameplay",
                category = "Gaming",
                soundTitle = "Overdrive Beats - Joy Studio",
                durationSec = 22.0,
                mediaUrl = sampleVideoUrl,
                thumbnailUrl = sampleImage2,
                likesCount = 3420,
                commentsCount = 289,
                sharesCount = 112,
                viewsCount = 49200,
                liked = false,
                saved = true,
                following = false,
                author = creatorMarcus
            ),
            ShortItem(
                id = 203L,
                postId = 203L,
                title = "Golden Hour Portrait Shoot",
                caption = "Behind the scenes with our interactive AR filter and cinematic color grade. 📸✨ #cinematic #portrait",
                hashtags = "#cinematic #flick #portrait",
                category = "Art & Photography",
                soundTitle = "Acoustic Sunset - Golden Vibes",
                durationSec = 18.2,
                mediaUrl = sampleVideoUrl,
                thumbnailUrl = sampleImage3,
                likesCount = 890,
                commentsCount = 45,
                sharesCount = 19,
                viewsCount = 12400,
                liked = false,
                saved = false,
                following = true,
                author = currentAuthor
            )
        )
    )
    val shorts: StateFlow<List<ShortItem>> = _shorts.asStateFlow()

    private val _longVideos = MutableStateFlow(
        listOf(
            LongVideoItem(
                id = 301L,
                postId = 301L,
                title = "Ultimate Mobile Gaming & AR Studio Showcase 2026",
                caption = "A complete walkthrough of the 26 interactive games, WebGL skin retouches, and real-time multiplayer lobbies built right inside JOYFLICKX.",
                hashtags = "#gaming #arstudio #joyflickx #showcase",
                category = "Technology & Gaming",
                durationSec = 624.0,
                mediaUrl = sampleVideoUrl,
                thumbnailUrl = sampleImage2,
                likesCount = 2450,
                commentsCount = 184,
                sharesCount = 98,
                viewsCount = 38900,
                liked = true,
                saved = true,
                following = true,
                createdAt = "Yesterday",
                author = creatorElena
            ),
            LongVideoItem(
                id = 302L,
                postId = 302L,
                title = "How We Engineered Real-Time Peer Calling & Screen Share",
                caption = "Deep dive into low-latency WebRTC pipelines, multi-party audio mixing, and gaming stream overlays on Android.",
                hashtags = "#webrtc #android #tech #engineering",
                category = "Education & Tech",
                durationSec = 480.0,
                mediaUrl = sampleVideoUrl,
                thumbnailUrl = sampleImage1,
                likesCount = 1120,
                commentsCount = 76,
                sharesCount = 45,
                viewsCount = 15400,
                liked = false,
                saved = false,
                following = false,
                createdAt = "3 days ago",
                author = creatorMarcus
            )
        )
    )
    val longVideos: StateFlow<List<LongVideoItem>> = _longVideos.asStateFlow()

    private val _comments = MutableStateFlow<Map<Long, List<CommentItem>>>(
        mapOf(
            201L to listOf(
                CommentItem(
                    id = 1L,
                    postId = 201L,
                    content = "That color transition is incredible! Which AR preset did you apply? 🔥",
                    likesCount = 14,
                    liked = true,
                    createdAt = "25m ago",
                    author = currentAuthor
                ),
                CommentItem(
                    id = 2L,
                    postId = 201L,
                    content = "The lighting in this city view is peak cinema 🤩",
                    likesCount = 6,
                    liked = false,
                    createdAt = "10m ago",
                    author = creatorMarcus
                )
            ),
            301L to listOf(
                CommentItem(
                    id = 3L,
                    postId = 301L,
                    content = "The mini games run so smoothly on mobile! Block Blast is addictive.",
                    likesCount = 28,
                    liked = true,
                    createdAt = "1h ago",
                    author = currentAuthor
                )
            )
        )
    )

    private val _conversations = MutableStateFlow(
        listOf(
            ConversationItem(
                id = 501L,
                isGroup = false,
                peerUser = creatorElena,
                lastMessage = "Let's do a joint Flick stream tonight! 🎙️",
                lastTimestamp = "2m ago",
                unreadCount = 2,
                isOnline = true
            ),
            ConversationItem(
                id = 502L,
                isGroup = false,
                peerUser = creatorMarcus,
                lastMessage = "Check out my new score on Drift King 🏁",
                lastTimestamp = "1h ago",
                unreadCount = 0,
                isOnline = false
            ),
            ConversationItem(
                id = 503L,
                isGroup = true,
                groupTitle = "Flick Creators Squad",
                peerUser = creatorElena,
                lastMessage = "Alex: Uploaded the new game preview!",
                lastTimestamp = "3h ago",
                unreadCount = 0,
                isOnline = true
            )
        )
    )
    val conversations: StateFlow<List<ConversationItem>> = _conversations.asStateFlow()

    private val _chatMessages = MutableStateFlow<Map<Long, List<ChatMessageItem>>>(
        mapOf(
            501L to listOf(
                ChatMessageItem(
                    id = 1001L,
                    conversationId = 501L,
                    senderId = 2L,
                    senderName = "Elena Rostova",
                    senderAvatar = sampleAvatar2,
                    text = "Hey Alex! Loved your new short video 🎬",
                    timestamp = "11:20 AM",
                    isMe = false
                ),
                ChatMessageItem(
                    id = 1002L,
                    conversationId = 501L,
                    senderId = 1L,
                    senderName = "Alex Vance",
                    senderAvatar = sampleAvatar1,
                    text = "Thanks Elena! The new AR lens really made the lighting pop.",
                    timestamp = "11:22 AM",
                    isMe = true
                ),
                ChatMessageItem(
                    id = 1003L,
                    conversationId = 501L,
                    senderId = 2L,
                    senderName = "Elena Rostova",
                    senderAvatar = sampleAvatar2,
                    text = "Let's do a joint Flick stream tonight! 🎙️",
                    timestamp = "11:25 AM",
                    isMe = false
                )
            ),
            502L to listOf(
                ChatMessageItem(
                    id = 2001L,
                    conversationId = 502L,
                    senderId = 3L,
                    senderName = "Marcus Cole",
                    senderAvatar = sampleAvatar3,
                    text = "Check out my new score on Drift King 🏁",
                    timestamp = "9:14 AM",
                    isMe = false
                )
            ),
            503L to listOf(
                ChatMessageItem(
                    id = 3001L,
                    conversationId = 503L,
                    senderId = 1L,
                    senderName = "Alex Vance",
                    senderAvatar = sampleAvatar1,
                    text = "Uploaded the new game preview!",
                    timestamp = "8:30 AM",
                    isMe = true
                ),
                ChatMessageItem(
                    id = 3002L,
                    conversationId = 503L,
                    senderId = 2L,
                    senderName = "Elena Rostova",
                    senderAvatar = sampleAvatar2,
                    text = "Vote for our weekend gaming tournament game:",
                    timestamp = "8:35 AM",
                    isMe = false,
                    messageType = MessageType.POLL,
                    poll = GroupPoll(
                        id = 777L,
                        question = "Which game for Saturday lobby?",
                        options = listOf(
                            PollOption("opt1", "Neon Rush Runner", 12, true),
                            PollOption("opt2", "Drift King Arena", 8, false),
                            PollOption("opt3", "Block Blast Battle", 15, false)
                        ),
                        totalVotes = 35
                    )
                )
            )
        )
    )

    private val _activeCallRoom = MutableStateFlow<CallRoomItem?>(null)
    val activeCallRoom: StateFlow<CallRoomItem?> = _activeCallRoom.asStateFlow()

    val studioGames: List<StudioGameDefinition> = listOf(
        StudioGameDefinition(
            slotNumber = 1,
            slug = "neon_rush_runner",
            title = "Neon Rush Runner",
            category = GameCategory.ARCADE_RUNNER,
            shortDescription = "Sprint across a 3-lane neon highway dodging barriers, lasers, and trains.",
            controlsSummary = "Swipe Left/Right to switch lanes · Swipe Up to jump",
            accentHex = "#06B6D4",
            secondaryHex = "#0F172A"
        ),
        StudioGameDefinition(
            slotNumber = 2,
            slug = "drift_king",
            title = "Drift King Arena",
            category = GameCategory.RACING_DRIVING,
            shortDescription = "High-octane drift physics on winding night tracks with tire smoke and nitro boosts.",
            controlsSummary = "Steer Left/Right · Tap Handbrake to initiate drift",
            accentHex = "#F59E0B",
            secondaryHex = "#1E1B4B"
        ),
        StudioGameDefinition(
            slotNumber = 3,
            slug = "fruit_slice_master",
            title = "Fruit Slice Master",
            category = GameCategory.ADVENTURE_SKILL,
            shortDescription = "Slice flying tropical fruits with blade combos while avoiding explosive bombs.",
            controlsSummary = "Swipe to slice multiple fruits simultaneously",
            accentHex = "#EF4444",
            secondaryHex = "#450A0A"
        ),
        StudioGameDefinition(
            slotNumber = 4,
            slug = "block_blast_arena",
            title = "Block Blast Arena",
            category = GameCategory.PUZZLE,
            shortDescription = "Drop geometric blocks on an 8x8 grid to clear full rows and columns with cascading combos.",
            controlsSummary = "Drag blocks into grid · Clear lines for combo points",
            accentHex = "#8B5CF6",
            secondaryHex = "#1E1B4B"
        ),
        StudioGameDefinition(
            slotNumber = 5,
            slug = "sky_ball_journey",
            title = "Sky Ball Journey",
            category = GameCategory.ARCADE_RUNNER,
            shortDescription = "Roll a metallic sphere across suspended cloudways and floating ramps.",
            controlsSummary = "Tilt / Steer ball · Accelerate across gaps",
            accentHex = "#3B82F6",
            secondaryHex = "#0C4A6E"
        ),
        StudioGameDefinition(
            slotNumber = 6,
            slug = "candy_match_quest",
            title = "Candy Match Quest",
            category = GameCategory.PUZZLE,
            shortDescription = "Match 3 or more delicious candies for explosive sugar blasts and wrapped specials.",
            controlsSummary = "Swipe adjacent candies to swap and match",
            accentHex = "#EC4899",
            secondaryHex = "#500724"
        )
    )

    val arLenses: List<ARLensItem> = listOf(
        ARLensItem(
            id = "beauty_glow",
            name = "Radiant Glow & Iris",
            category = LensCategory.BEAUTY,
            emoji = "✨",
            description = "Natural skin smoothing, warm catchlights, and subtle iris radiance.",
            colorHex = "#F59E0B"
        ),
        ARLensItem(
            id = "cyber_visor",
            name = "Cyberpunk HUD Visor",
            category = LensCategory.FACE_3D,
            emoji = "🥽",
            description = "3D holographic eye visor with live digital telemetry and neon reflections.",
            colorHex = "#06B6D4"
        ),
        ARLensItem(
            id = "golden_hour",
            name = "Golden Hour Frame",
            category = LensCategory.LIVE_FRAME,
            emoji = "🌅",
            description = "Cinematic sunset flare with warm film grain and dynamic typography.",
            colorHex = "#F97316"
        ),
        ARLensItem(
            id = "studio_voice",
            name = "Studio Echo & Reverb",
            category = LensCategory.VOICE_SFX,
            emoji = "🎙️",
            description = "Concert hall acoustic space with pitch enhancement and pop filter.",
            colorHex = "#8B5CF6"
        ),
        ARLensItem(
            id = "shoulder_dragon",
            name = "Shoulder Dragon Companion",
            category = LensCategory.COMPANION,
            emoji = "🐉",
            description = "Interactive 3D baby dragon perched on your shoulder that reacts to smiles.",
            colorHex = "#10B981"
        )
    )

    fun getCommentsForPost(postId: Long): List<CommentItem> {
        return _comments.value[postId] ?: emptyList()
    }

    fun addComment(postId: Long, content: String) {
        val newComment = CommentItem(
            id = System.currentTimeMillis(),
            postId = postId,
            content = content,
            likesCount = 0,
            liked = false,
            createdAt = "Just now",
            author = currentAuthor
        )
        _comments.update { map ->
            val list = map[postId]?.toMutableList() ?: mutableListOf()
            list.add(0, newComment)
            map + (postId to list)
        }
        _shorts.update { list ->
            list.map { if (it.postId == postId) it.copy(commentsCount = it.commentsCount + 1) else it }
        }
        _longVideos.update { list ->
            list.map { if (it.postId == postId) it.copy(commentsCount = it.commentsCount + 1) else it }
        }
    }

    fun toggleLikeShort(shortId: Long) {
        _shorts.update { list ->
            list.map {
                if (it.id == shortId) {
                    val nextLiked = !it.liked
                    it.copy(
                        liked = nextLiked,
                        likesCount = if (nextLiked) it.likesCount + 1 else it.likesCount - 1
                    )
                } else it
            }
        }
    }

    fun toggleSaveShort(shortId: Long) {
        _shorts.update { list ->
            list.map {
                if (it.id == shortId) it.copy(saved = !it.saved) else it
            }
        }
    }

    fun toggleFollow(authorId: Long) {
        _shorts.update { list ->
            list.map {
                if (it.author.id == authorId) it.copy(following = !it.following) else it
            }
        }
        _longVideos.update { list ->
            list.map {
                if (it.author.id == authorId) it.copy(following = !it.following) else it
            }
        }
    }

    fun publishShort(title: String, caption: String, hashtags: String, category: String, mediaUri: String?) {
        val newShort = ShortItem(
            id = System.currentTimeMillis(),
            postId = System.currentTimeMillis(),
            title = title,
            caption = caption,
            hashtags = hashtags,
            category = category,
            soundTitle = "Original Audio - Alex Vance",
            durationSec = 15.0,
            mediaUrl = mediaUri ?: sampleVideoUrl,
            thumbnailUrl = sampleImage1,
            likesCount = 1,
            commentsCount = 0,
            sharesCount = 0,
            viewsCount = 1,
            liked = false,
            saved = false,
            following = true,
            author = currentAuthor
        )
        _shorts.update { listOf(newShort) + it }
        _userProfile.update { it.copy(postsCount = it.postsCount + 1) }
    }

    fun publishLongVideo(title: String, caption: String, hashtags: String, category: String, mediaUri: String?) {
        val newVideo = LongVideoItem(
            id = System.currentTimeMillis(),
            postId = System.currentTimeMillis(),
            title = title,
            caption = caption,
            hashtags = hashtags,
            category = category,
            durationSec = 180.0,
            mediaUrl = mediaUri ?: sampleVideoUrl,
            thumbnailUrl = sampleImage2,
            likesCount = 1,
            commentsCount = 0,
            sharesCount = 0,
            viewsCount = 1,
            liked = false,
            saved = false,
            following = true,
            createdAt = "Just now",
            author = currentAuthor
        )
        _longVideos.update { listOf(newVideo) + it }
        _userProfile.update { it.copy(postsCount = it.postsCount + 1) }
    }

    fun publishStory(caption: String, mediaUri: String?) {
        val newStory = StoryItem(
            id = System.currentTimeMillis(),
            postId = System.currentTimeMillis(),
            author = currentAuthor,
            mediaUrl = mediaUri ?: sampleImage1,
            caption = caption,
            viewed = false,
            viewsCount = 1,
            liked = false,
            likesCount = 0,
            createdAt = "Just now"
        )
        _stories.update { listOf(newStory) + it }
    }

    fun getChatMessages(convId: Long): StateFlow<List<ChatMessageItem>> {
        val list = _chatMessages.value[convId] ?: emptyList()
        return MutableStateFlow(list).asStateFlow()
    }

    fun sendChatMessage(convId: Long, text: String, mediaUrl: String? = null) {
        val newMessage = ChatMessageItem(
            id = System.currentTimeMillis(),
            conversationId = convId,
            senderId = 1L,
            senderName = "Alex Vance",
            senderAvatar = sampleAvatar1,
            text = text,
            timestamp = "Just now",
            isMe = true,
            mediaUrl = mediaUrl
        )
        _chatMessages.update { map ->
            val list = map[convId]?.toMutableList() ?: mutableListOf()
            list.add(newMessage)
            map + (convId to list)
        }
        _conversations.update { list ->
            list.map {
                if (it.id == convId) it.copy(lastMessage = "You: $text", lastTimestamp = "Just now") else it
            }
        }
    }

    fun votePoll(convId: Long, pollId: Long, optionId: String) {
        _chatMessages.update { map ->
            val list = map[convId]?.map { msg ->
                if (msg.poll != null && msg.poll.id == pollId) {
                    val updatedOpts = msg.poll.options.map { opt ->
                        if (opt.id == optionId) {
                            opt.copy(votes = opt.votes + 1, votedByMe = true)
                        } else opt
                    }
                    msg.copy(poll = msg.poll.copy(options = updatedOpts, totalVotes = msg.poll.totalVotes + 1))
                } else msg
            } ?: emptyList()
            map + (convId to list)
        }
    }

    fun startCall(peer: AuthorSummary, callType: String = "video") {
        _activeCallRoom.value = CallRoomItem(
            roomId = "room_${System.currentTimeMillis()}",
            callType = callType,
            peerLabel = peer.fullName,
            peerAvatar = peer.avatarUrl,
            isConnected = true
        )
    }

    fun endCall() {
        _activeCallRoom.value = null
    }

    fun toggleMuteCall() {
        _activeCallRoom.update { it?.copy(isMuted = !it.isMuted) }
    }

    fun toggleVideoCall() {
        _activeCallRoom.update { it?.copy(isVideoDisabled = !it.isVideoDisabled) }
    }
}
