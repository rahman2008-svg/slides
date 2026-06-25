package com.example.ui

import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.utils.SlideRenderer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Simple structure to represent a laser pointer dot with life opacity
data class LaserPoint(val position: Offset, val timestamp: Long = System.currentTimeMillis())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresenterScreen(
    viewModel: PresentationViewModel,
    onClosePresentation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val slides by viewModel.currentSlides.collectAsStateWithLifecycle()
    val activeIndex by viewModel.currentSlideIndex.collectAsStateWithLifecycle()
    val isPlayingVoice by viewModel.isPlaying.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()

    // 16:9 Slide navigation direction tracking for swipe/slide animations
    var isNextDirection by remember { mutableStateOf(true) }

    // Laser pointer points
    var laserPoints by remember { mutableStateOf(listOf<LaserPoint>()) }
    var isLaserActive by remember { mutableStateOf(false) }

    // Presenter Sheet toggles
    var showPresenterSheet by remember { mutableStateOf(false) }

    // Slideshow Auto Play system
    var isAutoPlayActive by remember { mutableStateOf(false) }
    var autoPlayDelaySeconds by remember { mutableStateOf(5) }

    // Presenter Timer (Chronometer elapsed time clock)
    var presentationTimeSeconds by remember { mutableStateOf(0) }
    var isTimerRunning by remember { mutableStateOf(true) }

    val activeSlide = remember(slides, activeIndex) {
        if (activeIndex in slides.indices) slides[activeIndex] else null
    }

    // Decay loop for Laser Pointer Trail (fades out points older than 1.5 seconds)
    LaunchedEffect(isLaserActive) {
        while (true) {
            delay(50)
            val now = System.currentTimeMillis()
            laserPoints = laserPoints.filter { now - it.timestamp < 1200 }
        }
    }

    // Chronometer clock counting up
    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning) {
            delay(1000)
            presentationTimeSeconds++
        }
    }

    // Slideshow Auto Play countdown
    LaunchedEffect(isAutoPlayActive, activeIndex) {
        if (isAutoPlayActive) {
            delay(autoPlayDelaySeconds * 1000L)
            if (activeIndex < slides.size - 1) {
                isNextDirection = true
                viewModel.selectSlide(activeIndex + 1)
            } else {
                // Wrap around at the end
                isNextDirection = true
                viewModel.selectSlide(0)
            }
        }
    }

    // Autoplay voice narration upon entering a slide if recorded
    LaunchedEffect(activeIndex) {
        delay(200)
        activeSlide?.voiceNarrationPath?.let {
            viewModel.startPlayingNarration()
        }
    }

    if (slides.isEmpty() || activeSlide == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No slides to display. Back to editor.")
        }
        return
    }

    // Format current presentation elapsed time to MM:SS
    val formattedTime = remember(presentationTimeSeconds) {
        val mins = presentationTimeSeconds / 60
        val secs = presentationTimeSeconds % 60
        String.format("%02d:%02d", mins, secs)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Immersive Slide Screen displaying active item with multi-style Transitions
        AnimatedContent(
            targetState = activeSlide,
            transitionSpec = {
                val transitionType = targetState.transitionType
                when (transitionType) {
                    "SLIDE" -> {
                        if (isNextDirection) {
                            slideInHorizontally(animationSpec = tween(500), initialOffsetX = { it }) + fadeIn() togetherWith
                                    slideOutHorizontally(animationSpec = tween(500), targetOffsetX = { -it }) + fadeOut()
                        } else {
                            slideInHorizontally(animationSpec = tween(500), initialOffsetX = { -it }) + fadeIn() togetherWith
                                    slideOutHorizontally(animationSpec = tween(500), targetOffsetX = { it }) + fadeOut()
                        }
                    }
                    "ZOOM" -> {
                        scaleIn(animationSpec = tween(600), initialScale = 0.7f) + fadeIn() togetherWith
                                scaleOut(animationSpec = tween(600), targetScale = 1.3f) + fadeOut()
                    }
                    "FLIP" -> {
                        slideInVertically(animationSpec = tween(500), initialOffsetY = { it }) + fadeIn() togetherWith
                                slideOutVertically(animationSpec = tween(500), targetOffsetY = { -it }) + fadeOut()
                    }
                    else -> { // "FADE" (Default)
                        fadeIn(animationSpec = tween(450)) togetherWith fadeOut(animationSpec = tween(450))
                    }
                }
            },
            label = "SlideTransition"
        ) { animatedSlide ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { },
                            onDragEnd = { },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (isLaserActive) {
                                    // Record points relative to screen pixels
                                    laserPoints = laserPoints + LaserPoint(change.position)
                                } else {
                                    // Detect horizontal swipe gestures for navigation (legacy/manual control)
                                    if (dragAmount.x < -30f) {
                                        // Swipe Left -> Next Slide
                                        if (activeIndex < slides.size - 1) {
                                            isNextDirection = true
                                            viewModel.selectSlide(activeIndex + 1)
                                        }
                                    } else if (dragAmount.x > 30f) {
                                        // Swipe Right -> Prev Slide
                                        if (activeIndex > 0) {
                                            isNextDirection = false
                                            viewModel.selectSlide(activeIndex - 1)
                                        }
                                    }
                                }
                            }
                        )
                    }
            ) {
                // Vector canvas rendering engine
                Canvas(modifier = Modifier.fillMaxSize()) {
                    SlideRenderer.renderSlide(
                        canvas = drawContext.canvas.nativeCanvas,
                        slide = animatedSlide,
                        width = size.width.toInt(),
                        height = size.height.toInt()
                    )
                }

                // Glowing Laser pointer trail drawing layer
                if (isLaserActive) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val now = System.currentTimeMillis()
                        laserPoints.forEach { pt ->
                            val elapsed = now - pt.timestamp
                            val opacity = (1f - (elapsed / 1200f)).coerceIn(0f, 1f)
                            if (opacity > 0f) {
                                drawCircle(
                                    color = Color.Red.copy(alpha = opacity),
                                    radius = 16f,
                                    center = pt.position
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = opacity * 0.8f),
                                    radius = 6f,
                                    center = pt.position
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating immersive overlay controls (Hides or reveals translucently)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Close fullscreen slideshow
            FilledIconButton(
                onClick = onClosePresentation,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.Black.copy(alpha = 0.6f), contentColor = Color.White)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Exit Slideshow")
            }

            // Laser Pointer Switcher
            FilledIconButton(
                onClick = {
                    isLaserActive = !isLaserActive
                    if (isLaserActive) {
                        Toast.makeText(context, "Laser pointer active! Drag your finger on slide.", Toast.LENGTH_SHORT).show()
                    }
                    laserPoints = emptyList()
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isLaserActive) Color.Red else Color.Black.copy(alpha = 0.6f),
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Gesture, contentDescription = "Toggle Laser Pointer")
            }

            // Presenter notes sliding sheet trigger
            FilledIconButton(
                onClick = { showPresenterSheet = !showPresenterSheet },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.Black.copy(alpha = 0.6f), contentColor = Color.White)
            ) {
                Icon(Icons.Default.Description, contentDescription = "View Presenter Notes")
            }

            // Slide Voice Playback Manual Trigger
            if (activeSlide.voiceNarrationPath != null) {
                FilledIconButton(
                    onClick = {
                        if (isPlayingVoice) viewModel.stopPlayingNarration() else viewModel.startPlayingNarration()
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isPlayingVoice) Color(0xFF10B981) else Color.Black.copy(alpha = 0.6f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(if (isPlayingVoice) Icons.Default.VolumeUp else Icons.Default.VolumeMute, contentDescription = "Voice narration")
                }
            }
        }

        // Bottom horizontal manual arrows slide switcher and slide progress
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledIconButton(
                onClick = {
                    if (activeIndex > 0) {
                        isNextDirection = false
                        viewModel.selectSlide(activeIndex - 1)
                    }
                },
                enabled = activeIndex > 0,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.Black.copy(alpha = 0.5f), contentColor = Color.White)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Prev Slide")
            }

            // Slide count status bubble
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    "Slide ${activeIndex + 1} / ${slides.size}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            FilledIconButton(
                onClick = {
                    if (activeIndex < slides.size - 1) {
                        isNextDirection = true
                        viewModel.selectSlide(activeIndex + 1)
                    }
                },
                enabled = activeIndex < slides.size - 1,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.Black.copy(alpha = 0.5f), contentColor = Color.White)
            ) {
                Icon(Icons.Default.ArrowForward, contentDescription = "Next Slide")
            }
        }

        // --- Presenter Notes Bottom Sheet ---
        if (showPresenterSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { showPresenterSheet = false }
            ) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.42f)
                        .clickable(enabled = false) {}, // Prevent dismiss click inside sheet
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxSize()
                    ) {
                        // Sheet Header: Chronometer clock & close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    "Elapsed: $formattedTime",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { isTimerRunning = !isTimerRunning },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        if (isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { presentationTimeSeconds = 0 },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }

                            IconButton(onClick = { showPresenterSheet = false }) {
                                Icon(Icons.Default.ExpandMore, contentDescription = "Dismiss Sheet")
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 8.dp))

                        // Slideshow Autoplay parameters
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Autoplay Slideshow", fontSize = 12.sp)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TextButton(
                                    onClick = { autoPlayDelaySeconds = maxOf(3, autoPlayDelaySeconds - 1) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Text("-")
                                }
                                Text("${autoPlayDelaySeconds}s", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                TextButton(
                                    onClick = { autoPlayDelaySeconds = minOf(30, autoPlayDelaySeconds + 1) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Text("+")
                                }
                                Switch(
                                    checked = isAutoPlayActive,
                                    onCheckedChange = { isAutoPlayActive = it },
                                    modifier = Modifier.scaleScaleHelper(0.75f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Active Presenter notes text body
                        Text("Active Slide Notes:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                if (activeSlide.presenterNotes.trim().isEmpty()) {
                                    "No speaker notes written for Slide ${activeIndex + 1}. Write notes inside the slide editor!"
                                } else {
                                    activeSlide.presenterNotes
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (activeSlide.presenterNotes.trim().isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

// Inline helper extension for scaling elements easily in Compose
@Composable
fun Modifier.scaleScaleHelper(scale: Float): Modifier = this.then(
    Modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout((placeable.width * scale).toInt(), (placeable.height * scale).toInt()) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
            }
        }
    }
)
