package com.joyflickx.app.model

enum class VerificationBadgeType {
    NONE,
    PROFESSIONAL_BLUE,
    OFFICIAL_GREEN
}

data class AuthorSummary(
    val id: Long,
    val username: String = "",
    val fullName: String,
    val avatarUrl: String?,
    val isVerified: Boolean = false,
    val verificationBadge: VerificationBadgeType = VerificationBadgeType.NONE,
    val followersCount: Int = 0
)

data class User(
    val id: Long,
    val uid: String,
    val email: String,
    val username: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val role: String = "user",
    val isOwner: Boolean = false,
    val isVerified: Boolean = true,
    val verificationBadge: VerificationBadgeType = VerificationBadgeType.PROFESSIONAL_BLUE
)

data class UserProfile(
    val bio: String,
    val avatarUrl: String?,
    val coverUrl: String? = null,
    val website: String = "",
    val isVerified: Boolean = false,
    val verificationBadge: VerificationBadgeType = VerificationBadgeType.NONE,
    val followersCount: Int = 1420,
    val followingCount: Int = 380,
    val postsCount: Int = 24
)

data class SavedSessionAccount(
    val userId: Long,
    val username: String,
    val fullName: String,
    val email: String,
    val avatarUrl: String?,
    val isOwner: Boolean = false
)
