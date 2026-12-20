# JOYFLICKX (Android Edition)

JOYFLICKX is a modern social media, short-video, Flick Tales, and interactive gaming platform engineered with Kotlin and Jetpack Compose.

## Key Features

- **Home Feed**: Curated long-form and spotlight videos, creator stories carousel, category filters, and quick gaming highlights.
- **Shorts Feed**: High-performance vertical video player using Media3 ExoPlayer with gesture controls, comments bottom sheet, creator attribution, like/save actions, and sound tags.
- **Watch Theater**: Long-form video player with resolution controls, creator subscriber channel row, engagement metrics, and suggested videos.
- **Snap Camera & AR Lens Studio**: CameraX integration with live facial filters, 3D overlays (HUD Visors, Golden Hour, Radiant Glow), photo/video snap capture, and quick Flick Tale sharing.
- **Playable 26 Studio Mini-Games**: Interactive in-engine games catalog including a live playable Canvas arcade runner (*Neon Rush Runner*) with swipe controls, obstacles, coin pickups, and high score tracking.
- **Chat & WebRTC Calling**: Direct messaging, group chats, live poll cards with real-time voting, and audio/video calling overlay with active mute and video toggles.
- **Creator Profile & Analytics**: Channel statistics (Followers, Following, Flicks), multi-tab layout (Shorts, Videos, Channel Performance Analytics, Saved Bookmarks), and Settings.
- **Media Creation & Publishing**: Modern Android Photo & Video Picker (zero-permission compliant) with title, caption, hashtags, and category tagging.

## Architecture

- **UI Framework**: Jetpack Compose with Material Design 3 (M3).
- **Video Engine**: AndroidX Media3 ExoPlayer (`1.5.1`).
- **Camera Engine**: AndroidX CameraX (`1.4.1`).
- **State & Data**: Unidirectional data flow with Kotlin Coroutines and StateFlow.
- **Language**: Kotlin 2.1.10, Java 21, Android SDK 35/36.
