package com.llsl.viper4android.ui.screens.preset

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.llsl.viper4android.data.remote.CloudBatchCompanionSummary
import com.llsl.viper4android.data.remote.CloudBatchDownloadSummary
import com.llsl.viper4android.data.remote.CloudCatalogFetchResult
import com.llsl.viper4android.data.remote.CloudConflictResolution
import com.llsl.viper4android.data.remote.CloudIndexCatalog
import com.llsl.viper4android.data.remote.CloudPresetPreview
import com.llsl.viper4android.data.remote.CloudPresetRepository
import com.llsl.viper4android.data.remote.CloudPresetReviewData
import com.llsl.viper4android.data.remote.CloudPresetSyncStatus
import com.llsl.viper4android.data.remote.CloudRepoItem
import com.llsl.viper4android.data.remote.CloudResourceKind
import com.llsl.viper4android.data.remote.CloudUpdateResolutionResult
import com.llsl.viper4android.data.remote.classifyCloudPresetUpdate
import com.llsl.viper4android.data.remote.findBestLocalMatch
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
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
    val downloadedBytes: Long = 0L,
    val estimatedTotalBytes: Long = 0L,
    val isCancelling: Boolean = false,
)

sealed interface CloudPresetPreviewUiState {
    data object Idle : CloudPresetPreviewUiState

    data object Loading : CloudPresetPreviewUiState

    data class Loaded(
        val preview: CloudPresetPreview,
    ) : CloudPresetPreviewUiState

    data class Failed(
        val message: String? = null,
    ) : CloudPresetPreviewUiState
}

@Immutable
data class CloudCategorySelectionSummary(
    val kind: CloudResourceKind,
    val count: Int,
    val totalBytes: Long,
    val overwriteCount: Int,
)

@Immutable
data class CloudBatchConfirmDraft(
    val totalCount: Int,
    val baseBytes: Long,
    val overwriteBytes: Long = 0L,
    val categorySummaries: List<CloudCategorySelectionSummary>,
    val overwriteCount: Int,
    val overwriteSampleNames: List<String>,
    val presetCount: Int,
)

sealed interface CloudBatchPreviewUiState {
    data object Idle : CloudBatchPreviewUiState

    data class Scanning(
        val scannedPresets: Int,
        val totalPresets: Int,
        val partialSummary: CloudBatchCompanionSummary? = null,
    ) : CloudBatchPreviewUiState

    data class Loaded(
        val summary: CloudBatchCompanionSummary,
    ) : CloudBatchPreviewUiState

    data class Failed(
        val message: String? = null,
    ) : CloudBatchPreviewUiState
}

private const val MAX_SAMPLE_OVERWRITE_NAMES = 4

sealed interface CloudPresetReviewUiState {
    data object Idle : CloudPresetReviewUiState

    data object Loading : CloudPresetReviewUiState

    data class Loaded(
        val data: CloudPresetReviewData,
    ) : CloudPresetReviewUiState

    data class Failed(
        val message: String? = null,
    ) : CloudPresetReviewUiState
}

sealed interface CloudUiEvent {
    data class SingleDownloaded(
        val name: String,
        val companionNames: List<String> = emptyList(),
        val totalDownloadedBytes: Long = 0L,
        val applied: Boolean = false,
        val applyFailed: Boolean = false,
    ) : CloudUiEvent

    data class UpdateResolved(
        val result: CloudUpdateResolutionResult,
    ) : CloudUiEvent

    data class BatchFinished(
        val summary: CloudBatchDownloadSummary,
    ) : CloudUiEvent

    data class BatchCancelled(
        val completed: Int,
        val total: Int,
    ) : CloudUiEvent

    data class RefreshFailed(
        val detail: String,
    ) : CloudUiEvent

