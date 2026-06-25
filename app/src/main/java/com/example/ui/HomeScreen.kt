package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PresentationEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: PresentationViewModel,
    onNavigateToEditor: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val presentations by viewModel.allPresentations.collectAsStateWithLifecycle()
    val exportStatus by viewModel.exportStatus.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedTemplateForCreation by remember { mutableStateOf("default") }
    var newProjectTitle by remember { mutableStateOf("") }

    // Dialog flags for project options
    var showRenameDialog by remember { mutableStateOf<PresentationEntity?>(null) }
    var showLockDialog by remember { mutableStateOf<PresentationEntity?>(null) }
    var showUnlockVerifyDialog by remember { mutableStateOf<PresentationEntity?>(null) }
    
    // Auth PIN states
    var pinCodeInput by remember { mutableStateOf("") }
    var renameTitleInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }

    // Toast export status changes
    LaunchedEffect(exportStatus) {
        exportStatus?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearExportStatus()
        }
    }

    val filteredPresentations = presentations.filter {
        it.title.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            "NexSlides",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 28.sp
                        )
                        Text(
                            "Offline Presentation Maker",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            Toast.makeText(context, "Fully offline app mode active ✔", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Default.CloudOff, contentDescription = "Offline First", tint = Color(0xFF10B981))
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    selectedTemplateForCreation = "default"
                    newProjectTitle = "Untitled Presentation"
                    showCreateDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create presentation")
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding(),
                bottom = 100.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Welcome developer credits banner
            item {
                AboutDeveloperCard()
            }

            // Quick-start Pre-built Templates
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Quick-Start Pre-built Templates",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        item {
                            TemplateItem(
                                title = "Blank Slide",
                                subtitle = "Clean Starter",
                                icon = Icons.Default.InsertDriveFile,
                                startColor = "#3B82F6",
                                endColor = "#1D4ED8"
                            ) {
                                selectedTemplateForCreation = "default"
                                newProjectTitle = "My New Presentation"
                                showCreateDialog = true
                            }
                        }
                        item {
                            TemplateItem(
                                title = "Education",
                                subtitle = "Smart Lesson",
                                icon = Icons.Default.School,
                                startColor = "#F59E0B",
                                endColor = "#D97706"
                            ) {
                                selectedTemplateForCreation = "education"
                                newProjectTitle = "Educational Course Module"
                                showCreateDialog = true
                            }
                        }
                        item {
                            TemplateItem(
                                title = "Business QBR",
                                subtitle = "Corporate KPI",
                                icon = Icons.Default.BusinessCenter,
                                startColor = "#0F172A",
                                endColor = "#1E293B"
                            ) {
                                selectedTemplateForCreation = "business"
                                newProjectTitle = "Quarterly Business Strategy"
                                showCreateDialog = true
                            }
                        }
                        item {
                            TemplateItem(
                                title = "Resume / CV",
                                subtitle = "Portfolio Card",
                                icon = Icons.Default.ContactPage,
                                startColor = "#8B5CF6",
                                endColor = "#6D28D9"
                            ) {
                                selectedTemplateForCreation = "resume"
                                newProjectTitle = "Professional Presentation Portfolio"
                                showCreateDialog = true
                            }
                        }
                        item {
                            TemplateItem(
                                title = "Pitch Deck",
                                subtitle = "TAM/SAM Chart",
                                icon = Icons.Default.EmojiPeople,
                                startColor = "#EC4899",
                                endColor = "#DB2777"
                            ) {
                                selectedTemplateForCreation = "pitch_deck"
                                newProjectTitle = "NexVora Project Pitch Deck"
                                showCreateDialog = true
                            }
                        }
                        item {
                            TemplateItem(
                                title = "Annual Report",
                                subtitle = "Line Projections",
                                icon = Icons.Default.Assessment,
                                startColor = "#10B981",
                                endColor = "#059669"
                            ) {
                                selectedTemplateForCreation = "report"
                                newProjectTitle = "Annual Operations Performance"
                                showCreateDialog = true
                            }
                        }
                    }
                }
            }

            // Search and Heading
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Your Saved Presentations",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search presentation titles...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Presentations list / empty state
            if (filteredPresentations.isEmpty()) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp)
                    ) {
                        Icon(
                            Icons.Default.Slideshow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No Presentations Found",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Tap the floating button or a pre-built template to start creating offline slides!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else {
                items(filteredPresentations, key = { it.id }) { item ->
                    PresentationCard(
                        entity = item,
                        onCardClick = {
                            if (item.pinCode != null) {
                                showUnlockVerifyDialog = item
                                pinCodeInput = ""
                            } else {
                                onNavigateToEditor(item.id)
                            }
                        },
                        onRename = {
                            renameTitleInput = item.title
                            showRenameDialog = item
                        },
                        onDuplicate = {
                            viewModel.duplicatePresentation(item)
                            Toast.makeText(context, "Presentation duplicated!", Toast.LENGTH_SHORT).show()
                        },
                        onToggleLock = {
                            newPinInput = item.pinCode ?: ""
                            showLockDialog = item
                        },
                        onDelete = {
                            viewModel.deletePresentation(item.id)
                            Toast.makeText(context, "Presentation deleted!", Toast.LENGTH_SHORT).show()
                        },
                        onExportPdf = {
                            viewModel.loadPresentation(item.id)
                            viewModel.exportActiveToPdf(context)
                        },
                        onExportImages = {
                            viewModel.loadPresentation(item.id)
                            viewModel.exportActiveToImages(context)
                        }
                    )
                }
            }

            // Footer Credits
            item {
                FooterBrandingSection()
            }
        }
    }

    // --- DIALOGS ---

    // 1. Create Presentation Dialog
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Presentation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Give your presentation a title. Slides will be generated with responsive templates completely offline.")
                    OutlinedTextField(
                        value = newProjectTitle,
                        onValueChange = { newProjectTitle = it },
                        label = { Text("Presentation Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newProjectTitle.trim().isNotEmpty()) {
                            viewModel.createPresentation(newProjectTitle.trim(), selectedTemplateForCreation)
                            showCreateDialog = false
                            // Find the newly generated id from Flow and load it inside EditorScreen
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 2. Rename Presentation Dialog
    showRenameDialog?.let { entity ->
        AlertDialog(
            onDismissRequest = { showRenameDialog = null },
            title = { Text("Rename Presentation") },
            text = {
                OutlinedTextField(
                    value = renameTitleInput,
                    onValueChange = { renameTitleInput = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameTitleInput.trim().isNotEmpty()) {
                            viewModel.renamePresentation(entity.id, renameTitleInput.trim())
                            showRenameDialog = null
                        }
                    }
                ) {
                    Text("Rename")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 3. Lock PIN Setup Dialog
    showLockDialog?.let { entity ->
        AlertDialog(
            onDismissRequest = { showLockDialog = null },
            title = { Text(if (entity.pinCode == null) "Set PIN Lock" else "Modify/Remove PIN Lock") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter a 4-digit PIN lock code to protect this project slide deck from unauthorized eyes.")
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 4) newPinInput = it },
                        label = { Text("4-digit PIN Code") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (entity.pinCode != null) {
                        Button(
                            onClick = {
                                viewModel.loadPresentation(entity.id)
                                viewModel.setPresentationPin(null)
                                Toast.makeText(context, "PIN code lock removed!", Toast.LENGTH_SHORT).show()
                                showLockDialog = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Remove Security PIN")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPinInput.length == 4) {
                            viewModel.loadPresentation(entity.id)
                            viewModel.setPresentationPin(newPinInput)
                            Toast.makeText(context, "PIN Code Lock applied successfully!", Toast.LENGTH_SHORT).show()
                            showLockDialog = null
                        } else {
                            Toast.makeText(context, "PIN must be exactly 4 digits!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Save PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLockDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 4. Verification Dialog for locked slides
    showUnlockVerifyDialog?.let { entity ->
        AlertDialog(
            onDismissRequest = { showUnlockVerifyDialog = null },
            title = { Text("Enter Presentation PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("This presentation \"${entity.title}\" is locked for privacy. Please enter the 4-digit passcode.")
                    OutlinedTextField(
                        value = pinCodeInput,
                        onValueChange = { if (it.length <= 4) pinCodeInput = it },
                        label = { Text("4-digit PIN Code") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinCodeInput == entity.pinCode) {
                            showUnlockVerifyDialog = null
                            onNavigateToEditor(entity.id)
                        } else {
                            Toast.makeText(context, "Incorrect security PIN!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Unlock & Open")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockVerifyDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Side effect to open editor when presentation finishes creation
    val activePresentation by viewModel.currentPresentation.collectAsStateWithLifecycle()
    var lastCreatedId by remember { mutableStateOf(-1L) }
    LaunchedEffect(activePresentation) {
        activePresentation?.let {
            if (it.id != lastCreatedId && it.id != 0L) {
                lastCreatedId = it.id
                // Avoid auto-navigate on initial application loads
                val loadedCount = presentations.size
                if (loadedCount > 0) {
                    onNavigateToEditor(it.id)
                }
            }
        }
    }
}

@Composable
fun AboutDeveloperCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.DesignServices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        "Designed by Prince AR Abdur Rahman",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "NexVora Lab's Ofc Independent Developer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
            Text(
                "Presento Lite (NexSlides) is a high-fidelity offline presentation builder. Structure unlimited slides, overlay text styles, insert circles/arrows/lines, draw bar/pie charts, record voice narrations, and save files directly to internal storage!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
fun TemplateItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    startColor: String,
    endColor: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(150.dp)
            .height(110.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(android.graphics.Color.parseColor(startColor)),
                            Color(android.graphics.Color.parseColor(endColor))
                        )
                    )
                )
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                
                Column {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        subtitle,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun PresentationCard(
    entity: PresentationEntity,
    onCardClick: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleLock: () -> Unit,
    onDelete: () -> Unit,
    onExportPdf: () -> Unit,
    onExportImages: () -> Unit
) {
    var expandedMenu by remember { mutableStateOf(false) }
    val formattedDate = remember(entity.updatedAt) {
        val sdf = SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault())
        sdf.format(Date(entity.updatedAt))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Projection board thumbnail representation
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(
                            Brush.linearGradient(
                                colors = if (entity.pinCode != null) {
                                    listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
                                } else {
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                                }
                            ),
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (entity.pinCode != null) Icons.Default.Lock else Icons.Default.Slideshow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        entity.title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Last modified: $formattedDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SuggestionChip(
                            onClick = {},
                            label = { Text("Local Save") },
                            modifier = Modifier.height(20.dp)
                        )
                        if (entity.pinCode != null) {
                            SuggestionChip(
                                onClick = {},
                                label = { Text("PIN Locked") },
                                modifier = Modifier.height(20.dp),
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    labelColor = MaterialTheme.colorScheme.error
                                )
                            )
                        }
                    }
                }
            }

            Box {
                IconButton(onClick = { expandedMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Options")
                }

                DropdownMenu(
                    expanded = expandedMenu,
                    onDismissRequest = { expandedMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Slides") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            expandedMenu = false
                            onCardClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
                        onClick = {
                            expandedMenu = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate") },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                        onClick = {
                            expandedMenu = false
                            onDuplicate()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (entity.pinCode == null) "Set PIN Lock" else "Remove PIN Lock") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        onClick = {
                            expandedMenu = false
                            onToggleLock()
                        }
                    )
                    Divider()
                    DropdownMenuItem(
                        text = { Text("Export as PDF (Internal Storage)") },
                        leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                        onClick = {
                            expandedMenu = false
                            onExportPdf()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Export as PNGs (Internal Storage)") },
                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) },
                        onClick = {
                            expandedMenu = false
                            onExportImages()
                        }
                    )
                    Divider()
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            expandedMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FooterBrandingSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "NexVora Lab's Ofc",
            fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
        )
        Text(
            "Mission: Build fast, beautiful, privacy-friendly, and user-focused applications accessible to everyone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Developed by Prince AR Abdur Rahman",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "WhatsApp Contacts: 01707424006 | 01796951709",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "© 2026 NexVora Lab's Ofc. All Rights Reserved.",
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    }
}
