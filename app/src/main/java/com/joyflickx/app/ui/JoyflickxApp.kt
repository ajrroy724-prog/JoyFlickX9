package com.joyflickx.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joyflickx.app.ui.camera.SnapCameraScreen
import com.joyflickx.app.ui.chat.ChatScreen
import com.joyflickx.app.ui.games.GamesScreen
import com.joyflickx.app.ui.home.HomeScreen
import com.joyflickx.app.ui.lenses.LensExplorerScreen
import com.joyflickx.app.ui.profile.ProfileScreen
import com.joyflickx.app.ui.publish.PublishScreen
import com.joyflickx.app.ui.search.SearchScreen
import com.joyflickx.app.ui.shorts.ShortsScreen
import com.joyflickx.app.ui.theme.*
import com.joyflickx.app.ui.watch.WatchScreen

enum class MainNavTab {
    HOME,
    SHORTS,
    CREATE,
    GAMES,
    CHAT,
    PROFILE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoyflickxApp() {
    var currentTab by remember { mutableStateOf(MainNavTab.HOME) }
    var activeWatchVideoId by remember { mutableStateOf<Long?>(null) }
    var isCameraOpen by remember { mutableStateOf(false) }
    var cameraInitialLensId by remember { mutableStateOf<String?>(null) }
    var isPublishOpen by remember { mutableStateOf(false) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var isLensExplorerOpen by remember { mutableStateOf(false) }

    // Handle system back navigation
    val currentWatchId = activeWatchVideoId
    if (currentWatchId != null) {
        BackHandler { activeWatchVideoId = null }
        WatchScreen(
            videoId = currentWatchId,
            onBack = { activeWatchVideoId = null },
            onOpenRelatedVideo = { id -> activeWatchVideoId = id }
        )
        return
    }

    if (isCameraOpen) {
        BackHandler { isCameraOpen = false }
        SnapCameraScreen(
            initialLensId = cameraInitialLensId,
            onClose = { isCameraOpen = false },
            onSnapCaptured = { /* snap captured */ isCameraOpen = false }
        )
        return
    }

    if (isPublishOpen) {
        BackHandler { isPublishOpen = false }
        PublishScreen(
            onDismiss = { isPublishOpen = false },
            onPublished = { isPublishOpen = false }
        )
        return
    }

    if (isSearchOpen) {
        BackHandler { isSearchOpen = false }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Search") },
                    navigationIcon = {
                        IconButton(onClick = { isSearchOpen = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                )
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                SearchScreen(
                    onOpenVideo = { videoId ->
                        isSearchOpen = false
                        activeWatchVideoId = videoId
                    }
                )
            }
        }
        return
    }

    if (isLensExplorerOpen) {
        BackHandler { isLensExplorerOpen = false }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("AR Lens Studio") },
                    navigationIcon = {
                        IconButton(onClick = { isLensExplorerOpen = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                )
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                LensExplorerScreen(
                    onTryLensInCamera = { lensId ->
                        isLensExplorerOpen = false
                        cameraInitialLensId = lensId
                        isCameraOpen = true
                    }
                )
            }
        }
        return
    }

    Scaffold(
        topBar = {
            if (currentTab != MainNavTab.SHORTS) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "JOYFLICKX",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                letterSpacing = 1.sp,
                                color = JoyElectricBlue
                            )
                        }
                    },
                    actions = {
                        // Lens Explorer Shortcut
                        IconButton(onClick = { isLensExplorerOpen = true }) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AR Lenses",
                                tint = JoyElectricBlue
                            )
                        }

                        // Camera Shortcut
                        IconButton(onClick = {
                            cameraInitialLensId = null
                            isCameraOpen = true
                        }) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Camera",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Search Shortcut
                        IconButton(onClick = { isSearchOpen = true }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        bottomBar = {
            JoyflickxBottomBar(
                currentTab = currentTab,
                onSelectTab = { tab ->
                    if (tab == MainNavTab.CREATE) {
                        isPublishOpen = true
                    } else {
                        currentTab = tab
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MainNavTab.HOME -> {
                    HomeScreen(
                        onOpenVideo = { id -> activeWatchVideoId = id },
                        onOpenStory = { /* Open story */ },
                        onNavigateToCamera = {
                            cameraInitialLensId = null
                            isCameraOpen = true
                        },
                        onNavigateToGames = { currentTab = MainNavTab.GAMES }
                    )
                }
                MainNavTab.SHORTS -> {
                    ShortsScreen(
                        onNavigateToCamera = {
                            cameraInitialLensId = null
                            isCameraOpen = true
                        }
                    )
                }
                MainNavTab.CREATE -> Unit
                MainNavTab.GAMES -> {
                    GamesScreen()
                }
                MainNavTab.CHAT -> {
                    ChatScreen()
                }
                MainNavTab.PROFILE -> {
                    ProfileScreen(
                        onOpenVideo = { id -> activeWatchVideoId = id }
                    )
                }
            }
        }
    }
}

@Composable
private fun JoyflickxBottomBar(
    currentTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit
) {
    val isDarkBackground = currentTab == MainNavTab.SHORTS

    NavigationBar(
        containerColor = if (isDarkBackground) Color.Black.copy(alpha = 0.95f) else MaterialTheme.colorScheme.surface,
        contentColor = if (isDarkBackground) Color.White else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .navigationBarsPadding()
            .shadow(if (isDarkBackground) 0.dp else 8.dp)
            .testTag("joyflickx_bottom_navigation")
    ) {
        // Home
        NavigationBarItem(
            selected = currentTab == MainNavTab.HOME,
            onClick = { onSelectTab(MainNavTab.HOME) },
            icon = {
                Icon(
                    imageVector = if (currentTab == MainNavTab.HOME) Icons.Default.Home else Icons.Default.Home,
                    contentDescription = "Home"
                )
            },
            label = { Text("Home", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = JoyElectricBlue,
                selectedTextColor = JoyElectricBlue,
                indicatorColor = Color.Transparent
            )
        )

        // Shorts
        NavigationBarItem(
            selected = currentTab == MainNavTab.SHORTS,
            onClick = { onSelectTab(MainNavTab.SHORTS) },
            icon = {
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = "Shorts"
                )
            },
            label = { Text("Shorts", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = JoyElectricBlue,
                selectedTextColor = JoyElectricBlue,
                indicatorColor = Color.Transparent
            )
        )

        // Create Center Button (+)
        NavigationBarItem(
            selected = false,
            onClick = { onSelectTab(MainNavTab.CREATE) },
            icon = {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(JoyElectricBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            label = null,
            colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent)
        )

        // Games
        NavigationBarItem(
            selected = currentTab == MainNavTab.GAMES,
            onClick = { onSelectTab(MainNavTab.GAMES) },
            icon = {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = "Games"
                )
            },
            label = { Text("Games", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = JoyElectricBlue,
                selectedTextColor = JoyElectricBlue,
                indicatorColor = Color.Transparent
            )
        )

        // Chat
        NavigationBarItem(
            selected = currentTab == MainNavTab.CHAT,
            onClick = { onSelectTab(MainNavTab.CHAT) },
            icon = {
                Icon(
                    imageVector = Icons.Default.ChatBubble,
                    contentDescription = "Chat"
                )
            },
            label = { Text("Chat", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = JoyElectricBlue,
                selectedTextColor = JoyElectricBlue,
                indicatorColor = Color.Transparent
            )
        )

        // Profile
        NavigationBarItem(
            selected = currentTab == MainNavTab.PROFILE,
            onClick = { onSelectTab(MainNavTab.PROFILE) },
            icon = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile"
                )
            },
            label = { Text("Profile", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = JoyElectricBlue,
                selectedTextColor = JoyElectricBlue,
                indicatorColor = Color.Transparent
            )
        )
    }
}
