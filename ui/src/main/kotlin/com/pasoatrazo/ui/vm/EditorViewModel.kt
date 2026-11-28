package com.pasoatrazo.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.ui.AppDependencies
import com.pasoatrazo.ui.canvas.DrawingSession
import com.pasoatrazo.ui.export.DrawingExportService
import com.pasoatrazo.ui.export.ExportFormat
import com.pasoatrazo.ui.export.ExportOutcome
import com.pasoatrazo.ui.export.PendingDocument
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

enum class SaveState {
    Idle,
    Saving,
    Saved,
    Failed,
}

sealed interface EditorEvent {
    data object Exported : EditorEvent

    data object Shared : EditorEvent

    data class Error(val message: String) : EditorEvent
}

class EditorViewModel(
    private val deps: AppDependencies,
    private val initialDrawingId: Long,
) : ViewModel() {

    val session = DrawingSession(Drawing.empty(now = System.currentTimeMillis()))
    private val exportService = DrawingExportService(deps)

    private val _saveState = MutableStateFlow(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    private val _pendingExport = MutableStateFlow<PendingDocument?>(null)
    val pendingExport: StateFlow<PendingDocument?> = _pendingExport.asStateFlow()

    private val events = Channel<EditorEvent>(Channel.BUFFERED)
    val editorEvents = events.receiveAsFlow()

    private var drawingId: Long = initialDrawingId
    private var saveJob: Job? = null

    init {
        session.onCommittedChange = { scheduleAutosave() }
        viewModelScope.launch {
            if (initialDrawingId != 0L) {
                val loaded = runCatching { deps.drawingRepository.load(initialDrawingId) }.getOrNull()
                if (loaded != null) {
                    session.load(loaded)
                    drawingId = loaded.id
                }
            } else {
                session.rename("")
            }
        }
    }

    fun rename(title: String) {
        session.rename(title)
        scheduleAutosave()
    }

    fun scheduleAutosave() {
        if (drawingId == 0L && session.drawing.strokeCount == 0) return
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(AUTOSAVE_DELAY_MS)
            persist()
        }
    }

    fun saveNow(onSaved: ((Long) -> Unit)? = null) {
        saveJob?.cancel()
        viewModelScope.launch {
            val id = persist()
            if (id != null) onSaved?.invoke(id)
        }
    }

    private suspend fun persist(): Long? {
        if (_saveState.value == SaveState.Saving) return null
        _saveState.value = SaveState.Saving
        val snapshot = session.drawing.copy(
            id = drawingId,
            title = session.title,
            updatedAt = System.currentTimeMillis(),
        )
        return try {
            val savedId = deps.drawingRepository.save(snapshot)
            drawingId = savedId
            // Thumbnail is best-effort: a failure must not mark the drawing as unsaved.
            runCatching {
                val withId = snapshot.copy(id = savedId)
                deps.drawingRepository.saveThumbnail(savedId, deps.drawingExporter.encodeThumbnailJpeg(withId))
            }
            session.markSaved()
            _saveState.value = SaveState.Saved
            savedId
        } catch (error: Exception) {
            _saveState.value = SaveState.Failed
            events.trySend(EditorEvent.Error(error.message ?: "No se pudo guardar"))
            null
        }
    }

    fun currentDrawingForExport(): Drawing = session.drawing.copy(id = drawingId, title = session.title)

    fun export(format: ExportFormat) {
        viewModelScope.launch { handleExport(exportService.export(currentDrawingForExport(), format)) }
    }

    fun share(format: ExportFormat, chooserTitle: String) {
        viewModelScope.launch {
            when (val outcome = exportService.share(currentDrawingForExport(), format, chooserTitle)) {
                is ExportOutcome.Saved -> events.send(EditorEvent.Shared)
                is ExportOutcome.Failed -> events.send(EditorEvent.Error(outcome.message))
                is ExportOutcome.NeedsPicker -> Unit
            }
        }
    }

    fun completePendingExport(uri: String?) {
        val pending = _pendingExport.value ?: return
        _pendingExport.value = null
        if (uri == null) return
        viewModelScope.launch {
            when (val outcome = exportService.completePending(pending, uri)) {
                is ExportOutcome.Saved -> events.send(EditorEvent.Exported)
                is ExportOutcome.Failed -> events.send(EditorEvent.Error(outcome.message))
                is ExportOutcome.NeedsPicker -> Unit
            }
        }
    }

    private suspend fun handleExport(outcome: ExportOutcome) {
        when (outcome) {
            is ExportOutcome.Saved -> events.send(EditorEvent.Exported)
            is ExportOutcome.Failed -> events.send(EditorEvent.Error(outcome.message))
            is ExportOutcome.NeedsPicker -> _pendingExport.value = outcome.pending
        }
    }

    companion object {
        private const val AUTOSAVE_DELAY_MS = 1_200L
    }
}
