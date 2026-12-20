package com.joyflickx.app.ui.shorts

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joyflickx.app.data.JoyflickxRepository
import com.joyflickx.app.model.ShortItem
import com.joyflickx.app.ui.components.CommentBottomSheet
import com.joyflickx.app.ui.components.UserAvatar
import com.joyflickx.app.ui.components.VerificationBadge
import com.joyflickx.app.ui.components.VideoPlayerView
import com.joyflickx.app.ui.components.formatCount
import com.joyflickx.app.ui.theme.*

@Composable
fun ShortsScreen(
    onNavigateToCamera: () -> Unit
) {
    val shorts by JoyflickxRepository.shorts.collectAsState()
    val pagerState = rememberPagerState(pageCount = { shorts.size })
    var activeCommentsPostId by remember { mutableStateOf<Long?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("shorts_screen_pager")
    ) {
        if (shorts.isNotEmpty()) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val shortItem = shorts[page]
                val isCurrentPage = pagerState.currentPage == page

                ShortVideoPage(
                    item = shortItem,
                    isCurrentPage = isCurrentPage,
                    onOpenComments = { activeCommentsPostId = shortItem.postId }
                )
            }
        }

        // Top Navigation Header (Following | For You)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Following",
                color = Color.White.copy(alpha = 0.65f),
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Text(
                text = "•",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 14.sp
            )
            Text(
                text = "For You",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        // Comments Bottom Sheet
        val currentCommentsPostId = activeCommentsPostId
        if (currentCommentsPostId != null) {
            val comments = JoyflickxRepository.getCommentsForPost(currentCommentsPostId)
            CommentBottomSheet(
                comments = comments,
                onDismiss = { activeCommentsPostId = null },
                onAddComment = { text ->
                    JoyflickxRepository.addComment(currentCommentsPostId, text)
                }
            )
        }
    }
}

@Composable
private fun ShortVideoPage(
    item: ShortItem,
    isCurrentPage: Boolean,
    onOpenComments: () -> Unit
) {
    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "disc_rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Video Player Background
        if (!item.mediaUrl.isNullOrEmpty()) {
            VideoPlayerView(
                mediaUrl = item.mediaUrl,
                isPlaying = isCurrentPage && isPlaying,
                isMuted = isMuted,
                onTap = { isPlaying = !isPlaying }
            )
        }

        // Bottom Gradient Vignette
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
        )

        // Right Action Bar (Avatar, Like, Comment, Save, Share, Sound Disc)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 90.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Author Avatar with Follow '+' button
            Box(contentAlignment = Alignment.BottomCenter) {
                UserAvatar(
                    avatarUrl = item.author.avatarUrl,
                    fullName = item.author.fullName,
                    size = 48.dp
                )
                if (!item.following) {
                    Box(
                        modifier = Modifier
                            .offset(y = 8.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(JoyCoralPink)
                            .clickable { JoyflickxRepository.toggleFollow(item.author.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Follow",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Like Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { JoyflickxRepository.toggleLikeShort(item.id) }
            ) {
                Icon(
                    imageVector = if (item.liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (item.liked) JoyCoralPink else Color.White,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = formatCount(item.likesCount),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Comment Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(onClick = onOpenComments)
                    .testTag("open_comments_button")
            ) {
                Icon(
                    imageVector = Icons.Default.ModeComment,
                    contentDescription = "Comment",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = formatCount(item.commentsCount),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Bookmark / Save
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { JoyflickxRepository.toggleSaveShort(item.id) }
            ) {
                Icon(
                    imageVector = if (item.saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Save",
                    tint = if (item.saved) JoyGoldenYellow else Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Save",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Share Button
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = formatCount(item.sharesCount),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Music Disc Spinning
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .rotate(rotation)
                    .clip(CircleShape)
                    .background(Color(0xFF1E2028))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "Sound Track",
                    tint = JoyElectricBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Bottom Details (Creator name, caption, sound sticker)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 80.dp, bottom = 90.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "@${item.author.username}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                VerificationBadge(type = item.author.verificationBadge)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = item.caption,
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Sound Track info row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = item.soundTitle,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
