package com.pasoatrazo.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pasoatrazo.domain.repo.DrawingSummary
import com.pasoatrazo.ui.AppDependencies
import com.pasoatrazo.ui.export.DrawingExportService
import com.pasoatrazo.ui.export.ExportFormat
import com.pasoatrazo.ui.export.ExportOutcome
import com.pasoatrazo.ui.export.PendingDocument
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GalleryUiState(
    val loading: Boolean = true,
    val drawings: List<DrawingSummary> = emptyList(),
)

sealed interface GalleryEvent {
    data object Exported : GalleryEvent

    data class Error(val message: String) : GalleryEvent
}

class GalleryViewModel(
    private val deps: AppDependencies,
) : ViewModel() {

    private val exportService = DrawingExportService(deps)

    val state: StateFlow<GalleryUiState> = deps.drawingRepository.observeDrawings()
        .map { GalleryUiState(loading = false, drawings = it) }
        .catch { emit(GalleryUiState(loading = false)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GalleryUiState())

    private val _pendingExport = MutableStateFlow<PendingDocument?>(null)
    val pendingExport: StateFlow<PendingDocument?> = _pendingExport.asStateFlow()

    private val events = Channel<GalleryEvent>(Channel.BUFFERED)
    val galleryEvents = events.receiveAsFlow()

    fun delete(id: Long) {
        viewModelScope.launch { runCatching { deps.drawingRepository.delete(id) } }
    }

    fun duplicate(id: Long, copyTitle: String) {
        viewModelScope.launch { runCatching { deps.drawingRepository.duplicate(id, copyTitle) } }
    }

    fun export(id: Long, format: ExportFormat) {
        viewModelScope.launch {
            val drawing = runCatching { deps.drawingRepository.load(id) }.getOrNull()
            if (drawing == null) {
                events.send(GalleryEvent.Error("No se pudo abrir el dibujo"))
                return@launch
            }
            when (val outcome = exportService.export(drawing, format)) {
                is ExportOutcome.Saved -> events.send(GalleryEvent.Exported)
                is ExportOutcome.Failed -> events.send(GalleryEvent.Error(outcome.message))
                is ExportOutcome.NeedsPicker -> _pendingExport.value = outcome.pending
            }
        }
    }

    fun share(id: Long, chooserTitle: String) {
        viewModelScope.launch {
            val drawing = runCatching { deps.drawingRepository.load(id) }.getOrNull()
            if (drawing == null) {
                events.send(GalleryEvent.Error("No se pudo abrir el dibujo"))
                return@launch
            }
            when (val outcome = exportService.share(drawing, ExportFormat.PNG, chooserTitle)) {
                is ExportOutcome.Saved -> Unit
                is ExportOutcome.Failed -> events.send(GalleryEvent.Error(outcome.message))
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
                is ExportOutcome.Saved -> events.send(GalleryEvent.Exported)
                is ExportOutcome.Failed -> events.send(GalleryEvent.Error(outcome.message))
                is ExportOutcome.NeedsPicker -> Unit
            }
        }
    }
}
