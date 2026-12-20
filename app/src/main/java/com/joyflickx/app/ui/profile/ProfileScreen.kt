package com.joyflickx.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.joyflickx.app.data.JoyflickxRepository
import com.joyflickx.app.ui.components.ClayButton
import com.joyflickx.app.ui.components.ClayCard
import com.joyflickx.app.ui.components.UserAvatar
import com.joyflickx.app.ui.components.VerificationBadge
import com.joyflickx.app.ui.components.formatCount
import com.joyflickx.app.ui.theme.*

@Composable
fun ProfileScreen(
    onOpenVideo: (Long) -> Unit
) {
    val user by JoyflickxRepository.currentUser.collectAsState()
    val profile by JoyflickxRepository.userProfile.collectAsState()
    val shorts by JoyflickxRepository.shorts.collectAsState()
    val longVideos by JoyflickxRepository.longVideos.collectAsState()

    var selectedTab by remember { mutableStateOf("Shorts") }
    var isSettingsOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        // Cover Photo & Avatar Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                if (profile.coverUrl != null) {
                    AsyncImage(
                        model = profile.coverUrl,
                        contentDescription = "Cover Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .background(JoyElectricBlue)
                    )
                }

                // Settings icon top right
                IconButton(
                    onClick = { isSettingsOpen = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(end = 12.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                }

                // Avatar overlapping cover
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp)
                ) {
                    UserAvatar(
                        avatarUrl = profile.avatarUrl,
                        fullName = user.fullName,
                        size = 80.dp
                    )
                }
            }
        }

        // Bio & User Details
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    VerificationBadge(type = user.verificationBadge)
                }

                Text(
                    text = "@${user.username}",
                    color = JoySlate,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = profile.bio,
                    style = MaterialTheme.typography.bodyMedium
                )

                if (profile.website.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = profile.website,
                        color = JoyElectricBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Stats Row: Followers, Following, Posts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatCount(profile.followersCount),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text("Followers", color = JoySlate, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatCount(profile.followingCount),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text("Following", color = JoySlate, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatCount(profile.postsCount),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text("Flicks & Tales", color = JoySlate, fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Buttons: Edit Profile & Analytics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { /* Edit */ },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text("Edit Profile", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                    }

                    Button(
                        onClick = { selectedTab = "Analytics" },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JoyElectricBlue)
                    ) {
                        Icon(imageVector = Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Analytics", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }

        // Profile Tab Switcher
        item {
            val tabs = listOf("Shorts", "Videos", "Analytics", "Saved")
            TabRow(
                selectedTabIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = JoyElectricBlue,
                modifier = Modifier.padding(top = 10.dp)
            ) {
                tabs.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = {
                            Text(
                                text = tab,
                                fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            }
        }

        // Tab Content
        when (selectedTab) {
            "Shorts" -> {
                item {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            shorts.forEach { shortItem ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(JoyCharcoal)
                                        .clickable { onOpenVideo(shortItem.postId) }
                                ) {
                                    if (shortItem.thumbnailUrl != null) {
                                        AsyncImage(
                                            model = shortItem.thumbnailUrl,
                                            contentDescription = shortItem.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Text(formatCount(shortItem.viewsCount), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Videos" -> {
                items(longVideos) { vid ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenVideo(vid.id) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(72.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)
                        ) {
                            if (vid.thumbnailUrl != null) {
                                AsyncImage(
                                    model = vid.thumbnailUrl,
                                    contentDescription = vid.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(vid.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${formatCount(vid.viewsCount)} views • ${vid.createdAt}", color = JoySlate, fontSize = 11.sp)
                        }
                    }
                }
            }

            "Analytics" -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("30-Day Channel Performance", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClayCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = JoyElectricBlue.copy(alpha = 0.1f)
                            ) {
                                Text("Total Views", color = JoySlate, fontSize = 11.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("84.5K", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = JoyElectricBlue)
                                Text("+18.2% this month", color = JoyEmeraldGreen, fontSize = 10.sp)
                            }

                            ClayCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = JoyCoralPink.copy(alpha = 0.1f)
                            ) {
                                Text("Watch Time", color = JoySlate, fontSize = 11.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("1,240 hrs", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = JoyCoralPink)
                                Text("+24.5% retention", color = JoyEmeraldGreen, fontSize = 10.sp)
                            }
                        }

                        ClayCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Top Traffic Sources", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("1. Shorts Feed Algorithm — 62%", color = JoySlate, fontSize = 12.sp)
                            Text("2. Direct & Search — 22%", color = JoySlate, fontSize = 12.sp)
                            Text("3. Creator Collaboration Invites — 16%", color = JoySlate, fontSize = 12.sp)
                        }
                    }
                }
            }

            "Saved" -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("All saved bookmarks and favorite AR filters appear here.", color = JoySlate, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // Settings Dialog
    if (isSettingsOpen) {
        AlertDialog(
            onDismissRequest = { isSettingsOpen = false },
            title = { Text("Settings & Privacy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("• Data Saver Mode: Enabled", fontSize = 13.sp)
                    Text("• High Quality Media Upload: Active", fontSize = 13.sp)
                    Text("• App Version: 1.0.0 (Native Android Compose)", fontSize = 13.sp)
                    Text("• Connected Cloud Database: Active", fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { isSettingsOpen = false }) {
                    Text("Done", color = JoyElectricBlue, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
