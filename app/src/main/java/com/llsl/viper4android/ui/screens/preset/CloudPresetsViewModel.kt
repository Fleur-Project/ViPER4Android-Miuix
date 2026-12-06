package com.llsl.viper4android.ui.screens.preset

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.llsl.viper4android.data.remote.CloudBatchDownloadSummary
import com.llsl.viper4android.data.remote.CloudCatalogFetchResult
import com.llsl.viper4android.data.remote.CloudIndexCatalog
import com.llsl.viper4android.data.remote.CloudPresetPreview
import com.llsl.viper4android.data.remote.CloudPresetRepository
import com.llsl.viper4android.data.remote.CloudRepoItem
import com.llsl.viper4android.data.remote.CloudResourceKind
import com.llsl.viper4android.data.repository.ViperRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface CloudCatalogUiState {
    data object Loading : CloudCatalogUiState

    data class Ready(
        val catalog: CloudIndexCatalog,
        val staleError: String? = null,
    ) : CloudCatalogUiState

    data class Error(
        val message: String,
    ) : CloudCatalogUiState
}

@Immutable
data class CloudBatchProgress(
    val completed: Int,
    val total: Int,
    val currentName: String,
)

sealed interface CloudPresetPreviewUiState {
    data object Idle : CloudPresetPreviewUiState

    data object Loading : CloudPresetPreviewUiState

    data class Loaded(
        val preview: CloudPresetPreview,
    ) : CloudPresetPreviewUiState

    data class Failed(
        val message: String,
    ) : CloudPresetPreviewUiState
}

sealed interface CloudUiEvent {
    data class SingleDownloaded(
        val name: String,
        val companionNames: List<String> = emptyList(),
        val totalDownloadedBytes: Long = 0L,
        val applied: Boolean = false,
    ) : CloudUiEvent

    data class BatchFinished(
        val summary: CloudBatchDownloadSummary,
    ) : CloudUiEvent

    data class BatchCancelled(
        val completed: Int,
        val total: Int,
    ) : CloudUiEvent

    data class Error(
        val name: String,
        val detail: String,
    ) : CloudUiEvent
}