    data class Error(
        val name: String,
        val detail: String? = null,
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

        private val _presetReviewState = MutableStateFlow<CloudPresetReviewUiState>(CloudPresetReviewUiState.Idle)
        val presetReviewState: StateFlow<CloudPresetReviewUiState> = _presetReviewState.asStateFlow()

        private val _batchPreviewState = MutableStateFlow<CloudBatchPreviewUiState>(CloudBatchPreviewUiState.Idle)
        val batchPreviewState: StateFlow<CloudBatchPreviewUiState> = _batchPreviewState.asStateFlow()

        private val allPresets =
            viperRepository
                .getAllPresets()
                .conflate()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        private val allCloudSources =
            viperRepository
                .getAllCloudPresetSources()
                .conflate()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        val presetSyncStatuses: StateFlow<Map<String, CloudPresetSyncStatus>> =
            combine(_catalogState, allPresets, allCloudSources) { catalogUi, presets, sources ->
                val catalog = (catalogUi as? CloudCatalogUiState.Ready)?.catalog ?: return@combine emptyMap()
                buildMap(catalog.presets.size) {
                    catalog.presets.forEach { item ->
                        val (match, source) = findBestLocalMatch(item, presets, sources)
                        val status = classifyCloudPresetUpdate(item.sha, match, source)
                        if (status != CloudPresetSyncStatus.NotInstalled) {
                            put(item.path, status)
                        }
                    }
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

        val installedPresetNames: StateFlow<Set<String>> =
            allPresets
                .map { list -> list.mapTo(HashSet(list.size)) { it.name } }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

        private val _installedDdcNames = MutableStateFlow<Set<String>>(emptySet())
        val installedDdcNames: StateFlow<Set<String>> = _installedDdcNames.asStateFlow()

        private val _installedKernelNames = MutableStateFlow<Set<String>>(emptySet())
        val installedKernelNames: StateFlow<Set<String>> = _installedKernelNames.asStateFlow()

        private val _events = Channel<CloudUiEvent>(Channel.BUFFERED)
        val events = _events.receiveAsFlow()

        private var loadCatalogJob: Job? = null
        private var batchJob: Job? = null
        private var previewJob: Job? = null
        private var reviewJob: Job? = null
        private var batchPreviewJob: Job? = null

        @Volatile
        private var batchCancelRequested = false

        init {
            viewModelScope.launch { reloadLocalInventory() }
            loadCatalog(forceRefresh = false)
        }

        fun loadCatalog(forceRefresh: Boolean) {
            if (loadCatalogJob?.isActive == true) return
            loadCatalogJob =
                viewModelScope.launch {
                    val hasReadyCatalog = _catalogState.value is CloudCatalogUiState.Ready
                    if (hasReadyCatalog) {
                        _isRefreshing.value = true
                    } else {
                        _catalogState.value = CloudCatalogUiState.Loading
                    }
                    try {
                        when (val result = cloudRepository.fetchCatalog(forceRefresh = forceRefresh)) {
                            is CloudCatalogFetchResult.Success -> {
                                _catalogState.value = CloudCatalogUiState.Ready(result.catalog, result.staleError)
                            }

                            is CloudCatalogFetchResult.Failure -> {
                                val current = _catalogState.value
                                if (current is CloudCatalogUiState.Ready) {
                                    _catalogState.value = current.copy(staleError = result.message)
                                    _events.trySend(CloudUiEvent.RefreshFailed(result.message))
                                } else {
                                    _catalogState.value = CloudCatalogUiState.Error(result.message)
                                }
                            }
                        }
                    } finally {
                        _isRefreshing.value = false
                        loadCatalogJob = null
                    }
                }
        }

        fun enterSelectionMode(initialPath: String? = null) {
            if (_batchProgress.value != null) return
            _isSelectionMode.value = true
            if (initialPath != null) {
                _selectedPaths.update { it + initialPath }
            }
        }

        fun toggleSelection(path: String) {
            if (_batchProgress.value != null) return
            _selectedPaths.update { current ->
                if (path in current) current - path else current + path
            }
        }

        fun toggleSelectAllVisible(visiblePaths: List<String>) {
            if (_batchProgress.value != null || visiblePaths.isEmpty()) return
            _selectedPaths.update { current ->
                val allSelected = visiblePaths.all { it in current }
                if (allSelected) {
                    current - visiblePaths.toSet()
                } else {
                    current + visiblePaths
                }
            }
        }

        fun clearSelectedPaths() {
            if (_batchProgress.value != null) return
            _selectedPaths.value = emptySet()
        }

        fun clearSelection() {
            if (_batchProgress.value != null) return
            resetSelectionState()
        }

        private fun resetSelectionState() {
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
                        _presetPreviewState.value = CloudPresetPreviewUiState.Failed(e.message)
                    }
                }
        }

        fun clearPresetPreview() {
            previewJob?.cancel()
            previewJob = null
            _presetPreviewState.value = CloudPresetPreviewUiState.Idle
        }

        fun openUpdateReview(item: CloudRepoItem) {
            val catalog = (_catalogState.value as? CloudCatalogUiState.Ready)?.catalog ?: return
            reviewJob?.cancel()
            _presetReviewState.value = CloudPresetReviewUiState.Loading
            reviewJob =
                viewModelScope.launch {
                    try {
                        val data = cloudRepository.prepareRemotePresetReview(item, catalog)
                        _presetReviewState.value = CloudPresetReviewUiState.Loaded(data)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _presetReviewState.value = CloudPresetReviewUiState.Failed(e.message)
                    }
                }
        }

        fun clearUpdateReview() {
            reviewJob?.cancel()
            reviewJob = null
            _presetReviewState.value = CloudPresetReviewUiState.Idle
        }

        fun resolveUpdate(
            item: CloudRepoItem,
            resolution: CloudConflictResolution,
            onLocalFilesChanged: () -> Unit,
        ) {
            val catalog = (_catalogState.value as? CloudCatalogUiState.Ready)?.catalog ?: return
            val loaded = (_presetReviewState.value as? CloudPresetReviewUiState.Loaded)?.data ?: return
            viewModelScope.launch {
                _downloadingPaths.update { it + item.path }
                try {
                    val result =
                        cloudRepository.resolveCloudPresetUpdate(
                            item = item,
                            catalog = catalog,
                            existingPreset = loaded.localPreset,
                            resolution = resolution,
                        )
                    if (resolution != CloudConflictResolution.KeepLocal) {
                        reloadLocalInventory()
                        onLocalFilesChanged()
                    }
                    _events.trySend(CloudUiEvent.UpdateResolved(result))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _events.trySend(CloudUiEvent.Error(name = item.displayName, detail = e.message))
                } finally {
                    _downloadingPaths.update { it - item.path }
                }
            }
        }

        suspend fun buildBatchConfirmDraft(): CloudBatchConfirmDraft? {
            val catalog = (_catalogState.value as? CloudCatalogUiState.Ready)?.catalog ?: return null
            val selected = _selectedPaths.value
            if (selected.isEmpty()) return null
            val savedPresets = installedPresetNames.value
            val savedDdcs = _installedDdcNames.value
            val savedKernels = _installedKernelNames.value

            return withContext(Dispatchers.Default) {
                val lookup = catalog.itemByPath
                val savedDdcsLower = savedDdcs.mapTo(HashSet(savedDdcs.size)) { it.lowercase() }
                val savedKernelsLower = savedKernels.mapTo(HashSet(savedKernels.size)) { it.lowercase() }

                val counts = IntArray(CloudResourceKind.entries.size)
                val bytes = LongArray(CloudResourceKind.entries.size)
                val overwrites = IntArray(CloudResourceKind.entries.size)
                val overwriteSamples = mutableListOf<String>()
                var totalOverwriteCount = 0
                var overwriteBytes = 0L
                var totalBytes = 0L
                var resolvedCount = 0

                for (path in selected) {
                    val item = lookup[path] ?: continue
                    resolvedCount++
                    val idx = item.kind.ordinal
                    counts[idx]++
                    bytes[idx] += item.sizeBytes
                    totalBytes += item.sizeBytes
                    val isInstalled =
                        when (item.kind) {
                            CloudResourceKind.PRESET -> item.displayName in savedPresets
                            CloudResourceKind.DDC -> item.displayName.lowercase() in savedDdcsLower
                            CloudResourceKind.KERNEL -> item.fileName.lowercase() in savedKernelsLower
                        }
                    if (isInstalled) {
                        overwrites[idx]++
                        totalOverwriteCount++
                        overwriteBytes += item.sizeBytes
                        if (overwriteSamples.size < MAX_SAMPLE_OVERWRITE_NAMES) {
                            overwriteSamples.add(item.displayName)
                        }
                    }
                }
                if (resolvedCount == 0) return@withContext null

                val categories =
                    CloudResourceKind.entries.mapNotNull { kind ->
                        val count = counts[kind.ordinal]
                        if (count > 0) {
                            CloudCategorySelectionSummary(
                                kind = kind,
                                count = count,
                                totalBytes = bytes[kind.ordinal],
                                overwriteCount = overwrites[kind.ordinal],
                            )
                        } else {
                            null
                        }
                    }

                CloudBatchConfirmDraft(
                    totalCount = resolvedCount,
                    baseBytes = totalBytes,
                    overwriteBytes = overwriteBytes,
                    categorySummaries = categories,
                    overwriteCount = totalOverwriteCount,
                    overwriteSampleNames = overwriteSamples,
                    presetCount = counts[CloudResourceKind.PRESET.ordinal],
                )
            }
        }

        fun inspectBatchSelection() {
            val catalog = (_catalogState.value as? CloudCatalogUiState.Ready)?.catalog ?: return
            val selected = _selectedPaths.value
            batchPreviewJob?.cancel()
            if (selected.isEmpty()) {
                _batchPreviewState.value = CloudBatchPreviewUiState.Idle
                return
            }
            batchPreviewJob =
                viewModelScope.launch {
                    val items =
                        withContext(Dispatchers.Default) {
                            val lookup = catalog.itemByPath
                            selected.mapNotNull { lookup[it] }
                        }
                    val presetCount = items.count { it.kind == CloudResourceKind.PRESET }
                    if (presetCount == 0) {
                        _batchPreviewState.value = CloudBatchPreviewUiState.Idle
                        return@launch
                    }

                    _batchPreviewState.value =
                        CloudBatchPreviewUiState.Scanning(
                            scannedPresets = 0,
                            totalPresets = presetCount,
                            partialSummary = null,
                        )
                    try {
                        val summary =
                            cloudRepository.inspectBatch(items, catalog) { scanned, total, partial ->
                                _batchPreviewState.value =
                                    CloudBatchPreviewUiState.Scanning(
                                        scannedPresets = scanned,
                                        totalPresets = total,
                                        partialSummary = partial,
                                    )
                            }
                        _batchPreviewState.value = CloudBatchPreviewUiState.Loaded(summary)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _batchPreviewState.value = CloudBatchPreviewUiState.Failed(e.message)
                    }
                }
        }

        fun clearBatchPreview() {
            batchPreviewJob?.cancel()
            batchPreviewJob = null
            _batchPreviewState.value = CloudBatchPreviewUiState.Idle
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
                    reloadLocalInventory()
                    onLocalFilesChanged()
                    val savedId = result.savedPresetId
                    val applied = applyAfterDownload && savedId != null
                    val applyFailed = applyAfterDownload && savedId == null
                    if (applied) {
                        onApplyPreset?.invoke(savedId)
                    }
                    _events.trySend(
                        CloudUiEvent.SingleDownloaded(
                            name = result.itemName,
                            companionNames = result.companionNames,
                            totalDownloadedBytes = result.totalDownloadedBytes,
                            applied = applied,
                            applyFailed = applyFailed,
                        ),
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _events.trySend(
                        CloudUiEvent.Error(
                            name = item.displayName,
                            detail = e.message,
                        ),
                    )
                } finally {
                    _downloadingPaths.update { it - item.path }
                }
            }
        }

