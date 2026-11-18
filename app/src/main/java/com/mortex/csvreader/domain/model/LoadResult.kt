package com.mortex.csvreader.domain.model

sealed interface LoadResult<out T> {
    data class Success<out T>(val value: T) : LoadResult<T>

    data class Failure(val error: CsvLoadError) : LoadResult<Nothing>
}
