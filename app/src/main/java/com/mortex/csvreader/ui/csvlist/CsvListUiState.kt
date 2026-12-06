package com.mortex.csvreader.ui.csvlist

import androidx.annotation.StringRes

sealed interface CsvListUiState {
    data object Loading : CsvListUiState

    data object Empty : CsvListUiState

    data class Error(@param:StringRes val messageRes: Int, val messageArgs: List<Any> = emptyList()) : CsvListUiState

    data class Content(val items: List<CsvItemUi>, val skippedRows: SkippedRowsUi? = null) : CsvListUiState
}
