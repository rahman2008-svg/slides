package com.example.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.utils.SlideRenderer
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Stack
import java.util.UUID

class PresentationViewModel(private val repository: PresentationRepository) : ViewModel() {

    // Moshi serializer for local conversions
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val slideListType = Types.newParameterizedType(List::class.java, Slide::class.java)
    private val slideListAdapter = moshi.adapter<List<Slide>>(slideListType)

    // Presentation List Flow
    val allPresentations: StateFlow<List<PresentationEntity>> = repository.allPresentations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Editor State
    private val _currentPresentation = MutableStateFlow<PresentationEntity?>(null)
    val currentPresentation: StateFlow<PresentationEntity?> = _currentPresentation.asStateFlow()

    private val _currentSlides = MutableStateFlow<List<Slide>>(emptyList())
    val currentSlides: StateFlow<List<Slide>> = _currentSlides.asStateFlow()

    private val _currentSlideIndex = MutableStateFlow(0)
    val currentSlideIndex: StateFlow<Int> = _currentSlideIndex.asStateFlow()

    private val _selectedElementId = MutableStateFlow<String?>(null)
    val selectedElementId: StateFlow<String?> = _selectedElementId.asStateFlow()

    // Undo / Redo stacks
    private val undoStack = Stack<List<Slide>>()
    private val redoStack = Stack<List<Slide>>()

    // Audio narration state
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _narrationStatus = MutableStateFlow("")
    val narrationStatus: StateFlow<String> = _narrationStatus.asStateFlow()

    // Security/Privacy states
    private val _lockedPresentationId = MutableStateFlow<Long?>(null)
    val lockedPresentationId: StateFlow<Long?> = _lockedPresentationId.asStateFlow()

    private val _isAuthSuccess = MutableStateFlow(false)
    val isAuthSuccess: StateFlow<Boolean> = _isAuthSuccess.asStateFlow()

    // Export output notification message
    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus: StateFlow<String?> = _exportStatus.asStateFlow()

    fun clearExportStatus() {
        _exportStatus.value = null
    }

    // --- Presentation Operations ---

    fun createPresentation(title: String, templateId: String = "default") {
        viewModelScope.launch(Dispatchers.IO) {
            val slides = Templates.createForTemplate(templateId, title)
            val slidesJson = slideListAdapter.toJson(slides) ?: "[]"
            val newEntity = PresentationEntity(
                title = title,
                slidesJson = slidesJson,
                themePack = when (templateId) {
                    "business" -> "Midnight Glow"
                    "pitch_deck" -> "Cosmic Neon"
                    "resume" -> "Pastel Dream"
                    "education" -> "Warm Organic"
                    else -> "Modern"
                }
            )
            val id = repository.insert(newEntity)
            loadPresentation(id)
        }
    }

