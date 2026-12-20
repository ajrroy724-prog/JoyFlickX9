package com.joyflickx.app.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joyflickx.app.data.JoyflickxRepository
import com.joyflickx.app.ui.components.ClayCard
import com.joyflickx.app.ui.components.UserAvatar
import com.joyflickx.app.ui.components.formatCount
import com.joyflickx.app.ui.theme.JoyElectricBlue
import com.joyflickx.app.ui.theme.JoySlate

@Composable
fun SearchScreen(
    onOpenVideo: (Long) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val shorts by JoyflickxRepository.shorts.collectAsState()
    val longVideos by JoyflickxRepository.longVideos.collectAsState()
    val games = JoyflickxRepository.studioGames

    val trendingTags = listOf("#gaming", "#cyberpunk", "#driftking", "#arstudio", "#neonrush", "#tales")

    val filteredShorts = remember(searchQuery, shorts) {
        if (searchQuery.isBlank()) shorts
        else shorts.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                    it.caption.contains(searchQuery, ignoreCase = true) ||
                    it.hashtags.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredVideos = remember(searchQuery, longVideos) {
        if (searchQuery.isBlank()) longVideos
        else longVideos.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                    it.caption.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("search_screen")
    ) {
        // Search Input Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search videos, creators, lenses & games...") },
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = JoyElectricBlue)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("search_text_input")
        )

        // Trending Tags
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(trendingTags) { tag ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable { searchQuery = tag.removePrefix("#") }
                ) {
                    Text(
                        text = tag,
                        color = JoyElectricBlue,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Results
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filteredShorts.isNotEmpty()) {
                item {
                    Text(
                        text = "Shorts (${filteredShorts.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                items(filteredShorts) { shortItem ->
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenVideo(shortItem.postId) }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(avatarUrl = shortItem.author.avatarUrl, fullName = shortItem.author.fullName, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(shortItem.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(shortItem.caption, color = JoySlate, fontSize = 12.sp, maxLines = 1)
                            }
                            Text("${formatCount(shortItem.viewsCount)} views", color = JoySlate, fontSize = 11.sp)
                        }
                    }
                }
            }

            if (filteredVideos.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Long Videos (${filteredVideos.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                items(filteredVideos) { video ->
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenVideo(video.id) }
                    ) {
                        Text(video.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(video.caption, color = JoySlate, fontSize = 12.sp, maxLines = 2)
                    }
                }
            }
        }
    }
}
