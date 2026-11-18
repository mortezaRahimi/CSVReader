package com.mortex.csvreader.ui.csvlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mortex.csvreader.domain.DefaultDispatcher
import com.mortex.csvreader.domain.LoadCsvTableUseCase
import com.mortex.csvreader.domain.model.LoadResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class CsvListViewModel @Inject constructor(
    private val loadCsvTable: LoadCsvTableUseCase,
    private val mapper: CsvListUiMapper,
    @param:DefaultDispatcher private val mappingDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow<CsvListUiState>(CsvListUiState.Loading)
    val uiState: StateFlow<CsvListUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() {
        if (loadJob?.isActive == true) return
        load()
    }

    private fun load() {
        _uiState.value = CsvListUiState.Loading
        loadJob = viewModelScope.launch {
            _uiState.value = when (val result = loadCsvTable()) {
                is LoadResult.Success -> withContext(mappingDispatcher) { mapper.toUiState(result.value) }
                is LoadResult.Failure -> mapper.toErrorState(result.error)
            }
        }
    }
}