        fun downloadSelected(
            onLocalFilesChanged: () -> Unit,
            estimatedTotalBytes: Long = 0L,
        ) {
            val catalog = (_catalogState.value as? CloudCatalogUiState.Ready)?.catalog ?: return
            val selected = _selectedPaths.value
            if (selected.isEmpty() || _batchProgress.value != null || _downloadingPaths.value.isNotEmpty()) return

            batchPreviewJob?.cancel()
            batchCancelRequested = false
            _batchProgress.value =
                CloudBatchProgress(
                    completed = 0,
                    total = selected.size,
                    currentName = "",
                    downloadedBytes = 0L,
                    estimatedTotalBytes = estimatedTotalBytes,
                )
            batchJob?.cancel()
            batchJob =
                viewModelScope.launch {
                    var total = selected.size
                    var completed = 0
                    try {
                        val items =
                            withContext(Dispatchers.Default) {
                                val lookup = catalog.itemByPath
                                selected.mapNotNull { lookup[it] }
                            }
                        if (items.isEmpty()) return@launch
                        total = items.size
                        _batchProgress.value =
                            CloudBatchProgress(
                                completed = 0,
                                total = total,
                                currentName = items.first().displayName,
                                downloadedBytes = 0L,
                                estimatedTotalBytes = estimatedTotalBytes,
                            )

                        val summary =
                            cloudRepository.downloadBatch(
                                items = items,
                                catalog = catalog,
                                onActivePathsChanged = { activePaths ->
                                    _downloadingPaths.value = activePaths
                                },
                            ) { done, count, bytes, currentName ->
                                completed = done
                                _batchProgress.value =
                                    CloudBatchProgress(
                                        completed = done,
                                        total = count,
                                        currentName = currentName,
                                        downloadedBytes = bytes,
                                        estimatedTotalBytes = estimatedTotalBytes,
                                        isCancelling = batchCancelRequested,
                                    )
                            }
                        reloadLocalInventory()
                        if (summary.succeededCount > 0 || summary.companionCount > 0) {
                            onLocalFilesChanged()
                        }
                        if (summary.failedCount > 0) {
                            _selectedPaths.value = summary.failedPaths
                            _isSelectionMode.value = true
                        } else {
                            resetSelectionState()
                        }
                        _events.trySend(CloudUiEvent.BatchFinished(summary))
                    } catch (e: CancellationException) {
                        if (!batchCancelRequested) throw e
                        reloadLocalInventory()
                        if (completed > 0) onLocalFilesChanged()
                        _events.trySend(CloudUiEvent.BatchCancelled(completed, total))
                    } finally {
                        batchCancelRequested = false
                        _downloadingPaths.value = emptySet()
                        _batchProgress.value = null
                        batchJob = null
                    }
                }
        }

        fun cancelBatchDownload() {
            if (_batchProgress.value == null || batchCancelRequested) return
            batchCancelRequested = true
            _batchProgress.update { it?.copy(isCancelling = true) }
            batchJob?.cancel()
        }

        private suspend fun reloadLocalInventory() {
            val (ddcs, kernels) =
                withContext(Dispatchers.IO) {
                    cloudRepository.getInstalledDdcNames() to cloudRepository.getInstalledKernelNames()
                }
            _installedDdcNames.value = ddcs
            _installedKernelNames.value = kernels
        }
    }
