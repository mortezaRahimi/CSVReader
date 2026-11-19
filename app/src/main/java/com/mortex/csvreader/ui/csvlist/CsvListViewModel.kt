package com.mortex.csvreader.ui.csvlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mortex.csvreader.domain.DefaultDispatcher
import com.mortex.csvreader.domain.LoadCsvTableUseCase
import com.mortex.csvreader.domain.model.CsvTable
import com.mortex.csvreader.domain.model.LoadResult
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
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
    private var mappingJob: Job? = null
    private var table: CsvTable? = null
    private var locale: Locale? = null

    init {
        load()
    }

    fun retry() {
        if (loadJob?.isActive == true) return
        load()
    }

    fun onLocaleChanged(locale: Locale) {
        if (locale == this.locale) return
        this.locale = locale
        showTable()
    }

    private fun load() {
        table = null
        mappingJob?.cancel()
        _uiState.value = CsvListUiState.Loading
        loadJob = viewModelScope.launch {
            when (val result = loadCsvTable()) {
                is LoadResult.Success -> {
                    table = result.value
                    showTable()
                }

                is LoadResult.Failure -> _uiState.value = mapper.toErrorState(result.error)
            }
        }
    }

    private fun showTable() {
        val table = table ?: return
        val locale = locale ?: return
        mappingJob?.cancel()
        mappingJob = viewModelScope.launch {
            _uiState.value = withContext(mappingDispatcher) { mapper.toUiState(table, locale) }
        }
    }
}
