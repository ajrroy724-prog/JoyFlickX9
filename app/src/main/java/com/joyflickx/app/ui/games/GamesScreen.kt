package com.joyflickx.app.ui.games

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joyflickx.app.data.JoyflickxRepository
import com.joyflickx.app.model.GameCategory
import com.joyflickx.app.model.StudioGameDefinition
import com.joyflickx.app.ui.components.ClayButton
import com.joyflickx.app.ui.components.ClayCard
import com.joyflickx.app.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun GamesScreen() {
    val games = JoyflickxRepository.studioGames
    var selectedCategory by remember { mutableStateOf<GameCategory?>(null) }
    var activeGameSlug by remember { mutableStateOf<String?>("neon_rush_runner") }

    val filteredGames = remember(selectedCategory) {
        if (selectedCategory == null) games else games.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("games_screen"),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        // Active Playable Game Area (Neon Rush Runner)
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = JoyElectricBlue
                        )
                        Text(
                            text = "Playable Studio Game",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (activeGameSlug != null) {
                        TextButton(onClick = { activeGameSlug = null }) {
                            Text("Collapse", color = JoySlate)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (activeGameSlug == "neon_rush_runner") {
                    PlayableNeonRushGame()
                } else {
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = JoyCharcoal,
                        onClick = { activeGameSlug = "neon_rush_runner" }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF06B6D4)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play",
                                    tint = Color.White
                                )
                            }
                            Column {
                                Text(
                                    text = "Neon Rush Runner (Live)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "Tap to open interactive canvas game",
                                    color = JoySilver,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category Filter Tabs
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val isSelected = selectedCategory == null
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) JoyElectricBlue else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { selectedCategory = null }
                    ) {
                        Text(
                            text = "All Games",
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                items(GameCategory.entries) { cat ->
                    val isSelected = selectedCategory == cat
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) JoyElectricBlue else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { selectedCategory = cat }
                    ) {
                        Text(
                            text = cat.label,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Studio Games Library List
        items(filteredGames, key = { it.slug }) { game ->
            ClayCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                onClick = { activeGameSlug = "neon_rush_runner" }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                try {
                                    Color(android.graphics.Color.parseColor(game.accentHex))
                                } catch (e: Exception) {
                                    JoyElectricBlue
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = game.title,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = game.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Slot #${game.slotNumber}",
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = game.shortDescription,
                            color = JoySlate,
                            fontSize = 12.sp,
                            maxLines = 2
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = game.category.label,
                                color = JoyElectricBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(text = "•", color = JoySlate, fontSize = 11.sp)
                            Text(
                                text = "${game.levelCount} Levels",
                                color = JoySlate,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Button(
                        onClick = { activeGameSlug = "neon_rush_runner" },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JoyElectricBlue),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Play", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayableNeonRushGame() {
    var playerLane by remember { mutableIntStateOf(1) } // 0 = Left, 1 = Center, 2 = Right
    var isJumping by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var coins by remember { mutableIntStateOf(0) }
    var isGameOver by remember { mutableStateOf(false) }
    var obstacleY by remember { mutableFloatStateOf(-0.2f) }
    var obstacleLane by remember { mutableIntStateOf(1) }
    var coinY by remember { mutableFloatStateOf(-0.5f) }
    var coinLane by remember { mutableIntStateOf(0) }

    // Game loop tick
    LaunchedEffect(isGameOver) {
        if (!isGameOver) {
            while (true) {
                delay(30)
                score += 1
                obstacleY += 0.035f
                coinY += 0.035f

                // Check collision with coin
                if (coinY in 0.75f..0.95f && coinLane == playerLane) {
                    coins += 1
                    coinY = -0.5f
                    coinLane = (0..2).random()
                } else if (coinY > 1.1f) {
                    coinY = -0.3f
                    coinLane = (0..2).random()
                }

                // Check collision with obstacle
                if (obstacleY in 0.78f..0.92f && obstacleLane == playerLane && !isJumping) {
                    isGameOver = true
                } else if (obstacleY > 1.1f) {
                    obstacleY = -0.2f
                    obstacleLane = (0..2).random()
                }
            }
        }
    }

    LaunchedEffect(isJumping) {
        if (isJumping) {
            delay(500)
            isJumping = false
        }
    }

    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
        backgroundColor = JoyRichBlack,
        borderColor = JoyDarkBorder
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Live Canvas Game View
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (dragAmount > 20 && playerLane < 2) {
                                playerLane += 1
                            } else if (dragAmount < -20 && playerLane > 0) {
                                playerLane -= 1
                            }
                        }
                    }
            ) {
                val laneWidth = size.width / 3f

                // Draw Lane Dividers
                drawLine(
                    color = Color(0x3306B6D4),
                    start = Offset(laneWidth, 0f),
                    end = Offset(laneWidth, size.height),
                    strokeWidth = 2.dp.toPx()
                )
                drawLine(
                    color = Color(0x3306B6D4),
                    start = Offset(laneWidth * 2, 0f),
                    end = Offset(laneWidth * 2, size.height),
                    strokeWidth = 2.dp.toPx()
                )

                // Draw Obstacle (Laser Barrier)
                if (obstacleY in -0.1f..1.1f) {
                    val ox = obstacleLane * laneWidth + laneWidth * 0.15f
                    val oy = obstacleY * size.height
                    drawRoundRect(
                        color = Color(0xFFFF3B5C),
                        topLeft = Offset(ox, oy),
                        size = Size(laneWidth * 0.7f, 22.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                }

                // Draw Gold Coin
                if (coinY in -0.1f..1.1f) {
                    val cx = coinLane * laneWidth + laneWidth * 0.5f
                    val cy = coinY * size.height
                    drawCircle(
                        color = Color(0xFFFFB800),
                        radius = 12.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }

                // Draw Player Runner
                val px = playerLane * laneWidth + laneWidth * 0.5f
                val py = size.height * (if (isJumping) 0.70f else 0.85f)
                drawCircle(
                    color = Color(0xFF06B6D4),
                    radius = 18.dp.toPx(),
                    center = Offset(px, py)
                )
                drawCircle(
                    color = Color.White,
                    radius = 8.dp.toPx(),
                    center = Offset(px, py)
                )
            }

            // Game HUD: Score, Coins & Jump Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Score: $score", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("🪙 $coins", color = JoyGoldenYellow, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                // Jump Button
                Button(
                    onClick = { if (!isJumping && !isGameOver) isJumping = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = JoyElectricBlue),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.ArrowUpward, contentDescription = "Jump", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("JUMP", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Left / Right lane steer controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { if (playerLane > 0) playerLane -= 1 },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                ) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Left", tint = Color.White)
                }

                IconButton(
                    onClick = { if (playerLane < 2) playerLane += 1 },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                ) {
                    Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Right", tint = Color.White)
                }
            }

            // Game Over Overlay
            if (isGameOver) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "GAME OVER",
                            color = JoyCoralPink,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "Final Score: $score  ·  Coins: $coins",
                            color = Color.White,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                score = 0
                                coins = 0
                                obstacleY = -0.2f
                                isGameOver = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = JoyElectricBlue)
                        ) {
                            Text("Play Again", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
