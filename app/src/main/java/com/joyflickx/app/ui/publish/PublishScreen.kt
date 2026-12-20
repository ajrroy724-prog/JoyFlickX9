package com.joyflickx.app.ui.publish

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.joyflickx.app.data.JoyflickxRepository
import com.joyflickx.app.ui.components.ClayButton
import com.joyflickx.app.ui.components.ClayCard
import com.joyflickx.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishScreen(
    onDismiss: () -> Unit,
    onPublished: () -> Unit
) {
    var uploadKind by remember { mutableStateOf("Short") } // Short, Long Video, Flick Tale
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var hashtags by remember { mutableStateOf("#joyflickx #shorts") }
    var category by remember { mutableStateOf("Entertainment") }
    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var isPublishing by remember { mutableStateOf(false) }

    // Modern Google Play compliant Photo/Video Picker
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        selectedMediaUri = uri
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create & Publish", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("publish_back_button")) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Kind Selector Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Short", "Long Video", "Flick Tale").forEach { kind ->
                    val isSelected = kind == uploadKind
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) JoyElectricBlue else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                uploadKind = kind
                                hashtags = if (kind == "Short") "#joyflickx #shorts" else "#creator #video"
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = kind,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Media Picker Surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .clickable {
                        mediaPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                    .testTag("select_media_button"),
                contentAlignment = Alignment.Center
            ) {
                if (selectedMediaUri != null) {
                    AsyncImage(
                        model = selectedMediaUri,
                        contentDescription = "Selected Media",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = "Add Media",
                            tint = JoyElectricBlue,
                            modifier = Modifier.size(42.dp)
                        )
                        Text(
                            text = "Tap to choose video or photo",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Zero-permission Android Media Picker",
                            color = JoySlate,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Form Inputs
            if (uploadKind != "Flick Tale") {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    placeholder = { Text("Give your video an engaging title") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_title_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Caption") },
                placeholder = { Text("What's this Flick about?") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_caption_input"),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = hashtags,
                onValueChange = { hashtags = it },
                label = { Text("Hashtags") },
                placeholder = { Text("#joyflickx #gaming #shorts") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Submit Button
            ClayButton(
                text = if (isPublishing) "Publishing to Joyflickx..." else "Publish Now",
                onClick = {
                    isPublishing = true
                    when (uploadKind) {
                        "Short" -> JoyflickxRepository.publishShort(
                            title = if (title.isBlank()) "My New Short" else title,
                            caption = caption,
                            hashtags = hashtags,
                            category = category,
                            mediaUri = selectedMediaUri?.toString()
                        )
                        "Long Video" -> JoyflickxRepository.publishLongVideo(
                            title = if (title.isBlank()) "My Long Video" else title,
                            caption = caption,
                            hashtags = hashtags,
                            category = category,
                            mediaUri = selectedMediaUri?.toString()
                        )
                        "Flick Tale" -> JoyflickxRepository.publishStory(
                            caption = caption,
                            mediaUri = selectedMediaUri?.toString()
                        )
                    }
                    onPublished()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_submit_button"),
                enabled = !isPublishing
            )
        }
    }
}