    fun loadPresentation(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val entity = repository.getPresentationById(id)
            if (entity != null) {
                _currentPresentation.value = entity
                val slides = slideListAdapter.fromJson(entity.slidesJson) ?: emptyList()
                _currentSlides.value = slides
                _currentSlideIndex.value = 0
                _selectedElementId.value = null
                undoStack.clear()
                redoStack.clear()
                
                // Clear validation state
                _isAuthSuccess.value = entity.pinCode == null
            }
        }
    }

    fun verifyPin(pin: String): Boolean {
        val active = _currentPresentation.value ?: return true
        if (active.pinCode == null || active.pinCode == pin) {
            _isAuthSuccess.value = true
            return true
        }
        return false
    }

    fun setPresentationPin(pin: String?) {
        val active = _currentPresentation.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = active.copy(pinCode = pin, updatedAt = System.currentTimeMillis())
            repository.update(updated)
            _currentPresentation.value = updated
        }
    }

    fun deletePresentation(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteById(id)
            if (_currentPresentation.value?.id == id) {
                _currentPresentation.value = null
                _currentSlides.value = emptyList()
            }
        }
    }

    fun duplicatePresentation(entity: PresentationEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val copy = entity.copy(
                id = 0L,
                title = "${entity.title} (Copy)",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repository.insert(copy)
        }
    }

    fun renamePresentation(id: Long, newTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val entity = repository.getPresentationById(id)
            if (entity != null) {
                val updated = entity.copy(title = newTitle, updatedAt = System.currentTimeMillis())
                repository.update(updated)
                if (_currentPresentation.value?.id == id) {
                    _currentPresentation.value = updated
                }
            }
        }
    }

    // --- Slide State Management & Undo/Redo ---

    private fun saveHistory() {
        undoStack.push(ArrayList(_currentSlides.value))
        redoStack.clear()
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            redoStack.push(ArrayList(_currentSlides.value))
            _currentSlides.value = undoStack.pop()
            _selectedElementId.value = null
            triggerAutoSave()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            undoStack.push(ArrayList(_currentSlides.value))
            _currentSlides.value = redoStack.pop()
            _selectedElementId.value = null
            triggerAutoSave()
        }
    }

    fun addSlide() {
        saveHistory()
        val newSlide = Slide()
        val newList = _currentSlides.value.toMutableList()
        newList.add(_currentSlideIndex.value + 1, newSlide)
        _currentSlides.value = newList
        _currentSlideIndex.value = _currentSlideIndex.value + 1
        _selectedElementId.value = null
        triggerAutoSave()
    }

    fun deleteSlide() {
        if (_currentSlides.value.size <= 1) return // Keep at least one slide
        saveHistory()
        val idx = _currentSlideIndex.value
        val newList = _currentSlides.value.toMutableList()
        newList.removeAt(idx)
        _currentSlides.value = newList
        _currentSlideIndex.value = maxOf(0, idx - 1)
        _selectedElementId.value = null
        triggerAutoSave()
    }

    fun duplicateSlide() {
        saveHistory()
        val idx = _currentSlideIndex.value
        val activeSlide = _currentSlides.value[idx]
        val duplicate = activeSlide.copy(
            id = UUID.randomUUID().toString(),
            elements = activeSlide.elements.map { it.copy(id = UUID.randomUUID().toString()) }
        )
        val newList = _currentSlides.value.toMutableList()
        newList.add(idx + 1, duplicate)
        _currentSlides.value = newList
        _currentSlideIndex.value = idx + 1
        _selectedElementId.value = null
        triggerAutoSave()
    }

    fun reorderSlideUp() {
        val idx = _currentSlideIndex.value
        if (idx == 0) return
        saveHistory()
        val newList = _currentSlides.value.toMutableList()
        val temp = newList[idx]
        newList[idx] = newList[idx - 1]
        newList[idx - 1] = temp
        _currentSlides.value = newList
        _currentSlideIndex.value = idx - 1
        triggerAutoSave()
    }

    fun reorderSlideDown() {
        val idx = _currentSlideIndex.value
        if (idx >= _currentSlides.value.size - 1) return
        saveHistory()
        val newList = _currentSlides.value.toMutableList()
        val temp = newList[idx]
        newList[idx] = newList[idx + 1]
        newList[idx + 1] = temp
        _currentSlides.value = newList
        _currentSlideIndex.value = idx + 1
        triggerAutoSave()
    }

    fun updateActiveSlide(updatedSlide: Slide) {
        saveHistory()
        val newList = _currentSlides.value.toMutableList()
        newList[_currentSlideIndex.value] = updatedSlide
        _currentSlides.value = newList
        triggerAutoSave()
    }

    fun selectSlide(index: Int) {
        if (index in _currentSlides.value.indices) {
            _currentSlideIndex.value = index
            _selectedElementId.value = null
            stopPlayingNarration()
        }
    }

    private fun triggerAutoSave() {
        val active = _currentPresentation.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val slidesJson = slideListAdapter.toJson(_currentSlides.value) ?: "[]"
            val updated = active.copy(
                slidesJson = slidesJson,
                updatedAt = System.currentTimeMillis()
            )
            repository.update(updated)
            _currentPresentation.value = updated
        }
    }

    // --- Slide Elements Controls ---

    fun addElement(element: SlideElement) {
        val idx = _currentSlideIndex.value
        val slide = _currentSlides.value[idx]
        val updatedElements = slide.elements.toMutableList().apply { add(element) }
        updateActiveSlide(slide.copy(elements = updatedElements))
        _selectedElementId.value = element.id
    }

    fun deleteSelectedElement() {
        val elementId = _selectedElementId.value ?: return
        val idx = _currentSlideIndex.value
        val slide = _currentSlides.value[idx]
        val updatedElements = slide.elements.filter { it.id != elementId }
        updateActiveSlide(slide.copy(elements = updatedElements))
        _selectedElementId.value = null
    }

    fun selectElement(id: String?) {
        _selectedElementId.value = id
    }

    fun updateElement(updatedElement: SlideElement) {
        val idx = _currentSlideIndex.value
        val slide = _currentSlides.value[idx]
        val updatedElements = slide.elements.map {
            if (it.id == updatedElement.id) updatedElement else it
        }
        updateActiveSlide(slide.copy(elements = updatedElements))
    }

    // Auto-align alignment utility
    fun alignSelectedElement(alignmentType: String) {
        val elementId = _selectedElementId.value ?: return
        val idx = _currentSlideIndex.value
        val slide = _currentSlides.value[idx]
        val element = slide.elements.firstOrNull { it.id == elementId } ?: return
        
        val aligned = when (alignmentType) {
            "CENTER_HORIZONTALLY" -> element.copy(xPercent = (1f - element.widthPercent) / 2f)
            "CENTER_VERTICALLY" -> element.copy(yPercent = (1f - element.heightPercent) / 2f)
            "SNAP_TO_GRID" -> {
                // Snap to nearest 5% interval
                val snappedX = Math.round(element.xPercent * 20f) / 20f
                val snappedY = Math.round(element.yPercent * 20f) / 20f
                element.copy(xPercent = snappedX, yPercent = snappedY)
            }
            else -> element
        }
        updateElement(aligned)
    }

    // --- Public Storage Export Functions ---

    fun exportActiveToPdf(context: Context) {
        val active = _currentPresentation.value ?: return
        val slides = _currentSlides.value
        if (slides.isEmpty()) return

        _exportStatus.value = "Exporting presentation as PDF..."

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val pdfDocument = PdfDocument()
                for ((index, slide) in slides.withIndex()) {
                    val pageInfo = PdfDocument.PageInfo.Builder(1280, 720, index + 1).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val canvas = page.canvas
                    
                    SlideRenderer.renderSlide(canvas, slide, 1280, 720)
                    pdfDocument.finishPage(page)
                }

                val fileName = "${active.title.replace(" ", "_")}_Offline_${System.currentTimeMillis()}.pdf"
                var finalMsg = ""

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolver = context.contentResolver
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/NexSlides")
                    }
                    val uri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
                    if (uri != null) {
                        resolver.openOutputStream(uri)?.use { outputStream ->
                            pdfDocument.writeTo(outputStream)
                        }
                        finalMsg = "Successfully saved PDF directly to Internal Storage:\nDocuments/NexSlides/$fileName"
                    } else {
                        throw Exception("Could not insert media entry")
                    }
                } else {
                    val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                    val nexDir = File(dir, "NexSlides")
                    if (!nexDir.exists()) nexDir.mkdirs()
                    val file = File(nexDir, fileName)
                    FileOutputStream(file).use { outputStream ->
                        pdfDocument.writeTo(outputStream)
                    }
                    finalMsg = "Successfully saved PDF directly to Internal Storage:\nDocuments/NexSlides/$fileName"
                }

                pdfDocument.close()
                _exportStatus.value = finalMsg
            } catch (e: Exception) {
                Log.e("ExportPdf", "Error", e)
                _exportStatus.value = "Failed to export PDF: ${e.localizedMessage}"
            }
        }
    }

    fun exportActiveToImages(context: Context) {
        val active = _currentPresentation.value ?: return
        val slides = _currentSlides.value
        if (slides.isEmpty()) return

        _exportStatus.value = "Exporting presentation as PNG images..."

        viewModelScope.launch(Dispatchers.IO) {
            try {
                var savedCount = 0
                val folderName = "${active.title.replace(" ", "_")}_Export_${System.currentTimeMillis()}"

                for ((index, slide) in slides.withIndex()) {
                    val bitmap = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    SlideRenderer.renderSlide(canvas, slide, 1280, 720)

                    val fileName = "Slide_${index + 1}.png"

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val resolver = context.contentResolver
                        val contentValues = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NexSlides/$folderName")
                        }
                        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                        if (uri != null) {
                            resolver.openOutputStream(uri)?.use { outputStream ->
                                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                            }
                            savedCount++
                        }
                    } else {
                        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                        val nexDir = File(dir, "NexSlides/$folderName")
                        if (!nexDir.exists()) nexDir.mkdirs()
                        val file = File(nexDir, fileName)
                        FileOutputStream(file).use { outputStream ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                        }
                        savedCount++
                    }
                }

                _exportStatus.value = "Successfully exported $savedCount slide images directly to Internal Storage:\nPictures/NexSlides/$folderName/"
            } catch (e: Exception) {
                Log.e("ExportImages", "Error", e)
                _exportStatus.value = "Failed to export slide images: ${e.localizedMessage}"
            }
        }
    }

    // --- Voice Narration Audio System (Offline Only) ---

    fun startRecordingNarration(context: Context) {
        val active = _currentPresentation.value ?: return
        val slideIdx = _currentSlideIndex.value
        val slide = _currentSlides.value[slideIdx]
        
        val file = File(context.filesDir, "narration_${active.id}_${slide.id}.m4a")
        _narrationStatus.value = "Preparing microphone..."

        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (mediaRecorder != null) {
                    mediaRecorder?.release()
                    mediaRecorder = null
                }
                
                mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setOutputFile(file.absolutePath)
                    prepare()
                    start()
                }
                
                _isRecording.value = true
                _narrationStatus.value = "Recording slide narration..."
                
                // Save path to slide narration metadata
                val updatedSlide = slide.copy(voiceNarrationPath = file.absolutePath)
                withContext(Dispatchers.Main) {
                    updateActiveSlide(updatedSlide)
                }
            } catch (e: Exception) {
                Log.e("MediaRecorder", "Error starting record", e)
                _narrationStatus.value = "Failed to access microphone: ${e.localizedMessage}"
            }
        }
    }

    fun stopRecordingNarration() {
        if (!_isRecording.value) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                mediaRecorder?.stop()
                mediaRecorder?.release()
                mediaRecorder = null
                _isRecording.value = false
                _narrationStatus.value = "Narration recorded successfully!"
            } catch (e: Exception) {
                Log.e("MediaRecorder", "Error stopping record", e)
                _narrationStatus.value = "Error saving narration."
            }
        }
    }

    fun startPlayingNarration() {
        val slideIdx = _currentSlideIndex.value
        val slide = _currentSlides.value[slideIdx]
        val path = slide.voiceNarrationPath ?: return
        
        val file = File(path)
        if (!file.exists()) {
            _narrationStatus.value = "No recorded narration found for this slide."
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (mediaPlayer != null) {
                    mediaPlayer?.release()
                    mediaPlayer = null
                }

                mediaPlayer = MediaPlayer().apply {
                    setDataSource(path)
                    prepare()
                    start()
                    setOnCompletionListener {
                        _isPlaying.value = false
                        _narrationStatus.value = "Playback completed."
                    }
                }
                _isPlaying.value = true
                _narrationStatus.value = "Playing slide voice narration..."
            } catch (e: Exception) {
                Log.e("MediaPlayer", "Error playing narration", e)
                _narrationStatus.value = "Playback error: ${e.localizedMessage}"
            }
        }
    }

    fun stopPlayingNarration() {
        if (!_isPlaying.value) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
                mediaPlayer = null
                _isPlaying.value = false
                _narrationStatus.value = "Playback stopped."
            } catch (e: Exception) {
                Log.e("MediaPlayer", "Error stopping narration", e)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        mediaRecorder?.release()
        mediaPlayer?.release()
    }
}

class PresentationViewModelFactory(private val repository: PresentationRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PresentationViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PresentationViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