@HiltViewModel
class CloudPresetsViewModel
    @Inject
    constructor(
        private val cloudRepository: CloudPresetRepository,
        viperRepository: ViperRepository,
    ) : ViewModel() {
        private val _catalogState = MutableStateFlow<CloudCatalogUiState>(CloudCatalogUiState.Loading)
        val catalogState: StateFlow<CloudCatalogUiState> = _catalogState.asStateFlow()

        private val _isRefreshing = MutableStateFlow(false)
        val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

        private val _downloadingPaths = MutableStateFlow<Set<String>>(emptySet())
        val downloadingPaths: StateFlow<Set<String>> = _downloadingPaths.asStateFlow()

        private val _selectedPaths = MutableStateFlow<Set<String>>(emptySet())
        val selectedPaths: StateFlow<Set<String>> = _selectedPaths.asStateFlow()

        private val _isSelectionMode = MutableStateFlow(false)
        val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

        private val _batchProgress = MutableStateFlow<CloudBatchProgress?>(null)
        val batchProgress: StateFlow<CloudBatchProgress?> = _batchProgress.asStateFlow()

        private val _presetPreviewState = MutableStateFlow<CloudPresetPreviewUiState>(CloudPresetPreviewUiState.Idle)
        val presetPreviewState: StateFlow<CloudPresetPreviewUiState> = _presetPreviewState.asStateFlow()

        val installedPresetNames: StateFlow<Set<String>> =
            viperRepository
                .getAllPresets()
                .map { list -> list.mapTo(HashSet(list.size)) { it.name } }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

        private val _installedDdcNames = MutableStateFlow<Set<String>>(emptySet())
        val installedDdcNames: StateFlow<Set<String>> = _installedDdcNames.asStateFlow()

        private val _installedKernelNames = MutableStateFlow<Set<String>>(emptySet())
        val installedKernelNames: StateFlow<Set<String>> = _installedKernelNames.asStateFlow()

        private val _events = Channel<CloudUiEvent>(Channel.BUFFERED)
        val events = _events.receiveAsFlow()

        private var batchJob: Job? = null
        private var previewJob: Job? = null

        init {
            refreshLocalInventory()
            loadCatalog(forceRefresh = false)
        }

        fun loadCatalog(forceRefresh: Boolean) {
            if (_isRefreshing.value) return
            viewModelScope.launch {
                val hasReadyCatalog = _catalogState.value is CloudCatalogUiState.Ready
                if (hasReadyCatalog) {
                    _isRefreshing.value = true
                } else {
                    _catalogState.value = CloudCatalogUiState.Loading
                }
                when (val result = cloudRepository.fetchCatalog(forceRefresh = forceRefresh)) {
                    is CloudCatalogFetchResult.Success -> {
                        _catalogState.value = CloudCatalogUiState.Ready(result.catalog, result.staleError)
                    }

                    is CloudCatalogFetchResult.Failure -> {
                        _catalogState.value = CloudCatalogUiState.Error(result.message)
                    }
                }
                _isRefreshing.value = false
            }
        }

        fun enterSelectionMode(initialPath: String? = null) {
            _isSelectionMode.value = true
            if (initialPath != null) {
                _selectedPaths.update { it + initialPath }
            }
        }

        fun toggleSelection(path: String) {
            _selectedPaths.update { current ->
                if (path in current) current - path else current + path
            }
        }

        fun toggleSelectAllVisible(visiblePaths: List<String>) {
            if (visiblePaths.isEmpty()) return
            _selectedPaths.update { current ->
                val allSelected = visiblePaths.all { it in current }
                if (allSelected) {
                    current - visiblePaths.toSet()
                } else {
                    current + visiblePaths
                }
            }
        }

        fun clearSelection() {
            _isSelectionMode.value = false
            _selectedPaths.value = emptySet()
        }

        fun inspectPreset(item: CloudRepoItem) {
            val catalog = (_catalogState.value as? CloudCatalogUiState.Ready)?.catalog ?: return
            previewJob?.cancel()
            _presetPreviewState.value = CloudPresetPreviewUiState.Loading
            previewJob =
                viewModelScope.launch {
                    try {
                        val preview = cloudRepository.inspectPreset(item, catalog)
                        _presetPreviewState.value = CloudPresetPreviewUiState.Loaded(preview)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _presetPreviewState.value =
                            CloudPresetPreviewUiState.Failed(e.message ?: "Inspection failed")
                    }
                }
        }

        fun clearPresetPreview() {
            previewJob?.cancel()
            previewJob = null
            _presetPreviewState.value = CloudPresetPreviewUiState.Idle
        }

        fun downloadSingle(
            item: CloudRepoItem,
            onLocalFilesChanged: () -> Unit,
            applyAfterDownload: Boolean = false,
            onApplyPreset: ((Long) -> Unit)? = null,
        ) {
            val catalog = (_catalogState.value as? CloudCatalogUiState.Ready)?.catalog ?: return
            if (item.path in _downloadingPaths.value || _batchProgress.value != null) return
            viewModelScope.launch {
                _downloadingPaths.update { it + item.path }
                try {
                    val result = cloudRepository.downloadItem(item, catalog)
                    refreshLocalInventory()
                    onLocalFilesChanged()
                    val applied = applyAfterDownload && result.savedPresetId != null
                    if (applied) {
                        onApplyPreset?.invoke(result.savedPresetId)
                    }
                    _events.trySend(
                        CloudUiEvent.SingleDownloaded(
                            name = result.itemName,
                            companionNames = result.companionNames,
                            totalDownloadedBytes = result.totalDownloadedBytes,
                            applied = applied,
                        ),
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _events.trySend(
                        CloudUiEvent.Error(
                            name = item.displayName,
                            detail = e.message ?: "Download failed",
                        ),
                    )
                } finally {
                    _downloadingPaths.update { it - item.path }
                }
            }
        }

        fun downloadSelected(onLocalFilesChanged: () -> Unit) {
            val catalog = (_catalogState.value as? CloudCatalogUiState.Ready)?.catalog ?: return
            val selected = _selectedPaths.value
            if (selected.isEmpty() || _batchProgress.value != null) return

            val lookup =
                buildMap<String, CloudRepoItem>(
                    catalog.presets.size + catalog.ddcs.size + catalog.kernels.size,
                ) {
                    catalog.presets.forEach { put(it.path, it) }
                    catalog.ddcs.forEach { put(it.path, it) }
                    catalog.kernels.forEach { put(it.path, it) }
                }
            val items = selected.mapNotNull { lookup[it] }
            if (items.isEmpty()) return

            batchJob?.cancel()
            batchJob =
                viewModelScope.launch {
                    val total = items.size
                    var completed = 0
                    try {
                        val summary =
                            cloudRepository.downloadBatch(items, catalog) { done, count, currentName ->
                                completed = done
                                _batchProgress.value = CloudBatchProgress(done, count, currentName)
                            }
                        refreshLocalInventory()
                        if (summary.succeededCount > 0 || summary.companionCount > 0) {
                            onLocalFilesChanged()
                        }
                        clearSelection()
                        _events.trySend(CloudUiEvent.BatchFinished(summary))
                    } catch (_: CancellationException) {
                        refreshLocalInventory()
                        if (completed > 0) onLocalFilesChanged()
                        _events.trySend(CloudUiEvent.BatchCancelled(completed, total))
                    } finally {
                        _batchProgress.value = null
                        batchJob = null
                    }
                }
        }

        fun cancelBatchDownload() {
            batchJob?.cancel()
        }

        fun isItemInstalled(item: CloudRepoItem): Boolean =
            when (item.kind) {
                CloudResourceKind.PRESET -> item.displayName in installedPresetNames.value
                CloudResourceKind.DDC -> item.displayName in _installedDdcNames.value
                CloudResourceKind.KERNEL -> item.fileName in _installedKernelNames.value
            }

        private fun refreshLocalInventory() {
            viewModelScope.launch(Dispatchers.IO) {
                val ddcs = cloudRepository.getInstalledDdcNames()
                val kernels = cloudRepository.getInstalledKernelNames()
                withContext(Dispatchers.Main) {
                    _installedDdcNames.value = ddcs
                    _installedKernelNames.value = kernels
                }
            }
        }
    }
