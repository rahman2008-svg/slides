package com.example.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Slide
import com.example.data.SlideElement
import com.example.utils.SlideRenderer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: PresentationViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToPresent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activePresentation by viewModel.currentPresentation.collectAsStateWithLifecycle()
    val slides by viewModel.currentSlides.collectAsStateWithLifecycle()
    val activeIndex by viewModel.currentSlideIndex.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedElementId.collectAsStateWithLifecycle()

    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val audioStatus by viewModel.narrationStatus.collectAsStateWithLifecycle()

    var showElementAdder by remember { mutableStateOf(false) }
    var showBgCustomizer by remember { mutableStateOf(false) }

    val config = LocalConfiguration.current
    val isTablet = config.screenWidthDp >= 600

    val activeSlide = remember(slides, activeIndex) {
        if (activeIndex in slides.indices) slides[activeIndex] else null
    }

    val selectedElement = remember(activeSlide, selectedId) {
        activeSlide?.elements?.firstOrNull { it.id == selectedId }
    }

    // Permission launcher for voice notes
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startRecordingNarration(context)
        } else {
            Toast.makeText(context, "Microphone permission required for narration!", Toast.LENGTH_SHORT).show()
        }
    }

    if (activePresentation == null || activeSlide == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            activePresentation?.title ?: "Edit Slides",
                            maxLines = 1,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Slide ${activeIndex + 1} of ${slides.size}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.undo() }) {
                        Icon(Icons.Default.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = { viewModel.redo() }) {
                        Icon(Icons.Default.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = { onNavigateToPresent() }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Present Slideshow", tint = Color(0xFF10B981))
                    }
                    IconButton(onClick = { viewModel.exportActiveToPdf(context) }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Adaptive design: Left thumbnails rail on wide screens/tablets
            if (isTablet) {
                Column(
                    modifier = Modifier
                        .width(130.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Slides", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    
                    Box(modifier = Modifier.weight(1f)) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        ) {
                            slides.forEachIndexed { idx, slide ->
                                ThumbnailCard(
                                    slide = slide,
                                    index = idx,
                                    isSelected = idx == activeIndex,
                                    onClick = { viewModel.selectSlide(idx) }
                                )
                            }
                        }
                    }

                    // Slide controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = { viewModel.reorderSlideUp() }) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move Slide Up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.reorderSlideDown() }) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move Slide Down", modifier = Modifier.size(18.dp))
                        }
                    }

                    Button(
                        onClick = { viewModel.addSlide() },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontSize = 12.sp)
                    }
                }
            }

            // Main Editor workspace
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Audio Narration controller block
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (isRecording) Icons.Default.Mic else Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                if (audioStatus.isEmpty()) "Add offline voice narration to slide" else audioStatus,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!isRecording) {
                                IconButton(
                                    onClick = {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = "Record Voice", tint = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                IconButton(
                                    onClick = { viewModel.stopRecordingNarration() },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = "Stop recording", tint = MaterialTheme.colorScheme.error)
                                }
                            }

                            if (activeSlide.voiceNarrationPath != null) {
                                if (!isPlaying) {
                                    IconButton(
                                        onClick = { viewModel.startPlayingNarration() },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Play voice")
                                    }
                                } else {
                                    IconButton(
                                        onClick = { viewModel.stopPlayingNarration() },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Stop, contentDescription = "Stop playback")
                                    }
                                }
                            }
                        }
                    }
                }

                // 16:9 Presentation Canvas preview
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.777f) // Strict 16:9 Presentation Standard Ratio
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                ) {
                    val canvasWidth = constraints.maxWidth
                    val canvasHeight = constraints.maxHeight
                    val canvasWidthDp = with(LocalContext.current.resources.displayMetrics) {
                        canvasWidth / density
                    }
                    val canvasHeightDp = with(LocalContext.current.resources.displayMetrics) {
                        canvasHeight / density
                    }

                    // Render Slide background
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { viewModel.selectElement(null) },
                                    onDrag = { _, _ -> }
                                )
                            }
                            .clickable { viewModel.selectElement(null) }
                    ) {
                        // Drawing using custom Vector canvas engine
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            SlideRenderer.renderSlide(
                                canvas = drawContext.canvas.nativeCanvas,
                                slide = activeSlide,
                                width = size.width.toInt(),
                                height = size.height.toInt()
                            )
                        }

                        // Render dragging containers on top of the drawing
                        activeSlide.elements.forEach { element ->
                            val elX = (element.xPercent * canvasWidthDp).dp
                            val elY = (element.yPercent * canvasHeightDp).dp
                            val elW = (element.widthPercent * canvasWidthDp).dp
                            val elH = (element.heightPercent * canvasHeightDp).dp
                            val isSelected = element.id == selectedId

                            Box(
                                modifier = Modifier
                                    .offset(x = elX, y = elY)
                                    .size(width = elW, height = elH)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .pointerInput(element.id) {
                                        detectDragGestures(
                                            onDragStart = { viewModel.selectElement(element.id) },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val deltaXPercent = dragAmount.x / canvasWidth
                                                val deltaYPercent = dragAmount.y / canvasHeight
                                                val newXPercent = (element.xPercent + deltaXPercent).coerceIn(0f, 1f - element.widthPercent)
                                                val newYPercent = (element.yPercent + deltaYPercent).coerceIn(0f, 1f - element.heightPercent)
                                                viewModel.updateElement(element.copy(xPercent = newXPercent, yPercent = newYPercent))
                                            }
                                        )
                                    }
                                    .clickable { viewModel.selectElement(element.id) }
                            ) {
                                // Double headed scale handle in bottom right corner
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(16.dp)
                                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topStart = 6.dp))
                                            .pointerInput(element.id) {
                                                detectDragGestures { change, dragAmount ->
                                                    change.consume()
                                                    val deltaWPercent = dragAmount.x / canvasWidth
                                                    val deltaHPercent = dragAmount.y / canvasHeight
                                                    val newW = (element.widthPercent + deltaWPercent).coerceIn(0.05f, 1f - element.xPercent)
                                                    val newH = (element.heightPercent + deltaHPercent).coerceIn(0.02f, 1f - element.yPercent)
                                                    viewModel.updateElement(element.copy(widthPercent = newW, heightPercent = newH))
                                                }
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                // Phone/compact bottom thumbnails carousel
                if (!isTablet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = { viewModel.addSlide() }) {
                            Icon(Icons.Default.AddCircle, contentDescription = "Add Slide", tint = MaterialTheme.colorScheme.primary)
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(slides) { idx, slide ->
                                ThumbnailCard(
                                    slide = slide,
                                    index = idx,
                                    isSelected = idx == activeIndex,
                                    onClick = { viewModel.selectSlide(idx) }
                                )
                            }
                        }

                        IconButton(onClick = { viewModel.deleteSlide() }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Delete Active Slide", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                // Workspace Bottom Property Drawer Controls
                Box(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Core Buttons Panel
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showElementAdder = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PostAdd, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Insert Element")
                            }

                            Button(
                                onClick = { showBgCustomizer = true },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Icon(Icons.Default.Palette, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Background")
                            }
                        }

                        // Alignment Smart Tools
                        if (selectedId != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Smart Layout Alignment Tools", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TextButton(onClick = { viewModel.alignSelectedElement("CENTER_HORIZONTALLY") }) {
                                            Icon(Icons.Default.AlignHorizontalCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Center Horiz", fontSize = 11.sp)
                                        }
                                        TextButton(onClick = { viewModel.alignSelectedElement("CENTER_VERTICALLY") }) {
                                            Icon(Icons.Default.AlignVerticalCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Center Vert", fontSize = 11.sp)
                                        }
                                        TextButton(onClick = { viewModel.alignSelectedElement("SNAP_TO_GRID") }) {
                                            Icon(Icons.Default.Grid4x4, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Snap Grid", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        // Element Editing details contextually
                        AnimatedContent(
                            targetState = selectedElement,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "PropertyEditor"
                        ) { targetElement ->
                            if (targetElement != null) {
                                ElementPropertyEditorCard(
                                    element = targetElement,
                                    onUpdate = { viewModel.updateElement(it) },
                                    onDelete = { viewModel.deleteSelectedElement() }
                                )
                            } else {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .padding(16.dp)
                                            .fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Default.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "Tap any text, shape, or chart element inside the canvas above to resize, drag, or edit properties.",
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }

                        // Presenter notes field
                        OutlinedTextField(
                            value = activeSlide.presenterNotes,
                            onValueChange = { viewModel.updateActiveSlide(activeSlide.copy(presenterNotes = it)) },
                            label = { Text("Presenter Notes (shown during presentation mode)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }
        }
    }

    // --- BOTTOM DRAWERS / SHEETS DIALOGS ---

    // 1. Add Element Dialog
    if (showElementAdder) {
        AlertDialog(
            onDismissRequest = { showElementAdder = false },
            title = { Text("Insert Slide Element") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text("Select an element type to overlay on the active slide canvas:", style = MaterialTheme.typography.bodyMedium)
                    
                    // Element: TEXT
                    Button(
                        onClick = {
                            viewModel.addElement(SlideElement(type = "TEXT", text = "Tap to edit text", fontSize = 24f))
                            showElementAdder = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                    ) {
                        Icon(Icons.Default.TextFields, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Add Stylish Text Box")
                    }

                    // Element: Rectangle Shape
                    Button(
                        onClick = {
                            viewModel.addElement(SlideElement(type = "SHAPE", shapeType = "RECTANGLE", shapeColorHex = "#3B82F6"))
                            showElementAdder = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Rectangle, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Add Rectangle Shape")
                    }

                    // Element: Circle Shape
                    Button(
                        onClick = {
                            viewModel.addElement(SlideElement(type = "SHAPE", shapeType = "CIRCLE", shapeColorHex = "#EC4899", widthPercent = 0.2f, heightPercent = 0.2f))
                            showElementAdder = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Circle, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Add Circle Shape")
                    }

                    // Element: Arrow Shape
                    Button(
                        onClick = {
                            viewModel.addElement(SlideElement(type = "SHAPE", shapeType = "ARROW", shapeColorHex = "#10B981"))
                            showElementAdder = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ArrowRightAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Add Arrow Shape")
                    }

                    // Element: Line Shape
                    Button(
                        onClick = {
                            viewModel.addElement(SlideElement(type = "SHAPE", shapeType = "LINE", shapeColorHex = "#64748B"))
                            showElementAdder = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.HorizontalRule, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Add Custom Line")
                    }

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    // Element: BAR CHART
                    Button(
                        onClick = {
                            viewModel.addElement(SlideElement(type = "CHART", chartType = "BAR", chartColorHex = "#10B981", widthPercent = 0.6f, heightPercent = 0.4f))
                            showElementAdder = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Icon(Icons.Default.BarChart, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Add Column Bar Chart")
                    }

                    // Element: PIE CHART
                    Button(
                        onClick = {
                            viewModel.addElement(SlideElement(type = "CHART", chartType = "PIE", widthPercent = 0.4f, heightPercent = 0.4f))
                            showElementAdder = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6))
                    ) {
                        Icon(Icons.Default.PieChart, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Add Segment Pie Chart")
                    }

                    // Element: LINE CHART
                    Button(
                        onClick = {
                            viewModel.addElement(SlideElement(type = "CHART", chartType = "LINE", chartColorHex = "#F59E0B", widthPercent = 0.6f, heightPercent = 0.4f))
                            showElementAdder = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B))
                    ) {
                        Icon(Icons.Default.ShowChart, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Add Analytical Line Chart")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showElementAdder = false }) {
                    Text("Close")
                }
            }
        )
    }

    // 2. Background Customization Dialog
    if (showBgCustomizer) {
        AlertDialog(
            onDismissRequest = { showBgCustomizer = false },
            title = { Text("Customize Slide Background") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text("Select Background Type:")
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.updateActiveSlide(activeSlide.copy(backgroundType = "COLOR")) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activeSlide.backgroundType == "COLOR") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (activeSlide.backgroundType == "COLOR") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("Solid Color")
                        }
                        Button(
                            onClick = { viewModel.updateActiveSlide(activeSlide.copy(backgroundType = "GRADIENT")) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activeSlide.backgroundType == "GRADIENT") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (activeSlide.backgroundType == "GRADIENT") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("Gradient Fill")
                        }
                    }

                    if (activeSlide.backgroundType == "COLOR") {
                        Text("Preset Background Colors:")
                        val colors = listOf("#FFFFFF", "#F8FAFC", "#F1F5F9", "#FAF5FF", "#ECFDF5", "#FFFBEB", "#FEF2F2", "#0F172A", "#1E293B", "#311B92", "#006064", "#1B5E20")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            FlowRowPresetColors(
                                colors = colors,
                                onSelect = { viewModel.updateActiveSlide(activeSlide.copy(backgroundColorHex = it)) }
                            )
                        }

                        OutlinedTextField(
                            value = activeSlide.backgroundColorHex,
                            onValueChange = { viewModel.updateActiveSlide(activeSlide.copy(backgroundColorHex = it)) },
                            label = { Text("Custom Color Hex Code (e.g. #FFFFFF)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text("Preset Designer Gradients:")
                        
                        GradientPresetItem(title = "Aurora Sky", start = "#2193b0", end = "#6dd5ed") {
                            viewModel.updateActiveSlide(activeSlide.copy(backgroundGradientStart = "#2193b0", backgroundGradientEnd = "#6dd5ed"))
                        }
                        GradientPresetItem(title = "Crimson Twilight", start = "#ff007f", end = "#3f5efb") {
                            viewModel.updateActiveSlide(activeSlide.copy(backgroundGradientStart = "#ff007f", backgroundGradientEnd = "#3f5efb"))
                        }
                        GradientPresetItem(title = "Midnight Slate", start = "#0F2027", end = "#203A43") {
                            viewModel.updateActiveSlide(activeSlide.copy(backgroundGradientStart = "#0F2027", backgroundGradientEnd = "#203A43"))
                        }
                        GradientPresetItem(title = "Forest Emerald", start = "#11998e", end = "#38ef7d") {
                            viewModel.updateActiveSlide(activeSlide.copy(backgroundGradientStart = "#11998e", backgroundGradientEnd = "#38ef7d"))
                        }
                        GradientPresetItem(title = "Pastel Sunset", start = "#F3904F", end = "#3B4371") {
                            viewModel.updateActiveSlide(activeSlide.copy(backgroundGradientStart = "#F3904F", backgroundGradientEnd = "#3B4371"))
                        }
                    }

                    Divider()

                    Text("Slide Transition Animation Style:")
                    val transitions = listOf("FADE", "SLIDE", "ZOOM", "FLIP")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        transitions.forEach { style ->
                            val isSelected = activeSlide.transitionType == style
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.updateActiveSlide(activeSlide.copy(transitionType = style)) },
                                label = { Text(style) }
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBgCustomizer = false }) {
                    Text("Done")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRowPresetColors(colors: List<String>, onSelect: (String) -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            colors.forEach { colorStr ->
                val gColor = remember { Color(android.graphics.Color.parseColor(colorStr)) }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(gColor, CircleShape)
                        .border(1.dp, Color.Gray, CircleShape)
                        .clickable { onSelect(colorStr) }
                )
            }
        }
    }
}

@Composable
fun GradientPresetItem(title: String, start: String, end: String, onClick: () -> Unit) {
    val bStart = remember { Color(android.graphics.Color.parseColor(start)) }
    val bEnd = remember { Color(android.graphics.Color.parseColor(end)) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.horizontalGradient(colors = listOf(bStart, bEnd)))
            .clickable { onClick() }
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Icon(Icons.Default.Done, contentDescription = null, tint = Color.White)
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
fun ThumbnailCard(
    slide: Slide,
    index: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .width(110.dp)
            .height(72.dp)
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                SlideRenderer.renderSlide(
                    canvas = drawContext.canvas.nativeCanvas,
                    slide = slide,
                    width = size.width.toInt(),
                    height = size.height.toInt()
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(topEnd = 6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("${index + 1}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ElementPropertyEditorCard(
    element: SlideElement,
    onUpdate: (SlideElement) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        when (element.type) {
                            "TEXT" -> Icons.Default.TextFields
                            "CHART" -> Icons.Default.BarChart
                            else -> Icons.Default.Category
                        },
                        contentDescription = null
                    )
                    Text("Properties: ${element.type}", fontWeight = FontWeight.Bold)
                }

                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete element", tint = MaterialTheme.colorScheme.error)
                }
            }

            when (element.type) {
                "TEXT" -> {
                    OutlinedTextField(
                        value = element.text,
                        onValueChange = { onUpdate(element.copy(text = it)) },
                        label = { Text("Text Content") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Font Size: ${element.fontSize.toInt()}sp", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = element.fontSize,
                            onValueChange = { onUpdate(element.copy(fontSize = it)) },
                            valueRange = 10f..72f,
                            modifier = Modifier.width(160.dp)
                        )
                    }

                    // Bold, Italic, Underline text toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconToggleButton(
                            checked = element.isBold,
                            onCheckedChange = { onUpdate(element.copy(isBold = it)) }
                        ) {
                            Icon(Icons.Default.FormatBold, contentDescription = "Bold", tint = if (element.isBold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                        IconToggleButton(
                            checked = element.isItalic,
                            onCheckedChange = { onUpdate(element.copy(isItalic = it)) }
                        ) {
                            Icon(Icons.Default.FormatItalic, contentDescription = "Italic", tint = if (element.isItalic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                        IconToggleButton(
                            checked = element.isUnderline,
                            onCheckedChange = { onUpdate(element.copy(isUnderline = it)) }
                        ) {
                            Icon(Icons.Default.FormatUnderlined, contentDescription = "Underline", tint = if (element.isUnderline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                        IconToggleButton(
                            checked = element.hasBullet,
                            onCheckedChange = { onUpdate(element.copy(hasBullet = it)) }
                        ) {
                            Icon(Icons.Default.FormatListBulleted, contentDescription = "Bullet", tint = if (element.hasBullet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    // Alignment
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Align: ", style = MaterialTheme.typography.bodySmall)
                        val alignments = listOf("LEFT", "CENTER", "RIGHT")
                        alignments.forEach { align ->
                            FilterChip(
                                selected = element.alignment == align,
                                onClick = { onUpdate(element.copy(alignment = align)) },
                                label = { Text(align) }
                            )
                        }
                    }

                    // Text Colors
                    Text("Text Color Preset:", style = MaterialTheme.typography.bodySmall)
                    val fontColors = listOf("#000000", "#1E293B", "#FFFFFF", "#3B82F6", "#EC4899", "#10B981", "#F59E0B", "#D97706")
                    FlowRowPresetColors(
                        colors = fontColors,
                        onSelect = { onUpdate(element.copy(textColorHex = it)) }
                    )
                }

                "SHAPE" -> {
                    // Shape type selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Type: ", style = MaterialTheme.typography.bodySmall)
                        val shapes = listOf("RECTANGLE", "CIRCLE", "ARROW", "LINE")
                        shapes.forEach { shape ->
                            FilterChip(
                                selected = element.shapeType == shape,
                                onClick = { onUpdate(element.copy(shapeType = shape)) },
                                label = { Text(shape) }
                            )
                        }
                    }

                    // Fill vs Stroke
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Filled Color Shape", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = element.shapeFill,
                            onCheckedChange = { onUpdate(element.copy(shapeFill = it)) }
                        )
                    }

                    // Shape Colors
                    Text("Shape Preset Color:", style = MaterialTheme.typography.bodySmall)
                    val shapeColors = listOf("#3B82F6", "#EC4899", "#10B981", "#F59E0B", "#EF4444", "#6366F1", "#94A3B8", "#000000")
                    FlowRowPresetColors(
                        colors = shapeColors,
                        onSelect = { onUpdate(element.copy(shapeColorHex = it)) }
                    )
                }

                "CHART" -> {
                    // Chart Type Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Chart: ", style = MaterialTheme.typography.bodySmall)
                        val chartTypes = listOf("BAR", "PIE", "LINE")
                        chartTypes.forEach { chart ->
                            FilterChip(
                                selected = element.chartType == chart,
                                onClick = { onUpdate(element.copy(chartType = chart)) },
                                label = { Text(chart) }
                            )
                        }
                    }

                    // Edit values list
                    Text("Modify Data Values (Comma separated integers):", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = element.chartValues.map { it.toInt() }.joinToString(", "),
                        onValueChange = { inputStr ->
                            try {
                                val parsed = inputStr.split(",").map { it.trim().toFloatOrNull() ?: 10f }
                                if (parsed.isNotEmpty()) {
                                    onUpdate(element.copy(chartValues = parsed))
                                }
                            } catch (e: Exception) { }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Modify Labels (Comma separated texts):", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = element.chartLabels.joinToString(", "),
                        onValueChange = { inputStr ->
                            val parsed = inputStr.split(",").map { it.trim() }
                            if (parsed.isNotEmpty()) {
                                onUpdate(element.copy(chartLabels = parsed))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Color
                    Text("Chart Primary Theme Color:", style = MaterialTheme.typography.bodySmall)
                    val chartColors = listOf("#10B981", "#3B82F6", "#F59E0B", "#EC4899", "#8B5CF6", "#EF4444")
                    FlowRowPresetColors(
                        colors = chartColors,
                        onSelect = { onUpdate(element.copy(chartColorHex = it)) }
                    )
                }
            }
        }
    }
}
