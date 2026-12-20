package com.joyflickx.app.model

data class ShortItem(
    val id: Long,
    val postId: Long,
    val title: String,
    val caption: String,
    val hashtags: String = "#joyflickx #shorts",
    val category: String = "Entertainment",
    val soundTitle: String = "Original Sound - Joyflickx Beats",
    val durationSec: Double = 15.0,
    val mediaUrl: String? = null,
    val thumbnailUrl: String? = null,
    val likesCount: Int = 124,
    val commentsCount: Int = 18,
    val sharesCount: Int = 7,
    val viewsCount: Int = 1890,
    val liked: Boolean = false,
    val saved: Boolean = false,
    val following: Boolean = false,
    val author: AuthorSummary
)

data class LongVideoItem(
    val id: Long,
    val postId: Long,
    val title: String,
    val caption: String,
    val hashtags: String = "#creator #video",
    val category: String = "Technology & Gaming",
    val durationSec: Double = 345.0,
    val mediaUrl: String? = null,
    val thumbnailUrl: String? = null,
    val likesCount: Int = 540,
    val commentsCount: Int = 62,
    val sharesCount: Int = 34,
    val viewsCount: Int = 8920,
    val liked: Boolean = false,
    val saved: Boolean = false,
    val following: Boolean = false,
    val createdAt: String = "2 hours ago",
    val author: AuthorSummary
)

data class StoryItem(
    val id: Long,
    val postId: Long,
    val author: AuthorSummary,
    val mediaUrl: String?,
    val caption: String = "",
    val viewed: Boolean = false,
    val viewsCount: Int = 42,
    val liked: Boolean = false,
    val likesCount: Int = 8,
    val createdAt: String = "Just now"
)

data class SnapItem(
    val id: Long,
    val postId: Long,
    val author: AuthorSummary,
    val thumbnailUrl: String?,
    val lensId: String = "beauty_glow",
    val caption: String = "Flick Snap!",
    val remainingViews: Int = 2,
    val replayed: Boolean = false,
    val createdAt: String = "Today"
)

data class CommentItem(
    val id: Long,
    val postId: Long,
    val parentId: Long? = null,
    val content: String,
    val likesCount: Int = 4,
    val liked: Boolean = false,
    val createdAt: String = "15m ago",
    val author: AuthorSummary
)
